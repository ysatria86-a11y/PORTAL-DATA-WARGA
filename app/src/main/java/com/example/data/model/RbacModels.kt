package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class UserRole(
    val label: String,
    val code: String,
    val badgeLabel: String,
    val description: String
) {
    ADMIN(
        label = "Admin",
        code = "ADMIN",
        badgeLabel = "Admin",
        description = "Akses penuh ke semua fitur, membuat/menghapus akun user, mengubah role user lain, pengaturan sistem, backup/restore, dan log aktivitas."
    ),
    EDITOR(
        label = "Editor / Staff",
        code = "EDITOR",
        badgeLabel = "Editor / Staff",
        description = "Dapat melihat, menambah, dan mengedit data warga, surat, pengumuman, serta transaksi keuangan tanpa akses hapus permanen atau pengaturan sistem."
    ),
    VIEWER(
        label = "Viewer / User Biasa",
        code = "VIEWER",
        badgeLabel = "Viewer / Warga",
        description = "Akses baca informasi lingkungan & laporan keuangan, melihat tagihan & bayar iuran, mengajukan surat & memantau status, menyampaikan pengaduan, serta mengikuti agenda RT."
    );

    companion object {
        fun fromLabel(raw: String?): UserRole {
            val q = raw?.trim().orEmpty()
            return entries.firstOrNull {
                it.label.equals(q, ignoreCase = true) ||
                    it.code.equals(q, ignoreCase = true) ||
                    it.badgeLabel.equals(q, ignoreCase = true)
            } ?: VIEWER
        }
    }
}

enum class RbacPermission(val code: String, val label: String) {
    VIEW_ANNOUNCEMENTS("view_announcements", "Melihat informasi lingkungan & pengumuman"),
    JOIN_AGENDA("join_agenda", "Mengikuti agenda kegiatan RT"),
    VIEW_DUES("view_dues", "Melihat tagihan iuran"),
    PAY_DUES("pay_dues", "Melakukan pembayaran iuran"),
    SUBMIT_LETTER("submit_letter", "Mengajukan surat pengantar"),
    VIEW_LETTER_STATUS("view_letter_status", "Melihat status pengajuan surat & pengaduan"),
    SUBMIT_COMPLAINT("submit_complaint", "Menyampaikan pengaduan warga"),
    VIEW_FINANCE_REPORT("view_finance_report", "Melihat laporan keuangan yang dipublikasikan"),
    VIEW_CITIZEN_RECORDS("view_citizen_records", "Melihat data lengkap warga, KK & klasifikasi prioritas"),
    CREATE_DATA("create_data", "Menambah data warga, KK, pengumuman & kas"),
    EDIT_DATA("edit_data", "Mengedit data warga, KK, pengumuman & kas"),
    APPROVE_WORKFLOW("approve_workflow", "Menyetujui surat, pengeluaran kas & verifikasi pembayaran"),
    DELETE_DATA("delete_data", "Menghapus data permanen"),
    MANAGE_SYSTEM_SETTINGS("manage_system_settings", "Mengakses pengaturan sistem, tarif & template surat"),
    BACKUP_RESTORE("backup_restore", "Backup & restore database Firestore (JSON)"),
    MANAGE_USERS("manage_users", "Membuat/menghapus akun user & mengubah role user lain"),
    VIEW_ACTIVITY_LOGS("view_activity_logs", "Melihat log aktivitas keamanan & audit sistem")
}

object RbacPolicy {
    private val viewerPermissions: Set<RbacPermission> = setOf(
        RbacPermission.VIEW_ANNOUNCEMENTS,
        RbacPermission.JOIN_AGENDA,
        RbacPermission.VIEW_DUES,
        RbacPermission.PAY_DUES,
        RbacPermission.SUBMIT_LETTER,
        RbacPermission.VIEW_LETTER_STATUS,
        RbacPermission.SUBMIT_COMPLAINT,
        RbacPermission.VIEW_FINANCE_REPORT
    )

    private val editorPermissions: Set<RbacPermission> = viewerPermissions + setOf(
        RbacPermission.VIEW_CITIZEN_RECORDS,
        RbacPermission.CREATE_DATA,
        RbacPermission.EDIT_DATA,
        RbacPermission.APPROVE_WORKFLOW
    )

    private val adminPermissions: Set<RbacPermission> = RbacPermission.entries.toSet()

    fun permissionsFor(role: UserRole): Set<RbacPermission> = when (role) {
        UserRole.ADMIN -> adminPermissions
        UserRole.EDITOR -> editorPermissions
        UserRole.VIEWER -> viewerPermissions
    }

    fun hasPermission(role: UserRole, permission: RbacPermission): Boolean =
        permission in permissionsFor(role)
}

@Keep
@IgnoreExtraProperties
data class RbacUserAccount(
    @DocumentId
    val id: String = "",
    val userId: String = "",
    val email: String = "",
    val fullName: String = "",
    val role: String = UserRole.VIEWER.label,
    val passwordHash: String = "",
    val isActive: Boolean = true,
    val isPrimaryOwner: Boolean = false,
    val failedLoginAttempts: Int = 0,
    val lockedUntilMillis: Long = 0L,
    val resetTokenHash: String = "",
    val resetTokenExpiresAtMillis: Long = 0L,
    val activeSessionJti: String = "",
    val lastLoginAtMillis: Long = 0L,
    @ServerTimestamp
    val createdAt: Timestamp? = null,
    @ServerTimestamp
    val updatedAt: Timestamp? = null
) {
    fun roleEnum(): UserRole = UserRole.fromLabel(role)

    fun toCreateMap(ownerUid: String): Map<String, Any> = mapOf(
        "userId" to ownerUid,
        "email" to email.trim().lowercase().take(120),
        "fullName" to fullName.trim().ifBlank { "Pengguna RT 02" }.take(120),
        "role" to UserRole.fromLabel(role).label,
        "passwordHash" to passwordHash.take(256),
        "isActive" to isActive,
        "isPrimaryOwner" to isPrimaryOwner,
        "failedLoginAttempts" to failedLoginAttempts.coerceIn(0, 100),
        "lockedUntilMillis" to lockedUntilMillis.coerceAtLeast(0L),
        "resetTokenHash" to resetTokenHash.take(128),
        "resetTokenExpiresAtMillis" to resetTokenExpiresAtMillis.coerceAtLeast(0L),
        "activeSessionJti" to activeSessionJti.take(128),
        "lastLoginAtMillis" to lastLoginAtMillis.coerceAtLeast(0L),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    fun toUpdateMap(): Map<String, Any> = mapOf(
        "email" to email.trim().lowercase().take(120),
        "fullName" to fullName.trim().ifBlank { "Pengguna RT 02" }.take(120),
        "role" to UserRole.fromLabel(role).label,
        "passwordHash" to passwordHash.take(256),
        "isActive" to isActive,
        "isPrimaryOwner" to isPrimaryOwner,
        "failedLoginAttempts" to failedLoginAttempts.coerceIn(0, 100),
        "lockedUntilMillis" to lockedUntilMillis.coerceAtLeast(0L),
        "resetTokenHash" to resetTokenHash.take(128),
        "resetTokenExpiresAtMillis" to resetTokenExpiresAtMillis.coerceAtLeast(0L),
        "activeSessionJti" to activeSessionJti.take(128),
        "lastLoginAtMillis" to lastLoginAtMillis.coerceAtLeast(0L),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class ActivityLogEntry(
    @DocumentId
    val id: String = "",
    val userId: String = "",
    val actorEmail: String = "",
    val actorName: String = "",
    val actorRole: String = "",
    val action: String = "",
    val target: String = "",
    val status: String = "SUCCESS",
    val timestampMillis: Long = System.currentTimeMillis(),
    @ServerTimestamp
    val createdAt: Timestamp? = null
) {
    fun toCreateMap(ownerUid: String): Map<String, Any> = mapOf(
        "userId" to ownerUid,
        "actorEmail" to actorEmail.trim().take(120),
        "actorName" to actorName.trim().take(120),
        "actorRole" to actorRole.trim().take(40),
        "action" to action.trim().take(80),
        "target" to target.trim().take(240),
        "status" to status.trim().take(30),
        "timestampMillis" to timestampMillis.coerceAtLeast(0L),
        "createdAt" to FieldValue.serverTimestamp()
    )
}

enum class ComplaintCategory(val label: String) {
    KEBERSIHAN("Kebersihan & Sampah"),
    KEAMANAN("Keamanan Lingkungan"),
    FASILITAS("Perbaikan Fasilitas RT"),
    PELAYANAN("Pelayanan Administrasi"),
    LAINNYA("Pengaduan Lainnya");

    companion object {
        fun fromLabel(raw: String?): ComplaintCategory =
            entries.firstOrNull { it.label.equals(raw?.trim(), ignoreCase = true) } ?: LAINNYA
    }
}

enum class ComplaintStatus(val label: String) {
    MENUNGGU("Menunggu Tindak Lanjut"),
    DIPROSES("Sedang Diproses"),
    SELESAI("Selesai");

    companion object {
        fun fromLabel(raw: String?): ComplaintStatus =
            entries.firstOrNull { it.label.equals(raw?.trim(), ignoreCase = true) } ?: MENUNGGU
    }
}

@Keep
@IgnoreExtraProperties
data class CitizenComplaint(
    @DocumentId
    val id: String = "",
    val userId: String = "",
    val reporterName: String = "",
    val reporterEmail: String = "",
    val kategori: String = ComplaintCategory.KEBERSIHAN.label,
    val judul: String = "",
    val deskripsi: String = "",
    val lokasi: String = "",
    val status: String = ComplaintStatus.MENUNGGU.label,
    val tanggapanPengurus: String = "",
    val tanggalLapor: String = "",
    @ServerTimestamp
    val createdAt: Timestamp? = null,
    @ServerTimestamp
    val updatedAt: Timestamp? = null
) {
    fun categoryEnum(): ComplaintCategory = ComplaintCategory.fromLabel(kategori)
    fun statusEnum(): ComplaintStatus = ComplaintStatus.fromLabel(status)

    fun toCreateMap(ownerUid: String): Map<String, Any> = mapOf(
        "userId" to ownerUid,
        "reporterName" to reporterName.trim().ifBlank { "Warga RT 02" }.take(120),
        "reporterEmail" to reporterEmail.trim().take(120),
        "kategori" to ComplaintCategory.fromLabel(kategori).label,
        "judul" to judul.trim().take(120),
        "deskripsi" to deskripsi.trim().take(600),
        "lokasi" to lokasi.trim().take(120),
        "status" to ComplaintStatus.fromLabel(status).label,
        "tanggapanPengurus" to tanggapanPengurus.trim().take(400),
        "tanggalLapor" to tanggalLapor.trim().take(40),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    fun toUpdateMap(): Map<String, Any> = mapOf(
        "reporterName" to reporterName.trim().ifBlank { "Warga RT 02" }.take(120),
        "reporterEmail" to reporterEmail.trim().take(120),
        "kategori" to ComplaintCategory.fromLabel(kategori).label,
        "judul" to judul.trim().take(120),
        "deskripsi" to deskripsi.trim().take(600),
        "lokasi" to lokasi.trim().take(120),
        "status" to ComplaintStatus.fromLabel(status).label,
        "tanggapanPengurus" to tanggapanPengurus.trim().take(400),
        "tanggalLapor" to tanggalLapor.trim().take(40),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class AgendaRsvp(
    @DocumentId
    val id: String = "",
    val userId: String = "",
    val announcementId: String = "",
    val participantEmail: String = "",
    val participantName: String = "",
    val status: String = "Hadir",
    @ServerTimestamp
    val createdAt: Timestamp? = null,
    @ServerTimestamp
    val updatedAt: Timestamp? = null
) {
    fun toCreateMap(ownerUid: String): Map<String, Any> = mapOf(
        "userId" to ownerUid,
        "announcementId" to announcementId.trim().take(128),
        "participantEmail" to participantEmail.trim().lowercase().take(120),
        "participantName" to participantName.trim().ifBlank { "Warga RT 02" }.take(120),
        "status" to status.trim().ifBlank { "Hadir" }.take(30),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

data class ActiveRbacSession(
    val accountId: String = "",
    val email: String = "",
    val fullName: String = "",
    val role: UserRole = UserRole.ADMIN,
    val jwtToken: String = "",
    val jti: String = "",
    val isGoogleOwnerFallback: Boolean = true
) {
    fun hasPermission(permission: RbacPermission): Boolean =
        RbacPolicy.hasPermission(role, permission)
}
