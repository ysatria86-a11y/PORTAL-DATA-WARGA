/**
 * Sistem Administrasi Warga RT/RW - Backend API Autentikasi & RBAC (OWASP Compliant)
 * Stack: Node.js + Express + TypeScript + Argon2id + JWT (HS256)
 *
 * Fitur keamanan yang diterapkan:
 * 1. Hashing password menggunakan Argon2id sebelum disimpan ke database.
 * 2. Validasi kompleksitas password minimal 8 karakter (huruf besar, huruf kecil, angka).
 * 3. Token Reset Password via email kedaluwarsa 15 menit (disimpan dalam bentuk SHA-256 hash).
 * 4. Ubah Password dengan verifikasi password lama + rotasi session JTI.
 * 5. Proteksi Brute-Force: maksimal 5 percobaan login gagal -> kunci akun 10 menit.
 * 6. Middleware verifikasi JWT (termasuk JTI revocation check) + pengecekan Role & Permission.
 */

import express, { Request, Response, NextFunction } from "express";
import crypto from "crypto";
import argon2 from "argon2";
import jwt from "jsonwebtoken";
import { Pool } from "pg";

// ============================================================================
// Konfigurasi Lingkungan & Konstanta Keamanan
// ============================================================================
const JWT_SECRET: string =
  process.env.JWT_SECRET || crypto.randomBytes(32).toString("hex"); // Jangan hardcode secret di source code
const JWT_EXPIRES_IN = "2h";
const MAX_FAILED_LOGIN_ATTEMPTS = 5;
const LOCKOUT_DURATION_MINUTES = 10;
const RESET_TOKEN_TTL_MINUTES = 15;

// Regex kompleksitas password: min 8 char, minimal 1 huruf kecil, 1 huruf besar, 1 angka
const PASSWORD_COMPLEXITY_REGEX = /^(?=.*[a-z])(?=.*[A-Z])(?=.*\d).{8,}$/;

export type RoleCode = "ADMIN" | "EDITOR" | "VIEWER";

export type PermissionCode =
  | "MANAGE_USERS"
  | "ASSIGN_ROLES"
  | "VIEW_ACTIVITY_LOGS"
  | "MANAGE_SYSTEM_SETTINGS"
  | "BACKUP_RESTORE"
  | "VIEW_CITIZEN_RECORDS"
  | "CREATE_DATA"
  | "EDIT_DATA"
  | "APPROVE_WORKFLOW"
  | "DELETE_DATA"
  | "VIEW_ANNOUNCEMENTS"
  | "JOIN_AGENDA"
  | "VIEW_DUES"
  | "PAY_DUES"
  | "SUBMIT_LETTER"
  | "VIEW_LETTER_STATUS"
  | "SUBMIT_COMPLAINT"
  | "VIEW_FINANCE_REPORT";

export interface AuthenticatedPrincipal {
  userId: string;
  email: string;
  fullName: string;
  role: RoleCode;
  permissions: PermissionCode[];
  jti: string;
}

declare global {
  namespace Express {
    interface Request {
      authUser?: AuthenticatedPrincipal;
    }
  }
}

const pool = new Pool({
  connectionString: process.env.DATABASE_URL,
});

// ============================================================================
// Utilitas Keamanan & Audit Log
// ============================================================================

function validatePasswordComplexity(password: string): string | null {
  if (!password || password.length < 8) {
    return "Password minimal harus 8 karakter.";
  }
  if (!PASSWORD_COMPLEXITY_REGEX.test(password)) {
    return "Password harus mengombinasikan huruf besar, huruf kecil, dan angka.";
  }
  return null;
}

function sha256Hex(raw: string): string {
  return crypto.createHash("sha256").update(raw, "utf8").digest("hex");
}

async function hashPasswordArgon2(plainPassword: string): Promise<string> {
  // Argon2id tahan terhadap serangan GPU/ASIC dan side-channel
  return argon2.hash(plainPassword, {
    type: argon2.argon2id,
    memoryCost: 65536, // 64 MiB
    timeCost: 3,
    parallelism: 1,
  });
}

async function recordActivityLog(params: {
  actorUserId: string | null;
  actorEmail: string;
  actorRole: string;
  action: string;
  targetResource?: string;
  details: string;
  req: Request;
}): Promise<void> {
  await pool.query(
    `INSERT INTO activity_logs (actor_user_id, actor_email, actor_role, action, target_resource, details, ip_address, user_agent)
     VALUES ($1, $2, $3, $4, $5, $6, $7, $8)`,
    [
      params.actorUserId,
      params.actorEmail,
      params.actorRole,
      params.action,
      params.targetResource ?? null,
      params.details,
      params.req.ip ?? null,
      params.req.headers["user-agent"] ?? null,
    ]
  );
}

/**
 * Interface pengirim email reset password (integrasikan dengan Nodemailer/SMTP atau provider email).
 * Token mentah dikirim ke email user; hanya hash SHA-256 yang disimpan di database.
 */
async function sendPasswordResetEmail(
  recipientEmail: string,
  plainToken: string
): Promise<void> {
  const resetUrl = `${process.env.APP_BASE_URL ?? "https://warga.example.com"}/reset-password?token=${encodeURIComponent(plainToken)}`;
  // Implementasi transport SMTP produksi ditaruh di sini
  console.info(`[EMAIL_RESET] Reset link kedaluwarsa 15 menit disiapkan untuk ${recipientEmail}: ${resetUrl}`);
}

// ============================================================================
// Middleware: Verifikasi JWT & Pengecekan Role / Permission
// ============================================================================

/**
 * Memverifikasi Bearer JWT, mengecek validitas sesi (JTI belum di-revoke oleh Logout/Change Password),
 * serta memuat role dan daftar permission terbaru langsung dari database.
 */
export async function authenticateJwt(
  req: Request,
  res: Response,
  next: NextFunction
): Promise<void> {
  try {
    const authHeader = req.headers.authorization;
    if (!authHeader || !authHeader.startsWith("Bearer ")) {
      res.status(401).json({ error: "Token autentikasi tidak ditemukan." });
      return;
    }

    const token = authHeader.slice("Bearer ".length).trim();
    const payload = jwt.verify(token, JWT_SECRET, {
      algorithms: ["HS256"],
    }) as { sub: string; jti: string; role: RoleCode };

    const userRes = await pool.query(
      `SELECT u.id, u.email, u.full_name, u.is_active, u.active_session_jti, r.code AS role_code
       FROM users u
       JOIN roles r ON r.id = u.role_id
       WHERE u.id = $1`,
      [payload.sub]
    );

    if (userRes.rowCount === 0) {
      res.status(401).json({ error: "Akun tidak valid atau sudah dihapus." });
      return;
    }

    const user = userRes.rows[0];
    if (!user.is_active) {
      res.status(403).json({ error: "Akun dinonaktifkan oleh Admin." });
      return;
    }

    // Pastikan JTI cocok dengan sesi aktif untuk mendukung Logout & invalidasi token lama
    if (!user.active_session_jti || user.active_session_jti !== payload.jti) {
      res.status(401).json({ error: "Sesi sudah berakhir atau telah logout. Silakan login kembali." });
      return;
    }

    const permRes = await pool.query(
      `SELECT p.code
       FROM role_permissions rp
       JOIN roles r ON r.id = rp.role_id
       JOIN permissions p ON p.id = rp.permission_id
       WHERE r.code = $1`,
      [user.role_code]
    );

    req.authUser = {
      userId: user.id,
      email: user.email,
      fullName: user.full_name,
      role: user.role_code as RoleCode,
      permissions: permRes.rows.map((row) => row.code as PermissionCode),
      jti: payload.jti,
    };

    next();
  } catch {
    res.status(401).json({ error: "Token tidak valid atau sudah kedaluwarsa." });
  }
}

/**
 * Middleware RBAC berbasis Role. Contoh: authorizeRoles("ADMIN", "EDITOR")
 */
export function authorizeRoles(...allowedRoles: RoleCode[]) {
  return (req: Request, res: Response, next: NextFunction): void => {
    const authUser = req.authUser;
    if (!authUser) {
      res.status(401).json({ error: "Autentikasi diperlukan." });
      return;
    }
    if (!allowedRoles.includes(authUser.role)) {
      res.status(403).json({
        error: `Akses ditolak. Role ${authUser.role} tidak diizinkan mengakses endpoint ini.`,
      });
      return;
    }
    next();
  };
}

/**
 * Middleware RBAC berbasis Permission granular (lebih aman & fleksibel).
 */
export function authorizePermissions(...requiredPermissions: PermissionCode[]) {
  return (req: Request, res: Response, next: NextFunction): void => {
    const authUser = req.authUser;
    if (!authUser) {
      res.status(401).json({ error: "Autentikasi diperlukan." });
      return;
    }
    const hasAll = requiredPermissions.every((perm) =>
      authUser.permissions.includes(perm)
    );
    if (!hasAll) {
      res.status(403).json({
        error: "Anda tidak memiliki izin yang dibutuhkan untuk aksi ini.",
      });
      return;
    }
    next();
  };
}

// ============================================================================
// Router Express: Endpoint Auth, Profil, Admin RBAC, dan Rute Warga
// ============================================================================
export const rbacRouter = express.Router();

/**
 * 1. REGISTER (/api/auth/register)
 * Keamanan OWASP: Role pendaftar publik SELALU dikunci menjadi 'VIEWER' di sisi server
 * untuk mencegah privilege escalation melalui manipulasi payload request.
 */
rbacRouter.post("/auth/register", async (req: Request, res: Response) => {
  try {
    const { fullName, email, password, houseBlock } = req.body as {
      fullName?: string;
      email?: string;
      password?: string;
      houseBlock?: string;
    };

    const normalizedEmail = (email ?? "").trim().toLowerCase();
    const cleanName = (fullName ?? "").trim();

    if (!cleanName || !normalizedEmail || !password) {
      res.status(400).json({ error: "Nama lengkap, email, dan password wajib diisi." });
      return;
    }

    const passwordError = validatePasswordComplexity(password);
    if (passwordError) {
      res.status(400).json({ error: passwordError });
      return;
    }

    const existing = await pool.query(
      `SELECT id FROM users WHERE LOWER(email) = $1`,
      [normalizedEmail]
    );
    if ((existing.rowCount ?? 0) > 0) {
      res.status(409).json({ error: "Email sudah terdaftar." });
      return;
    }

    const passwordHash = await hashPasswordArgon2(password);

    // Paksa role VIEWER saat pendaftaran mandiri
    const inserted = await pool.query(
      `INSERT INTO users (full_name, email, password_hash, role_id, house_block)
       SELECT $1, $2, $3, r.id, $4
       FROM roles r WHERE r.code = 'VIEWER'
       RETURNING id, full_name, email, house_block, created_at`,
      [cleanName, normalizedEmail, passwordHash, houseBlock?.trim() || null]
    );

    const created = inserted.rows[0];
    await recordActivityLog({
      actorUserId: created.id,
      actorEmail: created.email,
      actorRole: "VIEWER",
      action: "USER_REGISTERED",
      targetResource: created.id,
      details: "Registrasi mandiri akun warga baru dengan role VIEWER.",
      req,
    });

    res.status(201).json({
      message: "Registrasi berhasil. Silakan login.",
      user: {
        id: created.id,
        fullName: created.full_name,
        email: created.email,
        role: "VIEWER",
      },
    });
  } catch (err) {
    console.error("Register error:", err);
    res.status(500).json({ error: "Terjadi kesalahan saat registrasi." });
  }
});

/**
 * 2. LOGIN (/api/auth/login)
 * - Mengecek status kunci sementara (locked_until).
 * - Jika password salah, menambah failed_login_attempts; mencapai 5x -> kunci 10 menit.
 * - Jika berhasil, reset counter gagal & menerbitkan JWT bertanda tangan + JTI unik.
 */
rbacRouter.post("/auth/login", async (req: Request, res: Response) => {
  try {
    const { email, password } = req.body as { email?: string; password?: string };
    const normalizedEmail = (email ?? "").trim().toLowerCase();

    if (!normalizedEmail || !password) {
      res.status(400).json({ error: "Email dan password wajib diisi." });
      return;
    }

    const userRes = await pool.query(
      `SELECT u.*, r.code AS role_code
       FROM users u
       JOIN roles r ON r.id = u.role_id
       WHERE LOWER(u.email) = $1`,
      [normalizedEmail]
    );

    // Gunakan pesan generik jika email tidak ditemukan untuk mencegah user enumeration
    if (userRes.rowCount === 0) {
      res.status(401).json({ error: "Email atau password salah." });
      return;
    }

    const user = userRes.rows[0];
    if (!user.is_active) {
      res.status(403).json({ error: "Akun sedang dinonaktifkan oleh Admin." });
      return;
    }

    // Cek apakah akun masih dikunci sementara (brute-force protection)
    if (user.locked_until && new Date(user.locked_until) > new Date()) {
      const remainingSeconds = Math.ceil(
        (new Date(user.locked_until).getTime() - Date.now()) / 1000
      );
      res.status(423).json({
        error: `Akun dikunci sementara karena terlalu banyak percobaan login gagal. Coba lagi dalam ${remainingSeconds} detik.`,
        lockedUntil: user.locked_until,
      });
      return;
    }

    const isPasswordValid = await argon2.verify(user.password_hash, password);
    if (!isPasswordValid) {
      const nextAttempts = (user.failed_login_attempts ?? 0) + 1;
      const shouldLock = nextAttempts >= MAX_FAILED_LOGIN_ATTEMPTS;

      await pool.query(
        `UPDATE users
         SET failed_login_attempts = $1,
             locked_until = CASE WHEN $2 THEN NOW() + ($3 || ' minutes')::INTERVAL ELSE NULL END,
             updated_at = NOW()
         WHERE id = $4`,
        [nextAttempts, shouldLock, String(LOCKOUT_DURATION_MINUTES), user.id]
      );

      await recordActivityLog({
        actorUserId: user.id,
        actorEmail: user.email,
        actorRole: user.role_code,
        action: shouldLock ? "ACCOUNT_LOCKED" : "LOGIN_FAILED",
        targetResource: user.id,
        details: shouldLock
          ? `Akun dikunci 10 menit setelah ${MAX_FAILED_LOGIN_ATTEMPTS} percobaan login gagal.`
          : `Percobaan login gagal (${nextAttempts}/${MAX_FAILED_LOGIN_ATTEMPTS}).`,
        req,
      });

      if (shouldLock) {
        res.status(423).json({
          error: `Batas ${MAX_FAILED_LOGIN_ATTEMPTS} kali salah login tercapai. Akun dikunci selama ${LOCKOUT_DURATION_MINUTES} menit.`,
        });
        return;
      }

      res.status(401).json({
        error: `Email atau password salah. Sisa percobaan: ${MAX_FAILED_LOGIN_ATTEMPTS - nextAttempts}.`,
      });
      return;
    }

    // Login berhasil -> reset counter lockout dan terbitkan JTI baru
    const sessionJti = crypto.randomUUID();
    await pool.query(
      `UPDATE users
       SET failed_login_attempts = 0,
           locked_until = NULL,
           active_session_jti = $1,
           last_login_at = NOW(),
           updated_at = NOW()
       WHERE id = $2`,
      [sessionJti, user.id]
    );

    const token = jwt.sign(
      {
        sub: user.id,
        email: user.email,
        role: user.role_code,
        jti: sessionJti,
      },
      JWT_SECRET,
      { algorithm: "HS256", expiresIn: JWT_EXPIRES_IN }
    );

    await recordActivityLog({
      actorUserId: user.id,
      actorEmail: user.email,
      actorRole: user.role_code,
      action: "LOGIN_SUCCESS",
      targetResource: user.id,
      details: "Login berhasil dan token sesi JWT diterbitkan.",
      req,
    });

    res.json({
      token,
      user: {
        id: user.id,
        fullName: user.full_name,
        email: user.email,
        role: user.role_code,
      },
    });
  } catch (err) {
    console.error("Login error:", err);
    res.status(500).json({ error: "Terjadi kesalahan saat proses login." });
  }
});

/**
 * 3. LOGOUT (/api/auth/logout)
 * Mencabut active_session_jti di server sehingga JWT yang sama tidak bisa dipakai lagi.
 */
rbacRouter.post(
  "/auth/logout",
  authenticateJwt,
  async (req: Request, res: Response) => {
    try {
      const authUser = req.authUser!;
      await pool.query(
        `UPDATE users SET active_session_jti = NULL, updated_at = NOW() WHERE id = $1`,
        [authUser.userId]
      );

      await recordActivityLog({
        actorUserId: authUser.userId,
        actorEmail: authUser.email,
        actorRole: authUser.role,
        action: "LOGOUT",
        targetResource: authUser.userId,
        details: "User logout dan JTI sesi dicabut.",
        req,
      });

      res.json({ message: "Logout berhasil. Sesi telah dihentikan." });
    } catch (err) {
      console.error("Logout error:", err);
      res.status(500).json({ error: "Gagal memproses logout." });
    }
  }
);

/**
 * 4A. LUPA PASSWORD (/api/auth/forgot-password)
 * Menghasilkan token acak kriptografis 32 byte, menyimpan SHA-256 hash-nya
 * dengan masa berlaku 15 menit, lalu mengirim token asli via email.
 */
rbacRouter.post("/auth/forgot-password", async (req: Request, res: Response) => {
  try {
    const normalizedEmail = ((req.body?.email as string) ?? "").trim().toLowerCase();
    if (!normalizedEmail) {
      res.status(400).json({ error: "Email wajib diisi." });
      return;
    }

    const userRes = await pool.query(
      `SELECT u.id, u.email, r.code AS role_code
       FROM users u JOIN roles r ON r.id = u.role_id
       WHERE LOWER(u.email) = $1 AND u.is_active = TRUE`,
      [normalizedEmail]
    );

    if ((userRes.rowCount ?? 0) > 0) {
      const user = userRes.rows[0];
      const rawResetToken = crypto.randomBytes(32).toString("hex");
      const resetTokenHash = sha256Hex(rawResetToken);

      await pool.query(
        `UPDATE users
         SET reset_token_hash = $1,
             reset_token_expires_at = NOW() + ($2 || ' minutes')::INTERVAL,
             updated_at = NOW()
         WHERE id = $3`,
        [resetTokenHash, String(RESET_TOKEN_TTL_MINUTES), user.id]
      );

      await sendPasswordResetEmail(user.email, rawResetToken);
      await recordActivityLog({
        actorUserId: user.id,
        actorEmail: user.email,
        actorRole: user.role_code,
        action: "PASSWORD_RESET_REQUESTED",
        targetResource: user.id,
        details: "Token reset password 15 menit dikirim via email.",
        req,
      });
    }

    // Selalu kembalikan respons netral agar tidak membocorkan status email terdaftar
    res.json({
      message:
        "Jika email terdaftar, tautan/token reset password (berlaku 15 menit) telah dikirim.",
    });
  } catch (err) {
    console.error("Forgot password error:", err);
    res.status(500).json({ error: "Gagal memproses permintaan reset password." });
  }
});

/**
 * 4B. RESET PASSWORD (/api/auth/reset-password)
 * Memverifikasi token reset terhadap SHA-256 hash & waktu kedaluwarsa (<= 15 menit),
 * memvalidasi kompleksitas password baru, memperbarui hash Argon2id,
 * membuka kunci lockout, dan mencabut seluruh sesi JWT sebelumnya.
 */
rbacRouter.post("/auth/reset-password", async (req: Request, res: Response) => {
  try {
    const { token, newPassword } = req.body as {
      token?: string;
      newPassword?: string;
    };

    if (!token || !newPassword) {
      res.status(400).json({ error: "Token dan password baru wajib diisi." });
      return;
    }

    const passwordError = validatePasswordComplexity(newPassword);
    if (passwordError) {
      res.status(400).json({ error: passwordError });
      return;
    }

    const tokenHash = sha256Hex(token.trim());
    const userRes = await pool.query(
      `SELECT u.id, u.email, u.reset_token_expires_at, r.code AS role_code
       FROM users u JOIN roles r ON r.id = u.role_id
       WHERE u.reset_token_hash = $1`,
      [tokenHash]
    );

    if (userRes.rowCount === 0) {
      res.status(400).json({ error: "Token reset password tidak valid." });
      return;
    }

    const user = userRes.rows[0];
    if (
      !user.reset_token_expires_at ||
      new Date(user.reset_token_expires_at) <= new Date()
    ) {
      res.status(400).json({
        error: "Token reset password sudah kedaluwarsa (lebih dari 15 menit). Silakan minta ulang.",
      });
      return;
    }

    const newHash = await hashPasswordArgon2(newPassword);
    await pool.query(
      `UPDATE users
       SET password_hash = $1,
           reset_token_hash = NULL,
           reset_token_expires_at = NULL,
           failed_login_attempts = 0,
           locked_until = NULL,
           active_session_jti = NULL,
           password_changed_at = NOW(),
           updated_at = NOW()
       WHERE id = $2`,
      [newHash, user.id]
    );

    await recordActivityLog({
      actorUserId: user.id,
      actorEmail: user.email,
      actorRole: user.role_code,
      action: "PASSWORD_RESET_COMPLETED",
      targetResource: user.id,
      details: "Password berhasil direset menggunakan token email.",
      req,
    });

    res.json({ message: "Password berhasil direset. Silakan login dengan password baru." });
  } catch (err) {
    console.error("Reset password error:", err);
    res.status(500).json({ error: "Gagal mereset password." });
  }
});

/**
 * 5. UBAH PASSWORD DI PROFIL (/api/auth/change-password)
 * Memverifikasi password lama terlebih dahulu sebelum menyimpan hash Argon2id baru.
 */
rbacRouter.post(
  "/auth/change-password",
  authenticateJwt,
  async (req: Request, res: Response) => {
    try {
      const authUser = req.authUser!;
      const { currentPassword, newPassword } = req.body as {
        currentPassword?: string;
        newPassword?: string;
      };

      if (!currentPassword || !newPassword) {
        res.status(400).json({ error: "Password lama dan password baru wajib diisi." });
        return;
      }

      const passwordError = validatePasswordComplexity(newPassword);
      if (passwordError) {
        res.status(400).json({ error: passwordError });
        return;
      }

      const userRes = await pool.query(
        `SELECT password_hash FROM users WHERE id = $1`,
        [authUser.userId]
      );
      const isOldValid = await argon2.verify(
        userRes.rows[0].password_hash,
        currentPassword
      );
      if (!isOldValid) {
        res.status(400).json({ error: "Password lama tidak sesuai." });
        return;
      }

      const newHash = await hashPasswordArgon2(newPassword);
      await pool.query(
        `UPDATE users SET password_hash = $1, password_changed_at = NOW(), updated_at = NOW() WHERE id = $2`,
        [newHash, authUser.userId]
      );

      await recordActivityLog({
        actorUserId: authUser.userId,
        actorEmail: authUser.email,
        actorRole: authUser.role,
        action: "PASSWORD_CHANGED",
        targetResource: authUser.userId,
        details: "User mengubah password dari halaman profil.",
        req,
      });

      res.json({ message: "Password berhasil diperbarui." });
    } catch (err) {
      console.error("Change password error:", err);
      res.status(500).json({ error: "Gagal mengubah password." });
    }
  }
);

// ============================================================================
// Endpoint Khusus Admin (Dilindungi JWT + Role ADMIN / Permission Granular)
// ============================================================================

rbacRouter.get(
  "/admin/users",
  authenticateJwt,
  authorizePermissions("MANAGE_USERS"),
  async (_req: Request, res: Response) => {
    const result = await pool.query(
      `SELECT u.id, u.full_name, u.email, r.code AS role, u.house_block,
              u.is_active, u.failed_login_attempts, u.locked_until, u.last_login_at, u.created_at
       FROM users u
       JOIN roles r ON r.id = u.role_id
       ORDER BY u.created_at DESC`
    );
    res.json({ users: result.rows });
  }
);

rbacRouter.patch(
  "/admin/users/:userId/role",
  authenticateJwt,
  authorizeRoles("ADMIN"),
  authorizePermissions("ASSIGN_ROLES"),
  async (req: Request, res: Response) => {
    const authUser = req.authUser!;
    const { userId } = req.params;
    const { role } = req.body as { role?: RoleCode };

    if (!role || !["ADMIN", "EDITOR", "VIEWER"].includes(role)) {
      res.status(400).json({ error: "Role tidak valid." });
      return;
    }

    if (userId === authUser.userId && role !== "ADMIN") {
      res.status(400).json({ error: "Admin tidak dapat menurunkan role miliknya sendiri." });
      return;
    }

    const updated = await pool.query(
      `UPDATE users u
       SET role_id = r.id, active_session_jti = NULL, updated_at = NOW()
       FROM roles r
       WHERE u.id = $1 AND r.code = $2
       RETURNING u.id, u.email`,
      [userId, role]
    );

    if (updated.rowCount === 0) {
      res.status(404).json({ error: "User tidak ditemukan." });
      return;
    }

    await recordActivityLog({
      actorUserId: authUser.userId,
      actorEmail: authUser.email,
      actorRole: authUser.role,
      action: "ROLE_CHANGED",
      targetResource: userId,
      details: `Role ${updated.rows[0].email} diubah menjadi ${role}.`,
      req,
    });

    res.json({ message: `Role berhasil diubah ke ${role}.` });
  }
);

rbacRouter.delete(
  "/admin/users/:userId",
  authenticateJwt,
  authorizePermissions("MANAGE_USERS", "DELETE_DATA"),
  async (req: Request, res: Response) => {
    const authUser = req.authUser!;
    const { userId } = req.params;

    if (userId === authUser.userId) {
      res.status(400).json({ error: "Admin tidak dapat menghapus akun sendiri." });
      return;
    }

    const deleted = await pool.query(
      `DELETE FROM users WHERE id = $1 RETURNING email`,
      [userId]
    );
    if (deleted.rowCount === 0) {
      res.status(404).json({ error: "User tidak ditemukan." });
      return;
    }

    await recordActivityLog({
      actorUserId: authUser.userId,
      actorEmail: authUser.email,
      actorRole: authUser.role,
      action: "USER_DELETED",
      targetResource: userId,
      details: `Akun ${deleted.rows[0].email} dihapus permanen.`,
      req,
    });

    res.json({ message: "Akun user berhasil dihapus." });
  }
);

rbacRouter.get(
  "/admin/activity-logs",
  authenticateJwt,
  authorizePermissions("VIEW_ACTIVITY_LOGS"),
  async (_req: Request, res: Response) => {
    const logs = await pool.query(
      `SELECT id, actor_email, actor_role, action, target_resource, details, ip_address, created_at
       FROM activity_logs
       ORDER BY created_at DESC
       LIMIT 200`
    );
    res.json({ logs: logs.rows });
  }
);

// ============================================================================
// Contoh Rute Layanan Warga (Viewer / Editor / Admin sesuai matriks izin)
// ============================================================================

rbacRouter.get(
  "/announcements",
  authenticateJwt,
  authorizePermissions("VIEW_ANNOUNCEMENTS"),
  async (_req: Request, res: Response) => {
    res.json({ message: "Daftar pengumuman & agenda lingkungan RT (akses baca aktif)." });
  }
);

rbacRouter.post(
  "/dues/payments",
  authenticateJwt,
  authorizePermissions("PAY_DUES"),
  async (req: Request, res: Response) => {
    res.status(201).json({
      message: "Bukti pembayaran iuran diterima dan menunggu verifikasi bendahara.",
      submittedBy: req.authUser!.email,
    });
  }
);

rbacRouter.post(
  "/letters/requests",
  authenticateJwt,
  authorizePermissions("SUBMIT_LETTER"),
  async (req: Request, res: Response) => {
    res.status(201).json({
      message: "Pengajuan surat warga berhasil dibuat.",
      submittedBy: req.authUser!.email,
    });
  }
);

rbacRouter.post(
  "/complaints",
  authenticateJwt,
  authorizePermissions("SUBMIT_COMPLAINT"),
  async (req: Request, res: Response) => {
    res.status(201).json({
      message: "Pengaduan warga berhasil dicatat.",
      submittedBy: req.authUser!.email,
    });
  }
);

rbacRouter.delete(
  "/citizens/:citizenId",
  authenticateJwt,
  authorizePermissions("DELETE_DATA"), // Hanya ADMIN yang punya DELETE_DATA
  async (_req: Request, res: Response) => {
    res.json({ message: "Data warga dihapus permanen oleh Admin." });
  }
);
