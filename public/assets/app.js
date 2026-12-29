/* ============================================================================
 * Data Warga RT 02 RW 08 Pasir Kuda — HTML Web Edition Core Engine
 * - Penyimpanan lokal (localStorage) dengan data contoh RT 02 RW 08
 * - RBAC (ADMIN / EDITOR / VIEWER) & penyembunyian menu otomatis
 * - Proteksi password OWASP-style: kompleksitas >=8 (besar, kecil, angka),
 *   hashing PBKDF2-SHA256 via Web Crypto API, lockout 5x gagal = 10 menit,
 *   token reset password kedaluwarsa 15 menit
 * - Sanitasi HTML (esc) untuk mencegah XSS
 * ============================================================================ */

(function (window) {
  "use strict";

  const STORAGE_KEY = "rt02_warga_web_db_v1";
  const SESSION_KEY = "rt02_warga_session_v1";
  const MAX_FAILED_ATTEMPTS = 5;
  const LOCKOUT_MS = 10 * 60 * 1000;
  const RESET_TTL_MS = 15 * 60 * 1000;

  const ROLE_LABELS = {
    ADMIN: "Admin",
    EDITOR: "Editor / Staff",
    VIEWER: "Viewer / Warga"
  };

  const ROLE_PERMISSIONS = {
    ADMIN: [
      "VIEW_ANNOUNCEMENTS", "JOIN_AGENDA", "VIEW_DUES", "PAY_DUES",
      "SUBMIT_LETTER", "VIEW_LETTER_STATUS", "SUBMIT_COMPLAINT", "VIEW_FINANCE_REPORT",
      "VIEW_CITIZEN_RECORDS", "CREATE_DATA", "EDIT_DATA", "APPROVE_WORKFLOW",
      "DELETE_DATA", "MANAGE_SYSTEM_SETTINGS", "BACKUP_RESTORE",
      "MANAGE_USERS", "VIEW_ACTIVITY_LOGS"
    ],
    EDITOR: [
      "VIEW_ANNOUNCEMENTS", "JOIN_AGENDA", "VIEW_DUES", "PAY_DUES",
      "SUBMIT_LETTER", "VIEW_LETTER_STATUS", "SUBMIT_COMPLAINT", "VIEW_FINANCE_REPORT",
      "VIEW_CITIZEN_RECORDS", "CREATE_DATA", "EDIT_DATA", "APPROVE_WORKFLOW"
    ],
    VIEWER: [
      "VIEW_ANNOUNCEMENTS", "JOIN_AGENDA", "VIEW_DUES", "PAY_DUES",
      "SUBMIT_LETTER", "VIEW_LETTER_STATUS", "SUBMIT_COMPLAINT", "VIEW_FINANCE_REPORT"
    ]
  };

  const PERMISSION_LABELS = {
    VIEW_ANNOUNCEMENTS: "Melihat pengumuman & agenda RT",
    JOIN_AGENDA: "Mengikuti agenda kegiatan RT (RSVP)",
    VIEW_DUES: "Melihat tagihan iuran warga",
    PAY_DUES: "Melakukan pembayaran iuran",
    SUBMIT_LETTER: "Mengajukan surat pengantar",
    VIEW_LETTER_STATUS: "Melihat status surat & pengaduan",
    SUBMIT_COMPLAINT: "Menyampaikan pengaduan warga",
    VIEW_FINANCE_REPORT: "Melihat laporan keuangan terpublikasi",
    VIEW_CITIZEN_RECORDS: "Melihat database lengkap Warga & KK",
    CREATE_DATA: "Menambah data warga, pengumuman & kas",
    EDIT_DATA: "Mengedit data warga, surat & kas",
    APPROVE_WORKFLOW: "Persetujuan Ketua RT & verifikasi bendahara",
    DELETE_DATA: "Menghapus data permanen",
    MANAGE_SYSTEM_SETTINGS: "Mengatur tarif iuran & template kop surat",
    BACKUP_RESTORE: "Backup & restore database JSON",
    MANAGE_USERS: "Kelola akun user & ubah role",
    VIEW_ACTIVITY_LOGS: "Melihat log aktivitas keamanan"
  };

  const LETTER_TEMPLATES = [
    "Surat Pengantar KTP",
    "Surat Pengantar KK",
    "Surat Keterangan Domisili",
    "Surat Keterangan Tidak Mampu",
    "Surat Keterangan Usaha",
    "Surat Pengantar SKCK",
    "Surat Keterangan Kelahiran",
    "Surat Keterangan Kematian",
    "Surat Keterangan Pindah",
    "Surat Keterangan Belum Menikah",
    "Surat Pengantar Umum"
  ];

  const INCOME_CATEGORIES = [
    "Iuran bulanan warga",
    "Sumbangan warga",
    "Dana kegiatan",
    "Bantuan atau donasi",
    "Pemasukan lainnya"
  ];

  const EXPENSE_CATEGORIES = [
    "Kebersihan",
    "Keamanan",
    "Perawatan fasilitas",
    "Kegiatan sosial",
    "Operasional RT",
    "Pengeluaran lainnya"
  ];

  const DUES_TYPES = [
    "Iuran Keamanan",
    "Iuran Kebersihan",
    "Iuran Sosial",
    "Iuran Bulanan",
    "Iuran Khusus Kegiatan"
  ];

  // ---------- Seed Database ----------
  function createSeedDb() {
    return {
      meta: {
        rt: "02",
        rw: "08",
        kelurahan: "Pasir Kuda",
        kecamatan: "Bogor Barat",
        kota: "Kota Bogor",
        ketuaRt: "Hendra Wijaya",
        sekretaris: "Bambang Sutrisno",
        bendahara: "Rina Kartika",
        rekening: "BCA 123-456-7890 a.n. Kas RT 02 RW 08",
        updatedAt: new Date().toISOString()
      },
      duesRates: {
        "Iuran Bulanan": 50000,
        "Iuran Keamanan": 25000,
        "Iuran Kebersihan": 20000,
        "Iuran Sosial": 15000,
        "Iuran Khusus Kegiatan": 30000
      },
      households: [
        { id: "kk_01", nomorKk: "3271041205800001", kepalaKeluarga: "Hendra Wijaya", alamat: "Jl. Pasir Kuda Raya No. 04", nomorRumah: "04", statusRumah: "Milik Sendiri" },
        { id: "kk_02", nomorKk: "3271042108860002", kepalaKeluarga: "Siti Aminah", alamat: "Gg. Melati No. 09", nomorRumah: "09", statusRumah: "Milik Sendiri" },
        { id: "kk_03", nomorKk: "3271040511910003", kepalaKeluarga: "Ahmad Fauzi", alamat: "Jl. Pasir Kuda Blok B No. 12A", nomorRumah: "12A", statusRumah: "Kontrak" },
        { id: "kk_04", nomorKk: "3271041803950004", kepalaKeluarga: "Dian Permatasari", alamat: "Gg. Anggrek Kost No. 18", nomorRumah: "18", statusRumah: "Kost" },
        { id: "kk_05", nomorKk: "3271040907780005", kepalaKeluarga: "Bambang Sutrisno", alamat: "Jl. Pasir Kuda Dalam No. 22", nomorRumah: "22", statusRumah: "Milik Sendiri" }
      ],
      residents: [
        { id: "w_01", kkId: "kk_01", nomorKk: "3271041205800001", nomorRumah: "04", nik: "3271041205800001", namaLengkap: "Hendra Wijaya", tempatLahir: "Bogor", tanggalLahir: "1980-05-12", jenisKelamin: "Laki-laki", agama: "Islam", statusPerkawinan: "Kawin", pekerjaan: "Karyawan Swasta", statusTinggal: "Tetap", prioritas: "", catatan: "" },
        { id: "w_02", kkId: "kk_01", nomorKk: "3271041205800001", nomorRumah: "04", nik: "3271045409830002", namaLengkap: "Rina Kartika", tempatLahir: "Bandung", tanggalLahir: "1983-09-14", jenisKelamin: "Perempuan", agama: "Islam", statusPerkawinan: "Kawin", pekerjaan: "Ibu Rumah Tangga", statusTinggal: "Tetap", prioritas: "", catatan: "" },
        { id: "w_03", kkId: "kk_01", nomorKk: "3271041205800001", nomorRumah: "04", nik: "3271040703080001", namaLengkap: "Rafi Pratama Wijaya", tempatLahir: "Bogor", tanggalLahir: "2008-03-07", jenisKelamin: "Laki-laki", agama: "Islam", statusPerkawinan: "Belum Kawin", pekerjaan: "Pelajar", statusTinggal: "Tetap", prioritas: "", catatan: "" },
        { id: "w_04", kkId: "kk_02", nomorKk: "3271042108860002", nomorRumah: "09", nik: "3271046108750003", namaLengkap: "Siti Aminah", tempatLahir: "Bogor", tanggalLahir: "1975-08-21", jenisKelamin: "Perempuan", agama: "Islam", statusPerkawinan: "Cerai Mati", pekerjaan: "Wiraswasta", statusTinggal: "Tetap", prioritas: "Penerima Bansos", catatan: "KPM BPNT aktif" },
        { id: "w_05", kkId: "kk_02", nomorKk: "3271042108860002", nomorRumah: "09", nik: "3271045506020004", namaLengkap: "Nadia Putri", tempatLahir: "Bogor", tanggalLahir: "2002-06-15", jenisKelamin: "Perempuan", agama: "Islam", statusPerkawinan: "Belum Kawin", pekerjaan: "Mahasiswa", statusTinggal: "Tetap", prioritas: "", catatan: "" },
        { id: "w_06", kkId: "kk_03", nomorKk: "3271040511910003", nomorRumah: "12A", nik: "3201020511910008", namaLengkap: "Ahmad Fauzi", tempatLahir: "Garut", tanggalLahir: "1991-11-05", jenisKelamin: "Laki-laki", agama: "Islam", statusPerkawinan: "Kawin", pekerjaan: "Teknisi Jaringan", statusTinggal: "Sementara", prioritas: "", catatan: "Warga kontrak 1 tahun" },
        { id: "w_07", kkId: "kk_03", nomorKk: "3271040511910003", nomorRumah: "12A", nik: "3201024804930005", namaLengkap: "Lestari Wulandari", tempatLahir: "Tasikmalaya", tanggalLahir: "1993-04-08", jenisKelamin: "Perempuan", agama: "Islam", statusPerkawinan: "Kawin", pekerjaan: "Guru Honorer", statusTinggal: "Sementara", prioritas: "", catatan: "" },
        { id: "w_08", kkId: "kk_04", nomorKk: "3271041803950004", nomorRumah: "18", nik: "3374015803980002", namaLengkap: "Dian Permatasari", tempatLahir: "Semarang", tanggalLahir: "1998-03-18", jenisKelamin: "Perempuan", agama: "Kristen", statusPerkawinan: "Belum Kawin", pekerjaan: "Desainer Grafis", statusTinggal: "Sementara", prioritas: "", catatan: "Penghuni kost" },
        { id: "w_09", kkId: "kk_04", nomorKk: "3271041803950004", nomorRumah: "18", nik: "3216021107990006", namaLengkap: "Bagas Nugroho", tempatLahir: "Bekasi", tanggalLahir: "1999-07-11", jenisKelamin: "Laki-laki", agama: "Islam", statusPerkawinan: "Belum Kawin", pekerjaan: "Staf Administrasi", statusTinggal: "Sementara", prioritas: "", catatan: "Penghuni kost" },
        { id: "w_10", kkId: "kk_05", nomorKk: "3271040907780005", nomorRumah: "22", nik: "3271040907780005", namaLengkap: "Bambang Sutrisno", tempatLahir: "Solo", tanggalLahir: "1978-07-09", jenisKelamin: "Laki-laki", agama: "Katolik", statusPerkawinan: "Kawin", pekerjaan: "PNS", statusTinggal: "Tetap", prioritas: "", catatan: "" },
        { id: "w_11", kkId: "kk_05", nomorKk: "3271040907780005", nomorRumah: "22", nik: "3271044312800007", namaLengkap: "Maria Susanti", tempatLahir: "Yogyakarta", tanggalLahir: "1980-12-03", jenisKelamin: "Perempuan", agama: "Katolik", statusPerkawinan: "Kawin", pekerjaan: "Perawat", statusTinggal: "Tetap", prioritas: "", catatan: "" },
        { id: "w_12", kkId: "kk_05", nomorKk: "3271040907780005", nomorRumah: "22", nik: "3271041101580009", namaLengkap: "Slamet Riyadi", tempatLahir: "Solo", tanggalLahir: "1958-01-11", jenisKelamin: "Laki-laki", agama: "Katolik", statusPerkawinan: "Kawin", pekerjaan: "Pensiunan", statusTinggal: "Tetap", prioritas: "Lansia", catatan: "Pendampingan posbindu" }
      ],
      announcements: [
        { id: "a_01", kategori: "Kerja Bakti", judul: "Kerja Bakti Bersih Saluran & Taman", tanggal: "2027-01-03", lokasi: "Sepanjang Jl. Pasir Kuda Raya", isi: "Diharapkan setiap KK mengirimkan perwakilan pukul 07.00 WIB dengan membawa alat kebersihan.", pinned: true, rsvps: ["warga@rt02.id"] },
        { id: "a_02", kategori: "Posyandu", judul: "Posyandu Balita & Lansia Bulan Januari", tanggal: "2027-01-10", lokasi: "Balai Warga RT 02 RW 08", isi: "Layanan timbang balita, vitamin, dan cek tensi lansia mulai pukul 08.30 - 11.30 WIB.", pinned: false, rsvps: [] },
        { id: "a_03", kategori: "Rapat RT", judul: "Musyawarah Evaluasi Kas & Keamanan", tanggal: "2027-01-17", lokasi: "Pos Kamling Utama", isi: "Pembahasan laporan kas semester lalu, jadwal ronda malam, dan rencana perbaikan lampu jalan.", pinned: true, rsvps: [] }
      ],
      complaints: [
        { id: "c_01", reporterName: "Siti Aminah", reporterEmail: "warga@rt02.id", kategori: "Perbaikan Fasilitas RT", judul: "Lampu jalan Gg. Melati padam", lokasi: "Gg. Melati dekat No. 09", deskripsi: "Dua lampu PJU mati sejak kemarin malam sehingga gang agak gelap.", status: "Sedang Diproses", tanggapan: "Sudah dijadwalkan penggantian lampu akhir pekan ini.", tanggal: "2026-12-26" }
      ],
      letters: [
        {
          id: "l_01",
          nomorSurat: "001/RT02-RW08/XII/2026",
          jenisSurat: "Surat Keterangan Domisili",
          residentId: "w_06",
          namaWarga: "Ahmad Fauzi",
          nik: "3201020511910008",
          nomorKk: "3271040511910003",
          ttl: "Garut, 05-11-1991",
          alamat: "Jl. Pasir Kuda Blok B No. 12A, RT 02 RW 08",
          keperluan: "Administrasi perpanjangan kerja",
          tanggalSurat: "2026-12-20",
          mode: "Pengurus",
          statusPersetujuan: "Disetujui",
          signedQr: true,
          signatureCode: "RT02-QR-2026-001A",
          lampiranNama: ""
        },
        {
          id: "l_02",
          nomorSurat: "002/RT02-RW08/XII/2026",
          jenisSurat: "Surat Pengantar SKCK",
          residentId: "w_05",
          namaWarga: "Nadia Putri",
          nik: "3271045506020004",
          nomorKk: "3271042108860002",
          ttl: "Bogor, 15-06-2002",
          alamat: "Gg. Melati No. 09, RT 02 RW 08",
          keperluan: "Persyaratan lamaran kerja",
          tanggalSurat: "2026-12-27",
          mode: "Online Warga",
          statusPersetujuan: "Menunggu",
          signedQr: false,
          signatureCode: "",
          lampiranNama: "ktp_nadia.jpg"
        }
      ],
      dues: [
        { id: "d_01", bulan: "2026-12", kkId: "kk_01", kepalaKeluarga: "Hendra Wijaya", noHp: "081234567890", jenis: "Iuran Bulanan", nominal: 50000, terbayar: 50000, metode: "Transfer", status: "Lunas", verifikasi: "Terverifikasi", buktiNama: "tf_hendra.jpg" },
        { id: "d_02", bulan: "2026-12", kkId: "kk_02", kepalaKeluarga: "Siti Aminah", noHp: "081298765432", jenis: "Iuran Kebersihan", nominal: 20000, terbayar: 10000, metode: "Tunai", status: "Sebagian", verifikasi: "Menunggu", buktiNama: "" },
        { id: "d_03", bulan: "2026-12", kkId: "kk_03", kepalaKeluarga: "Ahmad Fauzi", noHp: "081355551234", jenis: "Iuran Bulanan", nominal: 50000, terbayar: 0, metode: "-", status: "Belum Lunas", verifikasi: "Belum Ada", buktiNama: "" },
        { id: "d_04", bulan: "2026-12", kkId: "kk_05", kepalaKeluarga: "Bambang Sutrisno", noHp: "081122334455", jenis: "Iuran Keamanan", nominal: 25000, terbayar: 25000, metode: "Transfer", status: "Lunas", verifikasi: "Terverifikasi", buktiNama: "tf_bambang.jpg" }
      ],
      cashTransactions: [
        { id: "tx_01", tanggal: "2026-12-05", tipe: "Pemasukan", kategori: "Iuran bulanan warga", nominal: 850000, keterangan: "Rekap iuran bulan Desember tahap 1", approval: "Disetujui", buktiNama: "mutasi_des.jpg" },
        { id: "tx_02", tanggal: "2026-12-10", tipe: "Pemasukan", kategori: "Sumbangan warga", nominal: 300000, keterangan: "Donasi perbaikan lampu gang", approval: "Disetujui", buktiNama: "" },
        { id: "tx_03", tanggal: "2026-12-12", tipe: "Pengeluaran", kategori: "Kebersihan", nominal: 250000, keterangan: "Angkut sampah & alat kebersihan bulanan", approval: "Disetujui", buktiNama: "nota_kebersihan.jpg" },
        { id: "tx_04", tanggal: "2026-12-18", tipe: "Pengeluaran", kategori: "Perawatan fasilitas", nominal: 175000, keterangan: "Pembelian lampu LED PJU cadangan", approval: "Menunggu", buktiNama: "struk_lampu.jpg" }
      ],
      users: [
        {
          id: "u_admin",
          fullName: "Hendra Wijaya (Ketua RT)",
          email: "admin@rt02.id",
          role: "ADMIN",
          passwordHash: "",
          isActive: true,
          isPrimary: true,
          failedAttempts: 0,
          lockedUntil: 0,
          resetTokenHash: "",
          resetExpiresAt: 0
        },
        {
          id: "u_editor",
          fullName: "Rina Kartika (Sekretaris/Bendahara)",
          email: "staff@rt02.id",
          role: "EDITOR",
          passwordHash: "",
          isActive: true,
          isPrimary: false,
          failedAttempts: 0,
          lockedUntil: 0,
          resetTokenHash: "",
          resetExpiresAt: 0
        },
        {
          id: "u_viewer",
          fullName: "Siti Aminah (Warga)",
          email: "warga@rt02.id",
          role: "VIEWER",
          passwordHash: "",
          isActive: true,
          isPrimary: false,
          failedAttempts: 0,
          lockedUntil: 0,
          resetTokenHash: "",
          resetExpiresAt: 0
        }
      ],
      activityLogs: [
        { id: "log_1", ts: new Date().toISOString(), actor: "admin@rt02.id", role: "ADMIN", action: "SYSTEM_INIT", detail: "Database contoh RT 02 RW 08 Pasir Kuda siap digunakan." }
      ]
    };
  }

  // ---------- Storage Helpers ----------
  function loadDb() {
    try {
      const raw = localStorage.getItem(STORAGE_KEY);
      if (raw) {
        const parsed = JSON.parse(raw);
        if (parsed && Array.isArray(parsed.residents)) return parsed;
      }
    } catch (_) {
      // Fallback to fresh seed if storage corrupted
    }
    const seed = createSeedDb();
    saveDb(seed);
    return seed;
  }

  function saveDb(db) {
    db.meta = db.meta || {};
    db.meta.updatedAt = new Date().toISOString();
    localStorage.setItem(STORAGE_KEY, JSON.stringify(db));
  }

  function getSession() {
    try {
      const raw = localStorage.getItem(SESSION_KEY);
      if (!raw) return null;
      return JSON.parse(raw);
    } catch (_) {
      return null;
    }
  }

  function setSession(session) {
    if (!session) {
      localStorage.removeItem(SESSION_KEY);
    } else {
      localStorage.setItem(SESSION_KEY, JSON.stringify(session));
    }
  }

  function hasPermission(perm, roleOverride) {
    const role = roleOverride || (getSession() && getSession().role);
    if (!role || !ROLE_PERMISSIONS[role]) return false;
    return ROLE_PERMISSIONS[role].includes(perm);
  }

  function logActivity(action, detail) {
    const db = loadDb();
    const s = getSession();
    db.activityLogs.unshift({
      id: "log_" + Date.now() + "_" + Math.floor(Math.random() * 999),
      ts: new Date().toISOString(),
      actor: s ? s.email : "guest",
      role: s ? s.role : "-",
      action: action,
      detail: detail
    });
    if (db.activityLogs.length > 200) db.activityLogs.length = 200;
    saveDb(db);
  }

  // ---------- Security & Crypto Helpers (Web Crypto PBKDF2-SHA256) ----------
  function validatePassword(pw) {
    const hasMinLength = pw.length >= 8;
    const hasUpper = /[A-Z]/.test(pw);
    const hasLower = /[a-z]/.test(pw);
    const hasDigit = /\d/.test(pw);
    return {
      hasMinLength,
      hasUpper,
      hasLower,
      hasDigit,
      isValid: hasMinLength && hasUpper && hasLower && hasDigit
    };
  }

  function bufToHex(buffer) {
    return Array.from(new Uint8Array(buffer))
      .map((b) => b.toString(16).padStart(2, "0"))
      .join("");
  }

  function hexToBuf(hex) {
    const bytes = new Uint8Array(hex.length / 2);
    for (let i = 0; i < bytes.length; i++) {
      bytes[i] = parseInt(hex.substr(i * 2, 2), 16);
    }
    return bytes;
  }

  async function sha256Hex(text) {
    if (window.crypto && window.crypto.subtle) {
      const data = new TextEncoder().encode(text);
      const hash = await window.crypto.subtle.digest("SHA-256", data);
      return bufToHex(hash);
    }
    // Lightweight fallback only for insecure file:// origins without subtle crypto
    let h = 2166136261;
    for (let i = 0; i < text.length; i++) {
      h ^= text.charCodeAt(i);
      h = Math.imul(h, 16777619);
    }
    return ("00000000" + (h >>> 0).toString(16)).slice(-8);
  }

  async function hashPassword(plainPassword) {
    if (window.crypto && window.crypto.subtle) {
      const salt = window.crypto.getRandomValues(new Uint8Array(16));
      const keyMaterial = await window.crypto.subtle.importKey(
        "raw",
        new TextEncoder().encode(plainPassword),
        { name: "PBKDF2" },
        false,
        ["deriveBits"]
      );
      const derived = await window.crypto.subtle.deriveBits(
        { name: "PBKDF2", salt, iterations: 120000, hash: "SHA-256" },
        keyMaterial,
        256
      );
      return "pbkdf2$120000$" + bufToHex(salt) + "$" + bufToHex(derived);
    }
    const fallbackSalt = Math.random().toString(36).slice(2, 12);
    return "sha_fb$" + fallbackSalt + "$" + (await sha256Hex(fallbackSalt + ":" + plainPassword));
  }

  async function verifyPassword(plainPassword, storedHash) {
    if (!storedHash || !plainPassword) return false;
    const parts = storedHash.split("$");
    if (parts[0] === "pbkdf2" && parts.length === 4 && window.crypto && window.crypto.subtle) {
      const iter = parseInt(parts[1], 10);
      const salt = hexToBuf(parts[2]);
      const expected = parts[3];
      const keyMaterial = await window.crypto.subtle.importKey(
        "raw",
        new TextEncoder().encode(plainPassword),
        { name: "PBKDF2" },
        false,
        ["deriveBits"]
      );
      const derived = await window.crypto.subtle.deriveBits(
        { name: "PBKDF2", salt, iterations: iter, hash: "SHA-256" },
        keyMaterial,
        256
      );
      return constantTimeEq(bufToHex(derived), expected);
    }
    if (parts[0] === "sha_fb" && parts.length === 3) {
      return constantTimeEq(await sha256Hex(parts[1] + ":" + plainPassword), parts[2]);
    }
    return false;
  }

  function constantTimeEq(a, b) {
    if (a.length !== b.length) return false;
    let diff = 0;
    for (let i = 0; i < a.length; i++) diff |= a.charCodeAt(i) ^ b.charCodeAt(i);
    return diff === 0;
  }

  function generateResetToken() {
    const chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    let out = "";
    const rand = new Uint8Array(10);
    if (window.crypto && window.crypto.getRandomValues) {
      window.crypto.getRandomValues(rand);
    } else {
      for (let i = 0; i < 10; i++) rand[i] = Math.floor(Math.random() * 256);
    }
    for (let i = 0; i < 10; i++) {
      if (i === 5) out += "-";
      out += chars[rand[i] % chars.length];
    }
    return out;
  }

  // ---------- Safe Formatting & DOM Utilities ----------
  function esc(val) {
    return String(val == null ? "" : val)
      .replace(/&/g, "&amp;")
      .replace(/</g, "&lt;")
      .replace(/>/g, "&gt;")
      .replace(/"/g, "&quot;")
      .replace(/'/g, "&#39;");
  }

  function maskDigits(numStr, visibleEnd) {
    const s = String(numStr || "");
    const keep = visibleEnd || 4;
    if (s.length <= keep) return s;
    return "•".repeat(s.length - keep) + s.slice(-keep);
  }

  function rupiah(n) {
    const num = Number(n) || 0;
    return "Rp " + num.toLocaleString("id-ID");
  }

  function calcAge(birthDateStr) {
    if (!birthDateStr) return 0;
    const d = new Date(birthDateStr);
    if (isNaN(d.getTime())) return 0;
    const now = new Date();
    let age = now.getFullYear() - d.getFullYear();
    const m = now.getMonth() - d.getMonth();
    if (m < 0 || (m === 0 && now.getDate() < d.getDate())) age--;
    return Math.max(0, age);
  }

  function toast(msg, type) {
    let wrap = document.getElementById("toast-container");
    if (!wrap) {
      wrap = document.createElement("div");
      wrap.id = "toast-container";
      wrap.className = "toast-container";
      document.body.appendChild(wrap);
    }
    const el = document.createElement("div");
    el.className = "toast " + (type || "info");
    el.textContent = msg;
    wrap.appendChild(el);
    setTimeout(() => el.remove(), 3600);
  }

  function downloadFile(filename, content, mimeType) {
    const blob = new Blob([content], { type: mimeType });
    const url = URL.createObjectURL(blob);
    const a = document.createElement("a");
    a.href = url;
    a.download = filename;
    document.body.appendChild(a);
    a.click();
    a.remove();
    setTimeout(() => URL.revokeObjectURL(url), 1000);
  }

  function generateQrSvg(payloadText, size) {
    const dim = 21;
    const px = size || 96;
    const cell = px / dim;
    let seed = 0;
    for (let i = 0; i < payloadText.length; i++) {
      seed = (seed * 31 + payloadText.charCodeAt(i)) >>> 0;
    }
    let rects = "";
    const drawFinder = (ox, oy) => {
      for (let y = 0; y < 7; y++) {
        for (let x = 0; x < 7; x++) {
          const border = x === 0 || y === 0 || x === 6 || y === 6;
          const inner = x >= 2 && x <= 4 && y >= 2 && y <= 4;
          if (border || inner) {
            rects += `<rect x="${((ox + x) * cell).toFixed(2)}" y="${((oy + y) * cell).toFixed(2)}" width="${cell.toFixed(2)}" height="${cell.toFixed(2)}" fill="#111827"/>`;
          }
        }
      }
    };
    drawFinder(0, 0);
    drawFinder(dim - 7, 0);
    drawFinder(0, dim - 7);
    for (let y = 0; y < dim; y++) {
      for (let x = 0; x < dim; x++) {
        const inTL = x < 8 && y < 8;
        const inTR = x >= dim - 8 && y < 8;
        const inBL = x < 8 && y >= dim - 8;
        if (inTL || inTR || inBL) continue;
        seed = (seed * 1664525 + 1013904223) >>> 0;
        if ((seed & 1) === 1) {
          rects += `<rect x="${(x * cell).toFixed(2)}" y="${(y * cell).toFixed(2)}" width="${cell.toFixed(2)}" height="${cell.toFixed(2)}" fill="#111827"/>`;
        }
      }
    }
    return `<svg xmlns="http://www.w3.org/2000/svg" width="${px}" height="${px}" viewBox="0 0 ${px} ${px}" style="background:#fff;border:1px solid #cbd5e1;border-radius:6px;padding:3px;">${rects}</svg>`;
  }

  function requireAuth() {
    const s = getSession();
    if (!s) {
      window.location.href = "index.html";
      return null;
    }
    return s;
  }

  function renderAppShell(activeId, pageTitle, pageSubtitle) {
    const session = requireAuth();
    if (!session) return null;

    const menuItems = [
      { id: "dashboard", label: "Beranda", href: "dashboard.html", icon: "📊", perm: null },
      { id: "warga", label: "Data Warga & KK", href: "warga.html", icon: "👥", perm: "VIEW_CITIZEN_RECORDS" },
      { id: "komunikasi", label: "Info & Pengaduan", href: "komunikasi.html", icon: "📢", perm: "VIEW_ANNOUNCEMENTS" },
      { id: "surat", label: "Administrasi Surat", href: "surat.html", icon: "📄", perm: "SUBMIT_LETTER" },
      { id: "keuangan", label: "Keuangan & Iuran", href: "keuangan.html", icon: "💰", perm: "VIEW_DUES" },
      { id: "backup", label: "Backup & Restore", href: "backup.html", icon: "💾", perm: "BACKUP_RESTORE" },
      { id: "rbac", label: "User & RBAC", href: "rbac.html", icon: "🛡️", perm: "MANAGE_USERS" }
    ];

    const visibleMenus = menuItems.filter((m) => !m.perm || hasPermission(m.perm, session.role));
    const roleBadgeClass =
      session.role === "ADMIN" ? "badge-primary" :
      session.role === "EDITOR" ? "badge-cyan" : "badge-success";

    const sidebarEl = document.getElementById("sidebar");
    if (sidebarEl) {
      sidebarEl.innerHTML = `
        <div class="brand-row">
          <div class="brand-logo"><img src="assets/logo_sektor2_rt.png" alt="Logo Sektor 2 RT"></div>
          <div class="brand-text">
            <strong>Data Warga RT 02</strong>
            <span>RW 08 • Pasir Kuda</span>
          </div>
        </div>
        <nav class="nav-list">
          ${visibleMenus.map((m) => `
            <a class="nav-item ${m.id === activeId ? "active" : ""}" href="${m.href}">
              <span class="nav-icon">${m.icon}</span>
              <span>${esc(m.label)}</span>
            </a>
          `).join("")}
        </nav>
        <div class="sidebar-footer">
          <div style="padding:8px 10px;border-radius:12px;background:var(--bg);border:1px solid var(--outline-soft);">
            <div style="font-size:0.84rem;font-weight:700;color:var(--text);">${esc(session.fullName)}</div>
            <div style="font-size:0.74rem;color:var(--muted);margin-bottom:6px;">${esc(session.email)}</div>
            <span class="badge ${roleBadgeClass}">${esc(ROLE_LABELS[session.role] || session.role)}</span>
          </div>
          <button class="btn btn-outline btn-sm" id="btn-open-profile">🔑 Ubah Password</button>
          <button class="btn btn-danger btn-sm" id="btn-logout">Keluar Akun</button>
        </div>
      `;
    }

    const topbarEl = document.getElementById("topbar");
    if (topbarEl) {
      topbarEl.innerHTML = `
        <div style="display:flex;align-items:center;gap:10px;">
          <button class="btn btn-outline btn-sm mobile-menu-btn" id="btn-mobile-menu" aria-label="Buka Menu">☰</button>
          <div class="topbar-title">
            <h2>${esc(pageTitle)}</h2>
            <span>${esc(pageSubtitle || "RT 02 RW 08 • Kel. Pasir Kuda, Kec. Bogor Barat")}</span>
          </div>
        </div>
        <div class="topbar-actions">
          <span class="badge ${roleBadgeClass}">Role: ${esc(ROLE_LABELS[session.role] || session.role)}</span>
          <a href="index.html" class="btn btn-outline btn-sm">Ganti Akun</a>
        </div>
      `;
    }

    // Bind mobile menu & logout & profile change password
    const mobileBtn = document.getElementById("btn-mobile-menu");
    if (mobileBtn && sidebarEl) {
      mobileBtn.addEventListener("click", () => sidebarEl.classList.toggle("open"));
    }
    const logoutBtn = document.getElementById("btn-logout");
    if (logoutBtn) {
      logoutBtn.addEventListener("click", () => {
        logActivity("LOGOUT", "Pengguna keluar dari sesi web.");
        setSession(null);
        window.location.href = "index.html";
      });
    }
    const profileBtn = document.getElementById("btn-open-profile");
    if (profileBtn) {
      profileBtn.addEventListener("click", openChangePasswordModal);
    }

    ensureChangePasswordModal();
    return session;
  }

  function ensureChangePasswordModal() {
    if (document.getElementById("modal-change-password")) return;
    const div = document.createElement("div");
    div.id = "modal-change-password";
    div.className = "modal-backdrop hidden";
    div.innerHTML = `
      <div class="modal-card" style="max-width:460px;">
        <div class="modal-head">
          <h3>Ubah Password Akun</h3>
          <button class="btn btn-outline btn-sm" id="cp-close">Tutup</button>
        </div>
        <div class="alert alert-info">Password baru wajib minimal 8 karakter dan mengombinasikan huruf besar, huruf kecil, serta angka.</div>
        <div class="form-group">
          <label>Password Lama (kosongkan jika login demo belum ber-password)</label>
          <input type="password" class="input" id="cp-old" placeholder="Password saat ini">
        </div>
        <div class="form-group">
          <label>Password Baru</label>
          <input type="password" class="input" id="cp-new" placeholder="Min. 8 karakter (A-Z, a-z, 0-9)">
        </div>
        <div class="checklist" id="cp-checklist">
          <span id="cp-len">○ Minimal 8 karakter</span>
          <span id="cp-upper">○ Huruf besar (A-Z)</span>
          <span id="cp-lower">○ Huruf kecil (a-z)</span>
          <span id="cp-digit">○ Angka (0-9)</span>
        </div>
        <div class="form-group">
          <label>Konfirmasi Password Baru</label>
          <input type="password" class="input" id="cp-confirm" placeholder="Ulangi password baru">
        </div>
        <button class="btn btn-primary btn-block" id="cp-submit">Simpan Password Baru</button>
      </div>
    `;
    document.body.appendChild(div);

    const close = () => div.classList.add("hidden");
    div.querySelector("#cp-close").addEventListener("click", close);
    const newInput = div.querySelector("#cp-new");
    newInput.addEventListener("input", () => {
      const v = validatePassword(newInput.value);
      const mark = (id, ok, txt) => {
        const el = div.querySelector(id);
        el.textContent = (ok ? "✓ " : "○ ") + txt;
        el.className = ok ? "ok" : "";
      };
      mark("#cp-len", v.hasMinLength, "Minimal 8 karakter");
      mark("#cp-upper", v.hasUpper, "Huruf besar (A-Z)");
      mark("#cp-lower", v.hasLower, "Huruf kecil (a-z)");
      mark("#cp-digit", v.hasDigit, "Angka (0-9)");
    });

    div.querySelector("#cp-submit").addEventListener("click", async () => {
      const session = getSession();
      if (!session) return;
      const oldPw = div.querySelector("#cp-old").value;
      const newPw = newInput.value;
      const conf = div.querySelector("#cp-confirm").value;
      const v = validatePassword(newPw);
      if (!v.isValid) {
        toast("Password baru belum memenuhi syarat kompleksitas.", "error");
        return;
      }
      if (newPw !== conf) {
        toast("Konfirmasi password tidak cocok.", "error");
        return;
      }
      const db = loadDb();
      const user = db.users.find((u) => u.email.toLowerCase() === session.email.toLowerCase());
      if (!user) {
        toast("Akun tidak ditemukan.", "error");
        return;
      }
      if (user.passwordHash) {
        const ok = await verifyPassword(oldPw, user.passwordHash);
        if (!ok) {
          toast("Password lama tidak sesuai.", "error");
          return;
        }
      }
      user.passwordHash = await hashPassword(newPw);
      saveDb(db);
      logActivity("CHANGE_PASSWORD", "Password diperbarui untuk " + user.email);
      toast("Password berhasil diperbarui & dienkripsi.", "success");
      div.querySelector("#cp-old").value = "";
      newInput.value = "";
      div.querySelector("#cp-confirm").value = "";
      close();
    });
  }

  function openChangePasswordModal() {
    ensureChangePasswordModal();
    document.getElementById("modal-change-password").classList.remove("hidden");
  }

  window.RTApp = {
    ROLE_LABELS,
    ROLE_PERMISSIONS,
    PERMISSION_LABELS,
    LETTER_TEMPLATES,
    INCOME_CATEGORIES,
    EXPENSE_CATEGORIES,
    DUES_TYPES,
    MAX_FAILED_ATTEMPTS,
    LOCKOUT_MS,
    RESET_TTL_MS,
    createSeedDb,
    loadDb,
    saveDb,
    getSession,
    setSession,
    hasPermission,
    logActivity,
    validatePassword,
    sha256Hex,
    hashPassword,
    verifyPassword,
    generateResetToken,
    esc,
    maskDigits,
    rupiah,
    calcAge,
    toast,
    downloadFile,
    generateQrSvg,
    requireAuth,
    renderAppShell
  };
})(window);
