import React, { createContext, useContext, useMemo, useState } from "react";

/**
 * Sistem Administrasi Warga RT/RW - Contoh Komponen UI RBAC (React + TypeScript)
 * Fitur:
 * 1. Context autentikasi & helper `hasPermission` berdasarkan role user aktif.
 * 2. Halaman Login dengan validasi kompleksitas password, info lockout brute-force (5x),
 *    dan dialog Lupa Password (token reset email kedaluwarsa 15 menit).
 * 3. Navigasi Sidebar & Halaman Manajemen User untuk Admin yang otomatis
 *    menyembunyikan menu dan tombol aksi sesuai role user (Admin / Editor / Viewer).
 */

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

export interface AuthUser {
  id: string;
  fullName: string;
  email: string;
  role: RoleCode;
}

export interface ManagedUserRow extends AuthUser {
  isActive: boolean;
  failedLoginAttempts: number;
  lockedUntil: string | null;
}

// Matriks hak akses terpusat (harus selalu sinkron dengan validasi di backend API)
export const ROLE_PERMISSIONS: Record<RoleCode, PermissionCode[]> = {
  ADMIN: [
    "MANAGE_USERS",
    "ASSIGN_ROLES",
    "VIEW_ACTIVITY_LOGS",
    "MANAGE_SYSTEM_SETTINGS",
    "BACKUP_RESTORE",
    "VIEW_CITIZEN_RECORDS",
    "CREATE_DATA",
    "EDIT_DATA",
    "APPROVE_WORKFLOW",
    "DELETE_DATA",
    "VIEW_ANNOUNCEMENTS",
    "JOIN_AGENDA",
    "VIEW_DUES",
    "PAY_DUES",
    "SUBMIT_LETTER",
    "VIEW_LETTER_STATUS",
    "SUBMIT_COMPLAINT",
    "VIEW_FINANCE_REPORT",
  ],
  EDITOR: [
    "VIEW_CITIZEN_RECORDS",
    "CREATE_DATA",
    "EDIT_DATA",
    "APPROVE_WORKFLOW",
    "VIEW_ANNOUNCEMENTS",
    "JOIN_AGENDA",
    "VIEW_DUES",
    "PAY_DUES",
    "SUBMIT_LETTER",
    "VIEW_LETTER_STATUS",
    "SUBMIT_COMPLAINT",
    "VIEW_FINANCE_REPORT",
  ],
  VIEWER: [
    "VIEW_ANNOUNCEMENTS",
    "JOIN_AGENDA",
    "VIEW_DUES",
    "PAY_DUES",
    "SUBMIT_LETTER",
    "VIEW_LETTER_STATUS",
    "SUBMIT_COMPLAINT",
    "VIEW_FINANCE_REPORT",
  ],
};

// ============================================================================
// 1. Auth Context & Hook RBAC
// ============================================================================

interface AuthContextValue {
  user: AuthUser | null;
  token: string | null;
  hasPermission: (permission: PermissionCode) => boolean;
  loginSuccess: (token: string, user: AuthUser) => void;
  logout: () => Promise<void>;
}

const AuthContext = createContext<AuthContextValue | null>(null);

export const RbacAuthProvider: React.FC<{ children: React.ReactNode }> = ({
  children,
}) => {
  const [user, setUser] = useState<AuthUser | null>(null);
  const [token, setToken] = useState<string | null>(null);

  const value = useMemo<AuthContextValue>(
    () => ({
      user,
      token,
      hasPermission: (permission: PermissionCode) => {
        if (!user) return false;
        return ROLE_PERMISSIONS[user.role].includes(permission);
      },
      loginSuccess: (newToken: string, loggedUser: AuthUser) => {
        setToken(newToken);
        setUser(loggedUser);
      },
      logout: async () => {
        if (token) {
          await fetch("/api/auth/logout", {
            method: "POST",
            headers: { Authorization: `Bearer ${token}` },
          });
        }
        setToken(null);
        setUser(null);
      },
    }),
    [user, token]
  );

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
};

export function useRbacAuth(): AuthContextValue {
  const ctx = useContext(AuthContext);
  if (!ctx) throw new Error("useRbacAuth harus digunakan di dalam RbacAuthProvider.");
  return ctx;
}

// ============================================================================
// 2. Komponen Halaman Login & Lupa Password (15 Menit)
// ============================================================================

export const LoginPage: React.FC = () => {
  const { loginSuccess } = useRbacAuth();
  const [email, setEmail] = useState("");
  const [password, setPassword] = useState("");
  const [statusMessage, setStatusMessage] = useState<string | null>(null);
  const [errorMessage, setErrorMessage] = useState<string | null>(null);
  const [showForgotPassword, setShowForgotPassword] = useState(false);

  // State untuk form Lupa & Reset Password
  const [resetEmail, setResetEmail] = useState("");
  const [resetToken, setResetToken] = useState("");
  const [newPassword, setNewPassword] = useState("");

  const isPasswordComplex = /^(?=.*[a-z])(?=.*[A-Z])(?=.*\d).{8,}$/.test(
    newPassword
  );

  const handleLogin = async (e: React.FormEvent) => {
    e.preventDefault();
    setErrorMessage(null);
    setStatusMessage(null);

    const res = await fetch("/api/auth/login", {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({ email, password }),
    });
    const data = await res.json();

    if (!res.ok) {
      // Menampilkan pesan lockout 10 menit bila kode HTTP 423 atau sisa percobaan jika 401
      setErrorMessage(data.error ?? "Gagal login.");
      return;
    }

    loginSuccess(data.token, data.user);
  };

  const handleRequestReset = async () => {
    setErrorMessage(null);
    const res = await fetch("/api/auth/forgot-password", {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({ email: resetEmail }),
    });
    const data = await res.json();
    setStatusMessage(data.message);
  };

  const handleConfirmReset = async () => {
    if (!isPasswordComplex) {
      setErrorMessage(
        "Password baru minimal 8 karakter dengan huruf besar, huruf kecil, dan angka."
      );
      return;
    }
    const res = await fetch("/api/auth/reset-password", {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({ token: resetToken, newPassword }),
    });
    const data = await res.json();
    if (!res.ok) {
      setErrorMessage(data.error);
      return;
    }
    setStatusMessage(data.message);
    setShowForgotPassword(false);
  };

  return (
    <div className="mx-auto max-w-md rounded-2xl border p-6 shadow-sm">
      <h1 className="text-xl font-bold">Masuk Sistem Administrasi Warga</h1>
      <p className="mt-1 text-sm text-slate-600">
        Proteksi akun aktif: maksimal 5 kali gagal login (kunci 10 menit).
      </p>

      {errorMessage && (
        <div role="alert" className="mt-4 rounded-lg bg-red-50 p-3 text-sm text-red-700">
          {errorMessage}
        </div>
      )}
      {statusMessage && (
        <div className="mt-4 rounded-lg bg-emerald-50 p-3 text-sm text-emerald-700">
          {statusMessage}
        </div>
      )}

      {!showForgotPassword ? (
        <form onSubmit={handleLogin} className="mt-4 space-y-4">
          <div>
            <label className="block text-sm font-medium">Email</label>
            <input
              type="email"
              required
              value={email}
              onChange={(e) => setEmail(e.target.value)}
              className="mt-1 w-full rounded-lg border px-3 py-2"
              placeholder="warga@rt02.id"
            />
          </div>
          <div>
            <label className="block text-sm font-medium">Password</label>
            <input
              type="password"
              required
              value={password}
              onChange={(e) => setPassword(e.target.value)}
              className="mt-1 w-full rounded-lg border px-3 py-2"
            />
          </div>
          <div className="flex items-center justify-between">
            <button
              type="button"
              onClick={() => setShowForgotPassword(true)}
              className="text-sm font-medium text-emerald-700 hover:underline"
            >
              Lupa Password?
            </button>
            <button
              type="submit"
              className="rounded-lg bg-emerald-700 px-4 py-2 text-sm font-semibold text-white"
            >
              Masuk
            </button>
          </div>
        </form>
      ) : (
        <div className="mt-4 space-y-3">
          <h2 className="font-semibold">Reset Password (Token Berlaku 15 Menit)</h2>
          <input
            type="email"
            placeholder="Masukkan email akun"
            value={resetEmail}
            onChange={(e) => setResetEmail(e.target.value)}
            className="w-full rounded-lg border px-3 py-2 text-sm"
          />
          <button
            type="button"
            onClick={handleRequestReset}
            className="w-full rounded-lg border border-emerald-700 py-2 text-sm font-semibold text-emerald-700"
          >
            Kirim Token Reset ke Email
          </button>

          <hr />
          <input
            type="text"
            placeholder="Tempel token reset dari email"
            value={resetToken}
            onChange={(e) => setResetToken(e.target.value)}
            className="w-full rounded-lg border px-3 py-2 text-sm"
          />
          <input
            type="password"
            placeholder="Password baru (min 8, besar, kecil, angka)"
            value={newPassword}
            onChange={(e) => setNewPassword(e.target.value)}
            className="w-full rounded-lg border px-3 py-2 text-sm"
          />
          <div className="flex justify-between">
            <button
              type="button"
              onClick={() => setShowForgotPassword(false)}
              className="text-sm text-slate-600"
            >
              Kembali ke Login
            </button>
            <button
              type="button"
              onClick={handleConfirmReset}
              className="rounded-lg bg-emerald-700 px-4 py-2 text-sm font-semibold text-white"
            >
              Simpan Password Baru
            </button>
          </div>
        </div>
      )}
    </div>
  );
};

// ============================================================================
// 3. Menu Sidebar Dinamis (Menyembunyikan Menu Berdasarkan Role User)
// ============================================================================

interface NavMenuItem {
  id: string;
  label: string;
  requiredPermission: PermissionCode;
}

const ALL_MENU_ITEMS: NavMenuItem[] = [
  { id: "announcements", label: "Info & Agenda RT", requiredPermission: "VIEW_ANNOUNCEMENTS" },
  { id: "dues", label: "Iuran & Pembayaran", requiredPermission: "VIEW_DUES" },
  { id: "letters", label: "Pengajuan & Status Surat", requiredPermission: "SUBMIT_LETTER" },
  { id: "complaints", label: "Pengaduan Warga", requiredPermission: "SUBMIT_COMPLAINT" },
  { id: "finance", label: "Laporan Keuangan RT", requiredPermission: "VIEW_FINANCE_REPORT" },
  // Menu berikut otomatis tersembunyi untuk Viewer
  { id: "citizens", label: "Database Warga & KK", requiredPermission: "VIEW_CITIZEN_RECORDS" },
  // Menu berikut hanya muncul untuk Admin
  { id: "backup", label: "Backup & Pengaturan Sistem", requiredPermission: "BACKUP_RESTORE" },
  { id: "admin-users", label: "Manajemen User & RBAC", requiredPermission: "MANAGE_USERS" },
  { id: "activity-logs", label: "Log Aktivitas Keamanan", requiredPermission: "VIEW_ACTIVITY_LOGS" },
];

export const SidebarNavigation: React.FC<{
  activeMenuId: string;
  onSelectMenu: (id: string) => void;
}> = ({ activeMenuId, onSelectMenu }) => {
  const { user, hasPermission, logout } = useRbacAuth();
  if (!user) return null;

  // Filter menu sesuai permission role yang sedang login
  const visibleMenus = ALL_MENU_ITEMS.filter((item) =>
    hasPermission(item.requiredPermission)
  );

  return (
    <aside className="w-64 rounded-2xl border p-4">
      <div className="mb-4 border-b pb-3">
        <p className="font-semibold">{user.fullName}</p>
        <span className="inline-block rounded-full bg-emerald-100 px-2 py-0.5 text-xs font-semibold text-emerald-800">
          Role: {user.role}
        </span>
      </div>

      <nav className="space-y-1">
        {visibleMenus.map((item) => (
          <button
            key={item.id}
            onClick={() => onSelectMenu(item.id)}
            className={`block w-full rounded-lg px-3 py-2 text-left text-sm ${
              activeMenuId === item.id
                ? "bg-emerald-700 font-semibold text-white"
                : "hover:bg-slate-100"
            }`}
          >
            {item.label}
          </button>
        ))}
      </nav>

      <button
        onClick={logout}
        className="mt-6 w-full rounded-lg border border-red-300 py-2 text-sm font-medium text-red-700"
      >
        Keluar
      </button>
    </aside>
  );
};

// ============================================================================
// 4. Halaman Manajemen User (Khusus Role ADMIN)
// ============================================================================

export const AdminUserManagementPage: React.FC<{
  users: ManagedUserRow[];
  onRoleChange: (userId: string, newRole: RoleCode) => Promise<void>;
  onDeleteUser: (userId: string) => Promise<void>;
}> = ({ users, onRoleChange, onDeleteUser }) => {
  const { user, hasPermission } = useRbacAuth();

  // Guard di level komponen UI agar user non-Admin tidak dapat melihat tabel ini
  if (!hasPermission("MANAGE_USERS")) {
    return (
      <div className="rounded-xl border border-amber-300 bg-amber-50 p-4 text-sm text-amber-900">
        Akses dibatasi. Hanya Admin yang dapat mengelola akun dan hak akses pengguna.
      </div>
    );
  }

  return (
    <section className="space-y-4">
      <header>
        <h2 className="text-lg font-bold">Manajemen Pengguna & Hak Akses (Admin)</h2>
        <p className="text-sm text-slate-600">
          Ubah role pengguna, pantau status kunci brute-force, atau hapus akun.
        </p>
      </header>

      <div className="overflow-x-auto rounded-xl border">
        <table className="w-full text-left text-sm">
          <thead className="bg-slate-50">
            <tr>
              <th className="p-3">Nama</th>
              <th className="p-3">Email</th>
              <th className="p-3">Role</th>
              <th className="p-3">Status Keamanan</th>
              <th className="p-3 text-right">Aksi</th>
            </tr>
          </thead>
          <tbody>
            {users.map((row) => {
              const isSelf = row.id === user?.id;
              return (
                <tr key={row.id} className="border-t">
                  <td className="p-3 font-medium">{row.fullName}</td>
                  <td className="p-3">{row.email}</td>
                  <td className="p-3">
                    {hasPermission("ASSIGN_ROLES") ? (
                      <select
                        disabled={isSelf}
                        value={row.role}
                        onChange={(e) =>
                          onRoleChange(row.id, e.target.value as RoleCode)
                        }
                        className="rounded border px-2 py-1"
                      >
                        <option value="ADMIN">ADMIN</option>
                        <option value="EDITOR">EDITOR</option>
                        <option value="VIEWER">VIEWER</option>
                      </select>
                    ) : (
                      row.role
                    )}
                  </td>
                  <td className="p-3">
                    {row.lockedUntil
                      ? "Terkunci (Brute-Force)"
                      : row.isActive
                      ? "Aktif"
                      : "Nonaktif"}
                  </td>
                  <td className="p-3 text-right">
                    {/* Tombol hapus hanya tampil untuk user yang punya izin DELETE_DATA */}
                    {hasPermission("DELETE_DATA") && !isSelf && (
                      <button
                        onClick={() => onDeleteUser(row.id)}
                        className="rounded bg-red-600 px-3 py-1 text-xs font-semibold text-white"
                      >
                        Hapus Akun
                      </button>
                    )}
                  </td>
                </tr>
              );
            })}
          </tbody>
        </table>
      </div>
    </section>
  );
};
