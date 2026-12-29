-- =============================================================================
-- Sistem Administrasi Warga RT/RW - Skema Database RBAC & Keamanan Akun (OWASP)
-- Kompatibel dengan PostgreSQL 15+ (dengan penyesuaian ringan untuk MySQL 8+)
-- =============================================================================

-- 1. Tabel Roles
-- Menyimpan daftar peran (Admin, Editor/Staff, Viewer/Warga) secara terpisah
-- agar pengelolaan hak akses terpusat dan auditabel.
CREATE TABLE roles (
    id              SERIAL PRIMARY KEY,
    code            VARCHAR(32)  NOT NULL UNIQUE,   -- 'ADMIN', 'EDITOR', 'VIEWER'
    display_name    VARCHAR(80)  NOT NULL,
    description     TEXT         NOT NULL,
    is_system_role  BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at      TIMESTAMPTZ  NOT NULL DEFAULT NOW()
);

-- 2. Tabel Permissions
-- Daftar granular kemampuan sistem (least privilege). Setiap endpoint API
-- dan komponen UI memeriksa permission code, bukan hanya nama role statis.
CREATE TABLE permissions (
    id              SERIAL PRIMARY KEY,
    code            VARCHAR(64)  NOT NULL UNIQUE,   -- mis. 'DELETE_DATA', 'VIEW_ANNOUNCEMENTS'
    category        VARCHAR(40)  NOT NULL,          -- 'AUTH', 'DATA', 'FINANCE', 'LETTER', 'SYSTEM'
    description     TEXT         NOT NULL,
    created_at      TIMESTAMPTZ  NOT NULL DEFAULT NOW()
);

-- 3. Tabel Pivot Role <-> Permissions (Many-to-Many)
-- Memisahkan mapping role ke permission agar kebijakan akses dapat diperbarui
-- tanpa mengubah kode aplikasi secara keras.
CREATE TABLE role_permissions (
    role_id         INTEGER NOT NULL REFERENCES roles(id) ON DELETE CASCADE,
    permission_id   INTEGER NOT NULL REFERENCES permissions(id) ON DELETE CASCADE,
    granted_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    PRIMARY KEY (role_id, permission_id)
);

-- 4. Tabel Users
-- Keamanan akun OWASP:
-- - password_hash menyimpan hash Argon2id/bcrypt (tidak pernah plaintext).
-- - failed_login_attempts & locked_until mencegah serangan brute-force (maks 5x gagal -> kunci 10 menit).
-- - reset_token_hash menyimpan SHA-256 hash dari token reset 15 menit (bukan token mentah).
-- - active_session_jti mendukung pencabutan token JWT saat Logout atau Ubah Password.
CREATE TABLE users (
    id                      UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    full_name               VARCHAR(120) NOT NULL,
    email                   VARCHAR(255) NOT NULL UNIQUE,
    password_hash           TEXT         NOT NULL,
    role_id                 INTEGER      NOT NULL REFERENCES roles(id) ON DELETE RESTRICT,
    house_block             VARCHAR(32)  NULL,      -- Nomor rumah/KK opsional untuk identifikasi warga
    is_active               BOOLEAN      NOT NULL DEFAULT TRUE,

    -- Proteksi Brute-Force
    failed_login_attempts   SMALLINT     NOT NULL DEFAULT 0 CHECK (failed_login_attempts >= 0),
    locked_until            TIMESTAMPTZ  NULL,

    -- Reset Password via Email (kedaluwarsa 15 menit)
    reset_token_hash        CHAR(64)     NULL,      -- SHA-256 hex digest dari token reset
    reset_token_expires_at  TIMESTAMPTZ  NULL,

    -- Manajemen Sesi & Pencabutan JWT
    active_session_jti      UUID         NULL,
    password_changed_at     TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    last_login_at           TIMESTAMPTZ  NULL,
    created_at              TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at              TIMESTAMPTZ  NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_users_email ON users (LOWER(email));
CREATE INDEX idx_users_role_id ON users (role_id);
CREATE INDEX idx_users_reset_token_hash ON users (reset_token_hash) WHERE reset_token_hash IS NOT NULL;

-- 5. Tabel Activity Logs (Audit Trail Admin)
-- Mencatat login gagal, penguncian akun, perubahan role, reset password, dan mutasi data penting.
CREATE TABLE activity_logs (
    id              BIGSERIAL PRIMARY KEY,
    actor_user_id   UUID         NULL REFERENCES users(id) ON DELETE SET NULL,
    actor_email     VARCHAR(255) NOT NULL,
    actor_role      VARCHAR(32)  NOT NULL,
    action          VARCHAR(64)  NOT NULL,          -- 'LOGIN_SUCCESS', 'LOGIN_FAILED', 'ACCOUNT_LOCKED', 'ROLE_CHANGED', dll.
    target_resource VARCHAR(120) NULL,
    details         TEXT         NOT NULL,
    ip_address      INET         NULL,
    user_agent      TEXT         NULL,
    created_at      TIMESTAMPTZ  NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_activity_logs_created_at ON activity_logs (created_at DESC);
CREATE INDEX idx_activity_logs_actor ON activity_logs (actor_user_id);

-- =============================================================================
-- Seed Awal: Roles & Permissions
-- =============================================================================
INSERT INTO roles (code, display_name, description) VALUES
('ADMIN',  'Admin (Ketua RT / Superadmin)', 'Akses penuh termasuk kelola akun user, ubah role, hapus permanen, backup JSON, pengaturan sistem, dan log aktivitas.'),
('EDITOR', 'Editor / Staff Pengurus',     'Dapat melihat, menambah, mengedit data warga/keuangan/surat dan menyetujui alur kerja, tanpa hapus permanen atau pengaturan sistem.'),
('VIEWER', 'Viewer / Warga Biasa',        'Akses baca pengumuman & laporan keuangan terpublikasi, bayar iuran, ajukan surat, kirim pengaduan, dan ikut agenda RT.');

INSERT INTO permissions (code, category, description) VALUES
('MANAGE_USERS',           'AUTH',    'Membuat, menghapus, mengaktifkan/menonaktifkan akun user dan membuka kunci brute-force'),
('ASSIGN_ROLES',           'AUTH',    'Mengubah role user lain'),
('VIEW_ACTIVITY_LOGS',     'AUTH',    'Melihat riwayat log aktivitas keamanan dan audit'),
('MANAGE_SYSTEM_SETTINGS', 'SYSTEM',  'Mengubah pengaturan sistem, tarif iuran, dan template kop surat'),
('BACKUP_RESTORE',         'SYSTEM',  'Melakukan ekspor/impor backup database JSON'),
('VIEW_CITIZEN_RECORDS',   'DATA',    'Melihat daftar lengkap warga dan Kartu Keluarga (PII)'),
('CREATE_DATA',            'DATA',    'Menambah data warga, pengumuman, transaksi kas, dan tagihan'),
('EDIT_DATA',              'DATA',    'Mengubah data warga, pengumuman, transaksi, dan surat'),
('APPROVE_WORKFLOW',       'DATA',    'Menyetujui pengajuan surat, transaksi kas, dan verifikasi iuran'),
('DELETE_DATA',            'DATA',    'Menghapus data secara permanen'),
('VIEW_ANNOUNCEMENTS',     'CITIZEN', 'Melihat informasi dan pengumuman lingkungan RT'),
('JOIN_AGENDA',            'CITIZEN', 'Mendaftar/mengikuti agenda kegiatan RT'),
('VIEW_DUES',              'FINANCE', 'Melihat tagihan iuran warga'),
('PAY_DUES',               'FINANCE', 'Melakukan dan mengunggah bukti pembayaran iuran'),
('SUBMIT_LETTER',          'LETTER',  'Mengajukan permohonan surat pengantar'),
('VIEW_LETTER_STATUS',     'LETTER',  'Melihat status pengajuan surat milik warga'),
('SUBMIT_COMPLAINT',       'CITIZEN', 'Menyampaikan pengaduan lingkungan dan melihat statusnya'),
('VIEW_FINANCE_REPORT',    'FINANCE', 'Melihat laporan keuangan RT yang dipublikasikan');

-- Mapping ADMIN: Semua permission
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r CROSS JOIN permissions p WHERE r.code = 'ADMIN';

-- Mapping EDITOR: Semua kecuali MANAGE_USERS, ASSIGN_ROLES, VIEW_ACTIVITY_LOGS, MANAGE_SYSTEM_SETTINGS, BACKUP_RESTORE, DELETE_DATA
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM roles r
JOIN permissions p ON p.code NOT IN (
    'MANAGE_USERS', 'ASSIGN_ROLES', 'VIEW_ACTIVITY_LOGS',
    'MANAGE_SYSTEM_SETTINGS', 'BACKUP_RESTORE', 'DELETE_DATA'
)
WHERE r.code = 'EDITOR';

-- Mapping VIEWER: Hak baca lingkungan, tagihan & bayar iuran, ajukan surat & cek status, pengaduan, laporan keuangan, ikut agenda
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM roles r
JOIN permissions p ON p.code IN (
    'VIEW_ANNOUNCEMENTS', 'JOIN_AGENDA', 'VIEW_DUES', 'PAY_DUES',
    'SUBMIT_LETTER', 'VIEW_LETTER_STATUS', 'SUBMIT_COMPLAINT', 'VIEW_FINANCE_REPORT'
)
WHERE r.code = 'VIEWER';
