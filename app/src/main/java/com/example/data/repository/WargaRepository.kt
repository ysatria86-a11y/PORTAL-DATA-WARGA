package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.data.backup.BackupRestoreMode
import com.example.data.backup.FirestoreBackupHelper
import com.example.data.backup.FirestoreBackupPackage
import com.example.data.backup.RestoreSummary
import com.example.data.csv.CsvResidentRow
import com.example.data.firebase.OperationType
import com.example.data.firebase.handleFirestoreError
import com.example.data.model.ActivityLogEntry
import com.example.data.model.AgendaRsvp
import com.example.data.model.Announcement
import com.example.data.model.AnnouncementCategory
import com.example.data.model.CashCategory
import com.example.data.model.CashFlowType
import com.example.data.model.CashTransaction
import com.example.data.model.CitizenComplaint
import com.example.data.model.CoverLetter
import com.example.data.model.CsvImportSummary
import com.example.data.model.DashboardSummary
import com.example.data.model.DuesConfig
import com.example.data.model.DuesPaymentStatus
import com.example.data.model.DuesRecord
import com.example.data.model.DuesType
import com.example.data.model.ExpenseApprovalStatus
import com.example.data.model.FinanceReportHelper
import com.example.data.model.Household
import com.example.data.model.JenisKelamin
import com.example.data.model.LetterApprovalStatus
import com.example.data.model.LetterSignatureHelper
import com.example.data.model.LetterTemplateConfig
import com.example.data.model.RbacUserAccount
import com.example.data.model.Resident
import com.example.data.model.ResidentAgeUtils
import com.example.data.model.StatusRumah
import com.example.data.model.StatusTinggal
import com.example.data.model.TreasurerVerifyStatus
import com.example.data.model.UserRole
import com.example.data.sample.SampleRtData
import com.example.data.validation.IdentityValidator
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class WargaRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(expectedUid: String? = null): String {
        val uid = auth.currentUser?.uid
            ?: throw IllegalStateException("Pengurus RT harus masuk dengan Google terlebih dahulu.")
        if (expectedUid != null && expectedUid != uid) {
            throw IllegalStateException("Akun pengguna berubah; operasi dibatalkan.")
        }
        return uid
    }

    private data class CivicBaseSnapshot(
        val households: List<Household>,
        val residents: List<Resident>,
        val announcements: List<Announcement>,
        val letters: List<CoverLetter>
    )

    private data class FinanceSnapshot(
        val dues: List<DuesRecord>,
        val cashTransactions: List<CashTransaction>
    )

    fun observeDashboardSummary(userId: String): Flow<DashboardSummary> {
        val civicFlow = combine(
            observeHouseholds(userId),
            observeResidents(userId),
            observeAnnouncements(userId),
            observeLetters(userId)
        ) { households, residents, announcements, letters ->
            CivicBaseSnapshot(households, residents, announcements, letters)
        }
        val financeFlow = combine(
            observeDues(userId),
            observeCashTransactions(userId)
        ) { dues, cashTransactions ->
            FinanceSnapshot(dues, cashTransactions)
        }
        return combine(civicFlow, financeFlow) { civic, finance ->
            val households = civic.households
            val residents = civic.residents
            val announcements = civic.announcements
            val letters = civic.letters
            val dues = finance.dues
            val cashTransactions = finance.cashTransactions

            val kontrakOrKostKkIds = households
                .filter { it.statusRumahEnum() != StatusRumah.MILIK_SENDIRI }
                .map { it.id }
                .toSet()
            val kontrakOrKostNomorKk = households
                .filter { it.statusRumahEnum() != StatusRumah.MILIK_SENDIRI }
                .map { it.nomorKk }
                .toSet()

            val pendatangCount = residents.count { r ->
                r.statusTinggalEnum() == StatusTinggal.SEMENTARA ||
                    r.kkId in kontrakOrKostKkIds ||
                    r.nomorKk in kontrakOrKostNomorKk
            }
            val (ageBuckets, unknownAgeCount) = ResidentAgeUtils.calculateDistribution(residents)

            val currentMonth = FinanceReportHelper.currentBulanTahun()
            val allIncome = cashTransactions
                .filter { it.tipeEnum() == CashFlowType.PEMASUKAN }
                .sumOf { it.nominal }
            val allApprovedExpense = cashTransactions
                .filter {
                    it.tipeEnum() == CashFlowType.PENGELUARAN &&
                        it.persetujuanEnum() == ExpenseApprovalStatus.DISETUJUI
                }
                .sumOf { it.nominal }
            val monthIncome = cashTransactions
                .filter { it.bulanTahun == currentMonth && it.tipeEnum() == CashFlowType.PEMASUKAN }
                .sumOf { it.nominal }
            val monthApprovedExpense = cashTransactions
                .filter {
                    it.bulanTahun == currentMonth &&
                        it.tipeEnum() == CashFlowType.PENGELUARAN &&
                        it.persetujuanEnum() == ExpenseApprovalStatus.DISETUJUI
                }
                .sumOf { it.nominal }
            val pendingExpenseApprovalCount = cashTransactions.count {
                it.tipeEnum() == CashFlowType.PENGELUARAN &&
                    it.persetujuanEnum() == ExpenseApprovalStatus.MENUNGGU
            }

            val currentMonthDues = dues.filter { it.bulanTahun == currentMonth }.ifEmpty { dues }
            val iuranLunasCount = currentMonthDues.count { it.statusBayarEnum() == DuesPaymentStatus.LUNAS }
            val totalTunggakanIuran = dues.sumOf { it.sisaTagihan() }
            val pendingDuesVerifyCount = dues.count { it.verifikasiEnum() == TreasurerVerifyStatus.MENUNGGU }

            DashboardSummary(
                totalKk = households.size,
                totalWarga = residents.size,
                totalLakiLaki = residents.count { it.jenisKelaminEnum() == JenisKelamin.LAKI_LAKI },
                totalPerempuan = residents.count { it.jenisKelaminEnum() == JenisKelamin.PEREMPUAN },
                totalPendatangKontrak = pendatangCount,
                wargaTetap = residents.count { it.statusTinggalEnum() == StatusTinggal.TETAP },
                wargaSementara = residents.count { it.statusTinggalEnum() == StatusTinggal.SEMENTARA },
                wargaPindah = residents.count { it.statusTinggalEnum() == StatusTinggal.PINDAH },
                kkMilikSendiri = households.count { it.statusRumahEnum() == StatusRumah.MILIK_SENDIRI },
                kkKontrak = households.count { it.statusRumahEnum() == StatusRumah.KONTRAK },
                kkKost = households.count { it.statusRumahEnum() == StatusRumah.KOST },
                totalLansia = residents.count { it.lansia },
                totalBalitaPosyandu = residents.count { it.balitaPosyandu },
                totalDisabilitas = residents.count { it.disabilitas },
                totalPenerimaBansos = residents.count { it.penerimaBansos },
                totalWargaPrioritas = residents.count { it.hasSpecialClassification() },
                totalPengumuman = announcements.size,
                totalDarurat = announcements.count { it.kategoriEnum() == AnnouncementCategory.DARURAT },
                latestAnnouncements = announcements.take(2),
                totalSurat = letters.size,
                totalSuratDisahkan = letters.count {
                    it.signedDigital && it.approvalStatusEnum() == LetterApprovalStatus.DISETUJUI
                },
                totalSuratMenungguAcc = letters.count {
                    it.approvalStatusEnum() == LetterApprovalStatus.MENUNGGU
                },
                latestLetters = letters.take(2),
                saldoKasRt = allIncome - allApprovedExpense,
                pemasukanBulanIni = monthIncome,
                pengeluaranBulanIni = monthApprovedExpense,
                pendingExpenseApprovalCount = pendingExpenseApprovalCount,
                iuranLunasCount = iuranLunasCount,
                iuranTotalCount = currentMonthDues.size,
                totalTunggakanIuran = totalTunggakanIuran,
                pendingDuesVerifyCount = pendingDuesVerifyCount,
                latestCashTransactions = cashTransactions.take(2),
                ageDistribution = ageBuckets,
                unknownAgeCount = unknownAgeCount,
                sampleRecordCount = households.count { it.sampleData } +
                    residents.count { it.sampleData } +
                    announcements.count { it.sampleData } +
                    letters.count { it.sampleData } +
                    dues.count { it.sampleData } +
                    cashTransactions.count { it.sampleData },
                lastUpdatedMillis = System.currentTimeMillis()
            )
        }
    }

    fun observeHouseholds(userId: String): Flow<List<Household>> {
        val path = "users/$userId/households"
        return db.collection("users").document(userId).collection("households")
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    Household::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ).sortedBy { it.nomorRumah.lowercase() }
            }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val toLog = firestoreError ?: (error as? Exception)
                if (toLog != null && auth.currentUser?.uid == userId) {
                    handleFirestoreError(toLog, OperationType.LIST, path)
                }
                throw error
            }
    }

    fun observeResidents(userId: String): Flow<List<Resident>> {
        val path = "users/$userId/residents"
        return db.collection("users").document(userId).collection("residents")
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    Resident::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ).sortedBy { it.namaLengkap.lowercase() }
            }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val toLog = firestoreError ?: (error as? Exception)
                if (toLog != null && auth.currentUser?.uid == userId) {
                    handleFirestoreError(toLog, OperationType.LIST, path)
                }
                throw error
            }
    }

    fun observeAnnouncements(userId: String): Flow<List<Announcement>> {
        val path = "users/$userId/announcements"
        return db.collection("users").document(userId).collection("announcements")
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    Announcement::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ).sortedWith(
                    compareByDescending<Announcement> { it.pinned }
                        .thenByDescending { it.kategoriEnum() == AnnouncementCategory.DARURAT }
                        .thenByDescending { it.updatedAt?.toDate()?.time ?: it.createdAt?.toDate()?.time ?: 0L }
                )
            }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val toLog = firestoreError ?: (error as? Exception)
                if (toLog != null && auth.currentUser?.uid == userId) {
                    handleFirestoreError(toLog, OperationType.LIST, path)
                }
                throw error
            }
    }

    fun observeLetters(userId: String): Flow<List<CoverLetter>> {
        val path = "users/$userId/letters"
        return db.collection("users").document(userId).collection("letters")
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    CoverLetter::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ).sortedByDescending {
                    it.updatedAt?.toDate()?.time ?: it.createdAt?.toDate()?.time ?: it.signedAtMillis
                }
            }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val toLog = firestoreError ?: (error as? Exception)
                if (toLog != null && auth.currentUser?.uid == userId) {
                    handleFirestoreError(toLog, OperationType.LIST, path)
                }
                throw error
            }
    }

    fun observeDues(userId: String): Flow<List<DuesRecord>> {
        val path = "users/$userId/dues"
        return db.collection("users").document(userId).collection("dues")
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    DuesRecord::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ).sortedWith(
                    compareByDescending<DuesRecord> { it.bulanTahun }
                        .thenBy { it.nomorRumah.lowercase() }
                        .thenBy { it.kepalaKeluarga.lowercase() }
                )
            }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val toLog = firestoreError ?: (error as? Exception)
                if (toLog != null && auth.currentUser?.uid == userId) {
                    handleFirestoreError(toLog, OperationType.LIST, path)
                }
                throw error
            }
    }

    fun observeCashTransactions(userId: String): Flow<List<CashTransaction>> {
        val path = "users/$userId/cashTransactions"
        return db.collection("users").document(userId).collection("cashTransactions")
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    CashTransaction::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ).sortedByDescending {
                    it.updatedAt?.toDate()?.time ?: it.createdAt?.toDate()?.time ?: 0L
                }
            }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val toLog = firestoreError ?: (error as? Exception)
                if (toLog != null && auth.currentUser?.uid == userId) {
                    handleFirestoreError(toLog, OperationType.LIST, path)
                }
                throw error
            }
    }

    fun observeDuesConfig(userId: String): Flow<DuesConfig> {
        val path = "users/$userId/duesSettings/config"
        return db.collection("users").document(userId).collection("duesSettings").document("config")
            .snapshots()
            .map { snapshot ->
                snapshot.toObject(DuesConfig::class.java) ?: SampleRtData.defaultDuesConfig
            }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val toLog = firestoreError ?: (error as? Exception)
                if (toLog != null && auth.currentUser?.uid == userId) {
                    handleFirestoreError(toLog, OperationType.GET, path)
                }
                throw error
            }
    }

    fun observeLetterConfig(userId: String): Flow<LetterTemplateConfig> {
        val path = "users/$userId/letterSettings/config"
        return db.collection("users").document(userId).collection("letterSettings").document("config")
            .snapshots()
            .map { snapshot ->
                snapshot.toObject(LetterTemplateConfig::class.java) ?: SampleRtData.defaultLetterConfig
            }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val toLog = firestoreError ?: (error as? Exception)
                if (toLog != null && auth.currentUser?.uid == userId) {
                    handleFirestoreError(toLog, OperationType.GET, path)
                }
                throw error
            }
    }

    suspend fun ensureInitialSampleSeeded(userId: String): Result<Boolean> {
        val metaPath = "users/$userId/meta/app"
        return try {
            val uid = requireUserId(userId)
            val metaRef = db.collection("users").document(uid).collection("meta").document("app")
            val metaSnap = metaRef.get().await()
            val alreadySeeded = metaSnap.exists() && (metaSnap.getBoolean("seededInitialSample") == true)
            if (alreadySeeded) {
                return Result.success(false)
            }

            // Check if user already has data
            val existingKk = db.collection("users").document(uid).collection("households").limit(1).get().await()
            val existingWarga = db.collection("users").document(uid).collection("residents").limit(1).get().await()
            if (existingKk.isEmpty && existingWarga.isEmpty) {
                seedSampleDataInternal(uid)
            }

            metaRef.set(
                mapOf(
                    "userId" to uid,
                    "seededInitialSample" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(true)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, metaPath)
            Result.failure(e)
        }
    }

    suspend fun seedSampleData(userId: String): Result<Int> {
        val path = "users/$userId/households"
        return try {
            val uid = requireUserId(userId)
            val count = seedSampleDataInternal(uid)
            Result.success(count)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    private suspend fun seedSampleDataInternal(uid: String): Int {
        val batch = db.batch()
        val userDoc = db.collection("users").document(uid)
        SampleRtData.sampleHouseholds.forEach { (docId, kk) ->
            batch.set(userDoc.collection("households").document(docId), kk.toCreateMap(uid))
        }
        SampleRtData.sampleResidents.forEach { (docId, resident) ->
            batch.set(userDoc.collection("residents").document(docId), resident.toCreateMap(uid))
        }
        SampleRtData.sampleAnnouncements.forEach { (docId, announcement) ->
            batch.set(userDoc.collection("announcements").document(docId), announcement.toCreateMap(uid))
        }
        SampleRtData.sampleLetters.forEach { (docId, letter) ->
            batch.set(userDoc.collection("letters").document(docId), letter.toCreateMap(uid))
        }
        SampleRtData.sampleDues.forEach { (docId, dues) ->
            batch.set(userDoc.collection("dues").document(docId), dues.toCreateMap(uid))
        }
        SampleRtData.sampleCashTransactions.forEach { (docId, tx) ->
            batch.set(userDoc.collection("cashTransactions").document(docId), tx.toCreateMap(uid))
        }
        batch.set(
            userDoc.collection("duesSettings").document("config"),
            SampleRtData.defaultDuesConfig.toCreateMap(uid)
        )
        batch.set(
            userDoc.collection("letterSettings").document("config"),
            SampleRtData.defaultLetterConfig.toCreateMap(uid)
        )
        batch.commit().await()
        return SampleRtData.sampleHouseholds.size +
            SampleRtData.sampleResidents.size +
            SampleRtData.sampleAnnouncements.size +
            SampleRtData.sampleLetters.size +
            SampleRtData.sampleDues.size +
            SampleRtData.sampleCashTransactions.size
    }

    suspend fun seedSampleAnnouncements(userId: String): Result<Int> {
        val path = "users/$userId/announcements"
        return try {
            val uid = requireUserId(userId)
            val userDoc = db.collection("users").document(uid)
            val batch = db.batch()
            SampleRtData.sampleAnnouncements.forEach { (docId, announcement) ->
                batch.set(userDoc.collection("announcements").document(docId), announcement.toCreateMap(uid))
            }
            batch.commit().await()
            Result.success(SampleRtData.sampleAnnouncements.size)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun seedSampleLetters(userId: String): Result<Int> {
        val path = "users/$userId/letters"
        return try {
            val uid = requireUserId(userId)
            val userDoc = db.collection("users").document(uid)
            val configSnap = userDoc.collection("letterSettings").document("config").get().await()
            val batch = db.batch()
            SampleRtData.sampleLetters.forEach { (docId, letter) ->
                batch.set(userDoc.collection("letters").document(docId), letter.toCreateMap(uid))
            }
            if (!configSnap.exists()) {
                batch.set(
                    userDoc.collection("letterSettings").document("config"),
                    SampleRtData.defaultLetterConfig.toCreateMap(uid)
                )
            }
            batch.commit().await()
            Result.success(SampleRtData.sampleLetters.size)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun seedSampleFinanceData(userId: String): Result<Int> {
        val path = "users/$userId/dues"
        return try {
            val uid = requireUserId(userId)
            val userDoc = db.collection("users").document(uid)
            val configSnap = userDoc.collection("duesSettings").document("config").get().await()
            val batch = db.batch()
            SampleRtData.sampleDues.forEach { (docId, dues) ->
                batch.set(userDoc.collection("dues").document(docId), dues.toCreateMap(uid))
            }
            SampleRtData.sampleCashTransactions.forEach { (docId, tx) ->
                batch.set(userDoc.collection("cashTransactions").document(docId), tx.toCreateMap(uid))
            }
            if (!configSnap.exists()) {
                batch.set(
                    userDoc.collection("duesSettings").document("config"),
                    SampleRtData.defaultDuesConfig.toCreateMap(uid)
                )
            }
            batch.commit().await()
            Result.success(SampleRtData.sampleDues.size + SampleRtData.sampleCashTransactions.size)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteAllSampleData(userId: String): Result<Int> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId(userId)
            val userDoc = db.collection("users").document(uid)
            val sampleKk = userDoc.collection("households").whereEqualTo("sampleData", true).get().await()
            val sampleResidents = userDoc.collection("residents").whereEqualTo("sampleData", true).get().await()
            val sampleAnnouncements = userDoc.collection("announcements").whereEqualTo("sampleData", true).get().await()
            val sampleLetters = userDoc.collection("letters").whereEqualTo("sampleData", true).get().await()
            val sampleDues = userDoc.collection("dues").whereEqualTo("sampleData", true).get().await()
            val sampleCash = userDoc.collection("cashTransactions").whereEqualTo("sampleData", true).get().await()

            val refs = sampleKk.documents.map { it.reference } +
                sampleResidents.documents.map { it.reference } +
                sampleAnnouncements.documents.map { it.reference } +
                sampleLetters.documents.map { it.reference } +
                sampleDues.documents.map { it.reference } +
                sampleCash.documents.map { it.reference }
            refs.chunked(400).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { ref -> batch.delete(ref) }
                batch.commit().await()
            }
            Result.success(refs.size)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun addHousehold(userId: String, household: Household): Result<String> {
        var docPath = "users/$userId/households"
        return try {
            val uid = requireUserId(userId)
            val kkCheck = IdentityValidator.validateNomorKk(household.nomorKk)
            require(kkCheck.isValid) { kkCheck.errorMessage ?: "Nomor KK tidak valid." }
            require(household.kepalaKeluarga.trim().length in 1..120) { "Nama Kepala Keluarga wajib diisi." }
            require(household.nomorRumah.trim().length in 1..40) { "Nomor Rumah wajib diisi." }
            val docRef = db.collection("users").document(uid).collection("households").document()
            docPath = docRef.path
            docRef.set(household.toCreateMap(uid)).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateHousehold(userId: String, household: Household): Result<Unit> {
        var docPath = "users/$userId/households/${household.id}"
        return try {
            val uid = requireUserId(userId)
            require(household.id.isNotBlank()) { "ID KK tidak valid." }
            val kkCheck = IdentityValidator.validateNomorKk(household.nomorKk)
            require(kkCheck.isValid) { kkCheck.errorMessage ?: "Nomor KK tidak valid." }
            require(household.kepalaKeluarga.trim().length in 1..120) { "Nama Kepala Keluarga wajib diisi." }
            require(household.nomorRumah.trim().length in 1..40) { "Nomor Rumah wajib diisi." }
            val docRef = db.collection("users").document(uid).collection("households").document(household.id)
            docPath = docRef.path
            docRef.update(household.toUpdateMap()).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteHousehold(
        userId: String,
        householdId: String,
        deleteLinkedResidents: Boolean
    ): Result<Unit> {
        val docPath = "users/$userId/households/$householdId"
        return try {
            val uid = requireUserId(userId)
            require(householdId.isNotBlank()) { "ID KK tidak valid." }
            val userDoc = db.collection("users").document(uid)
            if (deleteLinkedResidents) {
                val linked = userDoc.collection("residents")
                    .whereEqualTo("kkId", householdId)
                    .get()
                    .await()
                val batch = db.batch()
                linked.documents.forEach { batch.delete(it.reference) }
                batch.delete(userDoc.collection("households").document(householdId))
                batch.commit().await()
            } else {
                userDoc.collection("households").document(householdId).delete().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun addResident(userId: String, resident: Resident): Result<String> {
        var docPath = "users/$userId/residents"
        return try {
            val uid = requireUserId(userId)
            val nikCheck = IdentityValidator.validateNik(resident.nik)
            require(nikCheck.isValid) { nikCheck.errorMessage ?: "NIK tidak valid." }
            val kkCheck = IdentityValidator.validateCitizenNomorKk(resident.nomorKk)
            require(kkCheck.isValid) { kkCheck.errorMessage ?: "Nomor KK tidak valid." }
            require(resident.namaLengkap.trim().length in 1..120) { "Nama lengkap wajib diisi." }
            val docRef = db.collection("users").document(uid).collection("residents").document()
            docPath = docRef.path
            docRef.set(resident.toCreateMap(uid)).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateResident(userId: String, resident: Resident): Result<Unit> {
        var docPath = "users/$userId/residents/${resident.id}"
        return try {
            val uid = requireUserId(userId)
            require(resident.id.isNotBlank()) { "ID warga tidak valid." }
            val nikCheck = IdentityValidator.validateNik(resident.nik)
            require(nikCheck.isValid) { nikCheck.errorMessage ?: "NIK tidak valid." }
            val kkCheck = IdentityValidator.validateCitizenNomorKk(resident.nomorKk)
            require(kkCheck.isValid) { kkCheck.errorMessage ?: "Nomor KK tidak valid." }
            require(resident.namaLengkap.trim().length in 1..120) { "Nama lengkap wajib diisi." }
            val docRef = db.collection("users").document(uid).collection("residents").document(resident.id)
            docPath = docRef.path
            docRef.update(resident.toUpdateMap()).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateResidentSpecialClassification(
        userId: String,
        residentId: String,
        lansia: Boolean,
        balitaPosyandu: Boolean,
        disabilitas: Boolean,
        penerimaBansos: Boolean,
        jenisBansos: String,
        catatanKhusus: String
    ): Result<Unit> {
        var docPath = "users/$userId/residents/$residentId"
        return try {
            val uid = requireUserId(userId)
            require(residentId.isNotBlank()) { "ID warga tidak valid." }
            val docRef = db.collection("users").document(uid).collection("residents").document(residentId)
            docPath = docRef.path
            val payload = mapOf<String, Any>(
                "lansia" to lansia,
                "balitaPosyandu" to balitaPosyandu,
                "disabilitas" to disabilitas,
                "penerimaBansos" to penerimaBansos,
                "jenisBansos" to if (penerimaBansos) jenisBansos.trim().take(60) else "",
                "catatanKhusus" to catatanKhusus.trim().take(200),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.update(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteResident(userId: String, residentId: String): Result<Unit> {
        val docPath = "users/$userId/residents/$residentId"
        return try {
            val uid = requireUserId(userId)
            require(residentId.isNotBlank()) { "ID warga tidak valid." }
            db.collection("users").document(uid).collection("residents").document(residentId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun addAnnouncement(userId: String, announcement: Announcement): Result<String> {
        var docPath = "users/$userId/announcements"
        return try {
            val uid = requireUserId(userId)
            require(announcement.judul.trim().length in 1..120) { "Judul pengumuman wajib diisi (maks. 120 karakter)." }
            require(announcement.isi.trim().length in 1..600) { "Isi pengumuman wajib diisi (maks. 600 karakter)." }
            val docRef = db.collection("users").document(uid).collection("announcements").document()
            docPath = docRef.path
            docRef.set(announcement.toCreateMap(uid)).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateAnnouncement(userId: String, announcement: Announcement): Result<Unit> {
        var docPath = "users/$userId/announcements/${announcement.id}"
        return try {
            val uid = requireUserId(userId)
            require(announcement.id.isNotBlank()) { "ID pengumuman tidak valid." }
            require(announcement.judul.trim().length in 1..120) { "Judul pengumuman wajib diisi (maks. 120 karakter)." }
            require(announcement.isi.trim().length in 1..600) { "Isi pengumuman wajib diisi (maks. 600 karakter)." }
            val docRef = db.collection("users").document(uid).collection("announcements").document(announcement.id)
            docPath = docRef.path
            docRef.update(announcement.toUpdateMap()).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun toggleAnnouncementPinned(
        userId: String,
        announcementId: String,
        pinned: Boolean
    ): Result<Unit> {
        var docPath = "users/$userId/announcements/$announcementId"
        return try {
            val uid = requireUserId(userId)
            require(announcementId.isNotBlank()) { "ID pengumuman tidak valid." }
            val docRef = db.collection("users").document(uid).collection("announcements").document(announcementId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "pinned" to pinned,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteAnnouncement(userId: String, announcementId: String): Result<Unit> {
        val docPath = "users/$userId/announcements/$announcementId"
        return try {
            val uid = requireUserId(userId)
            require(announcementId.isNotBlank()) { "ID pengumuman tidak valid." }
            db.collection("users").document(uid).collection("announcements").document(announcementId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun saveLetterConfig(userId: String, config: LetterTemplateConfig): Result<Unit> {
        val docPath = "users/$userId/letterSettings/config"
        return try {
            val uid = requireUserId(userId)
            require(config.rtLabel.trim().isNotBlank()) { "Label RT wajib diisi." }
            require(config.kelurahan.trim().isNotBlank()) { "Nama Kelurahan wajib diisi." }
            require(config.namaKetuaRt.trim().isNotBlank()) { "Nama Ketua RT wajib diisi." }
            val ref = db.collection("users").document(uid).collection("letterSettings").document("config")
            val snap = ref.get().await()
            if (snap.exists()) {
                ref.update(config.toUpdateMap()).await()
            } else {
                ref.set(config.toCreateMap(uid)).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    private fun normalizeLetterForPersistence(letter: CoverLetter): CoverLetter {
        val status = letter.approvalStatusEnum()
        return when {
            status != LetterApprovalStatus.DISETUJUI -> letter.copy(
                signedDigital = false,
                signatureCode = "",
                qrPayload = "",
                signedAtMillis = 0L
            )
            letter.signedDigital && letter.signatureCode.isBlank() ->
                LetterSignatureHelper.createSignedSnapshot(letter)
            !letter.signedDigital -> letter.copy(
                signatureCode = "",
                qrPayload = "",
                signedAtMillis = 0L
            )
            else -> letter
        }
    }

    suspend fun addLetter(userId: String, letter: CoverLetter): Result<String> {
        var docPath = "users/$userId/letters"
        return try {
            val uid = requireUserId(userId)
            require(letter.nomorSurat.trim().length in 1..60) { "Nomor surat wajib diisi." }
            require(letter.namaWarga.trim().length in 1..120) { "Nama warga pemohon wajib diisi." }
            require(letter.nik.trim().length in 1..20) { "NIK warga wajib diisi." }
            require(letter.alamat.trim().length in 1..240) { "Alamat warga wajib diisi." }
            require(letter.keperluan.trim().length in 1..400) { "Keperluan surat wajib diisi." }
            require(letter.penandatanganNama.trim().length in 1..80) { "Nama penandatangan wajib diisi." }
            val prepared = normalizeLetterForPersistence(letter)
            val docRef = db.collection("users").document(uid).collection("letters").document()
            docPath = docRef.path
            docRef.set(prepared.toCreateMap(uid)).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateLetter(userId: String, letter: CoverLetter): Result<Unit> {
        var docPath = "users/$userId/letters/${letter.id}"
        return try {
            val uid = requireUserId(userId)
            require(letter.id.isNotBlank()) { "ID surat tidak valid." }
            require(letter.nomorSurat.trim().length in 1..60) { "Nomor surat wajib diisi." }
            require(letter.namaWarga.trim().length in 1..120) { "Nama warga pemohon wajib diisi." }
            require(letter.keperluan.trim().length in 1..400) { "Keperluan surat wajib diisi." }
            val prepared = normalizeLetterForPersistence(letter)
            val docRef = db.collection("users").document(uid).collection("letters").document(letter.id)
            docPath = docRef.path
            docRef.update(prepared.toUpdateMap()).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun approveLetter(
        userId: String,
        letter: CoverLetter,
        approve: Boolean,
        ketuaRtName: String,
        catatan: String,
        autoSignQr: Boolean
    ): Result<Unit> {
        var docPath = "users/$userId/letters/${letter.id}"
        return try {
            val uid = requireUserId(userId)
            require(letter.id.isNotBlank()) { "ID surat tidak valid." }
            val approver = ketuaRtName.trim().ifBlank { "Ketua RT" }.take(80)
            val next = if (approve) {
                val baseApproved = letter.copy(
                    statusPersetujuan = LetterApprovalStatus.DISETUJUI.label,
                    disetujuiOleh = approver,
                    catatanKetuaRt = catatan.trim().take(300)
                )
                if (autoSignQr) {
                    LetterSignatureHelper.createSignedSnapshot(baseApproved)
                } else {
                    baseApproved
                }
            } else {
                letter.copy(
                    statusPersetujuan = LetterApprovalStatus.DITOLAK.label,
                    disetujuiOleh = approver,
                    catatanKetuaRt = catatan.trim().take(300),
                    signedDigital = false,
                    signatureCode = "",
                    qrPayload = "",
                    signedAtMillis = 0L
                )
            }
            val docRef = db.collection("users").document(uid).collection("letters").document(letter.id)
            docPath = docRef.path
            docRef.update(
                mapOf<String, Any>(
                    "statusPersetujuan" to next.statusPersetujuan,
                    "disetujuiOleh" to next.disetujuiOleh,
                    "catatanKetuaRt" to next.catatanKetuaRt,
                    "signedDigital" to next.signedDigital,
                    "signatureCode" to next.signatureCode,
                    "qrPayload" to next.qrPayload,
                    "signedAtMillis" to next.signedAtMillis,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun setLetterDigitalSignature(
        userId: String,
        letter: CoverLetter,
        signed: Boolean
    ): Result<Unit> {
        var docPath = "users/$userId/letters/${letter.id}"
        return try {
            val uid = requireUserId(userId)
            require(letter.id.isNotBlank()) { "ID surat tidak valid." }
            val updated = if (signed) {
                LetterSignatureHelper.createSignedSnapshot(letter)
            } else {
                letter.copy(signedDigital = false, signatureCode = "", qrPayload = "", signedAtMillis = 0L)
            }
            val docRef = db.collection("users").document(uid).collection("letters").document(letter.id)
            docPath = docRef.path
            docRef.update(
                mapOf<String, Any>(
                    "statusPersetujuan" to updated.statusPersetujuan,
                    "disetujuiOleh" to updated.disetujuiOleh,
                    "signedDigital" to updated.signedDigital,
                    "signatureCode" to updated.signatureCode,
                    "qrPayload" to updated.qrPayload,
                    "signedAtMillis" to updated.signedAtMillis,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteLetter(userId: String, letterId: String): Result<Unit> {
        val docPath = "users/$userId/letters/$letterId"
        return try {
            val uid = requireUserId(userId)
            require(letterId.isNotBlank()) { "ID surat tidak valid." }
            db.collection("users").document(uid).collection("letters").document(letterId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun importCsvRows(
        userId: String,
        rows: List<CsvResidentRow>,
        existingHouseholds: List<Household>
    ): Result<CsvImportSummary> {
        val path = "users/$userId/residents"
        return try {
            val uid = requireUserId(userId)
            val userDoc = db.collection("users").document(uid)
            val kkMap = existingHouseholds.associateBy { it.nomorKk.trim() }.toMutableMap()
            var createdHouseholds = 0
            var importedResidents = 0
            var skippedRows = 0

            val writes = mutableListOf<Pair<com.google.firebase.firestore.DocumentReference, Map<String, Any>>>()

            // Group rows by nomorKk so we auto-create missing KK cleanly
            val rowsByKk = rows.groupBy { it.nomorKk.trim() }
            for ((nomorKk, groupRows) in rowsByKk) {
                if (nomorKk.isBlank()) {
                    skippedRows += groupRows.size
                    continue
                }
                var kk = kkMap[nomorKk]
                if (kk == null) {
                    val headRow = groupRows.firstOrNull {
                        it.statusDalamKeluarga.equals("Kepala Keluarga", ignoreCase = true)
                    } ?: groupRows.first()
                    val kkRef = userDoc.collection("households").document()
                    val newKk = Household(
                        id = kkRef.id,
                        userId = uid,
                        nomorKk = nomorKk,
                        kepalaKeluarga = headRow.namaLengkap,
                        alamat = headRow.alamat.ifBlank { "Kel. Pasir Kuda RT 02 RW 08" },
                        nomorRumah = headRow.nomorRumah.ifBlank { "-" },
                        statusRumah = headRow.statusRumah,
                        sampleData = false
                    )
                    writes.add(kkRef to newKk.toCreateMap(uid))
                    kkMap[nomorKk] = newKk
                    kk = newKk
                    createdHouseholds++
                }

                for (r in groupRows) {
                    if (r.nik.isBlank() || r.namaLengkap.isBlank()) {
                        skippedRows++
                        continue
                    }
                    val resRef = userDoc.collection("residents").document()
                    val resident = Resident(
                        userId = uid,
                        kkId = kk.id,
                        nomorKk = nomorKk,
                        nomorRumah = r.nomorRumah.ifBlank { kk.nomorRumah },
                        nik = r.nik,
                        namaLengkap = r.namaLengkap,
                        tempatLahir = r.tempatLahir,
                        tanggalLahir = r.tanggalLahir,
                        jenisKelamin = r.jenisKelamin,
                        agama = r.agama,
                        statusPerkawinan = r.statusPerkawinan,
                        pekerjaan = r.pekerjaan,
                        statusDalamKeluarga = r.statusDalamKeluarga,
                        statusTinggal = r.statusTinggal,
                        lansia = r.lansia,
                        balitaPosyandu = r.balitaPosyandu,
                        disabilitas = r.disabilitas,
                        penerimaBansos = r.penerimaBansos,
                        jenisBansos = r.jenisBansos,
                        catatanKhusus = r.catatanKhusus,
                        sampleData = false
                    )
                    writes.add(resRef to resident.toCreateMap(uid))
                    importedResidents++
                }
            }

            writes.chunked(400).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { (ref, payload) -> batch.set(ref, payload) }
                batch.commit().await()
            }

            Result.success(
                CsvImportSummary(
                    importedResidents = importedResidents,
                    createdHouseholds = createdHouseholds,
                    skippedRows = skippedRows
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun saveDuesConfig(userId: String, config: DuesConfig): Result<Unit> {
        val docPath = "users/$userId/duesSettings/config"
        return try {
            val uid = requireUserId(userId)
            val ref = db.collection("users").document(uid).collection("duesSettings").document("config")
            val snap = ref.get().await()
            if (snap.exists()) {
                ref.update(config.toUpdateMap()).await()
            } else {
                ref.set(config.toCreateMap(uid)).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun generateMonthlyDues(
        userId: String,
        households: List<Household>,
        existingDues: List<DuesRecord>,
        bulanTahun: String,
        jenisIuran: DuesType,
        nominal: Long
    ): Result<Int> {
        val path = "users/$userId/dues"
        return try {
            val uid = requireUserId(userId)
            require(households.isNotEmpty()) { "Belum ada data Kartu Keluarga untuk diterbitkan tagihan." }
            require(nominal > 0L) { "Nominal iuran harus lebih besar dari Rp 0." }
            val userDoc = db.collection("users").document(uid)
            val existingIds = existingDues.map { it.id }.toSet()
            val existingPairs = existingDues
                .filter { it.bulanTahun == bulanTahun && it.jenisIuranEnum() == jenisIuran }
                .map { it.householdId.ifBlank { it.nomorKk } }
                .toSet()

            val toCreate = mutableListOf<Pair<String, DuesRecord>>()
            households.forEach { kk ->
                val kkKey = kk.id.ifBlank { kk.nomorKk }
                val deterministicId = FinanceReportHelper.generateDeterministicDuesId(bulanTahun, jenisIuran, kkKey)
                if (deterministicId !in existingIds && kkKey !in existingPairs && kk.nomorKk !in existingPairs) {
                    toCreate.add(
                        deterministicId to DuesRecord(
                            userId = uid,
                            householdId = kk.id,
                            nomorKk = kk.nomorKk,
                            kepalaKeluarga = kk.kepalaKeluarga,
                            nomorRumah = kk.nomorRumah,
                            bulanTahun = bulanTahun,
                            jenisIuran = jenisIuran.label,
                            nominal = nominal,
                            nominalDibayar = 0L,
                            statusBayar = DuesPaymentStatus.BELUM_LUNAS.label,
                            verifikasiBendahara = TreasurerVerifyStatus.BELUM.label,
                            catatan = "Tagihan otomatis ${FinanceReportHelper.formatBulanLabel(bulanTahun)}",
                            sampleData = false
                        )
                    )
                }
            }

            toCreate.chunked(400).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { (docId, record) ->
                    batch.set(userDoc.collection("dues").document(docId), record.toCreateMap(uid))
                }
                batch.commit().await()
            }
            Result.success(toCreate.size)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun saveDuesRecord(userId: String, dues: DuesRecord): Result<String> {
        var docPath = "users/$userId/dues"
        return try {
            val uid = requireUserId(userId)
            require(dues.kepalaKeluarga.trim().isNotBlank()) { "Nama Kepala Keluarga wajib diisi." }
            require(dues.nominal >= 0L) { "Nominal iuran tidak valid." }
            val coll = db.collection("users").document(uid).collection("dues")
            val docId = if (dues.id.isNotBlank()) {
                dues.id
            } else {
                FinanceReportHelper.generateDeterministicDuesId(
                    bulanTahun = dues.bulanTahun,
                    jenisIuran = dues.jenisIuranEnum(),
                    kkKey = dues.householdId.ifBlank { dues.nomorKk.ifBlank { dues.kepalaKeluarga } }
                )
            }
            val ref = coll.document(docId)
            docPath = ref.path
            val snap = ref.get().await()
            if (snap.exists()) {
                ref.update(dues.toUpdateMap()).await()
            } else {
                ref.set(dues.toCreateMap(uid)).await()
            }
            Result.success(docId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun recordDuesPayment(
        userId: String,
        dues: DuesRecord,
        paymentDeltaNominal: Long,
        metodeBayar: String,
        tanggalBayar: String,
        buktiNama: String,
        buktiBase64: String,
        verifiedImmediately: Boolean,
        treasurerName: String,
        catatKeBukuKas: Boolean
    ): Result<Unit> {
        val docPath = "users/$userId/dues/${dues.id}"
        return try {
            val uid = requireUserId(userId)
            require(dues.id.isNotBlank()) { "ID tagihan iuran tidak valid." }
            require(paymentDeltaNominal > 0L) { "Nominal pembayaran harus lebih dari Rp 0." }
            val newPaid = (dues.nominalDibayar + paymentDeltaNominal).coerceAtMost(dues.nominal.coerceAtLeast(paymentDeltaNominal))
            val newStatus = DuesRecord.resolveStatus(dues.nominal, newPaid, DuesPaymentStatus.LUNAS)
            val newVerify = if (verifiedImmediately) {
                TreasurerVerifyStatus.TERVERIFIKASI
            } else {
                TreasurerVerifyStatus.MENUNGGU
            }
            val updated = dues.copy(
                nominalDibayar = newPaid,
                statusBayar = newStatus.label,
                tanggalBayar = tanggalBayar.trim().ifBlank { FinanceReportHelper.currentTanggalDdMmYyyy() },
                metodeBayar = metodeBayar.trim(),
                verifikasiBendahara = newVerify.label,
                verifiedBy = if (verifiedImmediately) treasurerName.trim().ifBlank { "Bendahara RT" } else "",
                buktiTransferNama = buktiNama.ifBlank { dues.buktiTransferNama },
                buktiTransferBase64 = buktiBase64.ifBlank { dues.buktiTransferBase64 }
            )
            val userDoc = db.collection("users").document(uid)
            val batch = db.batch()
            batch.update(userDoc.collection("dues").document(dues.id), updated.toUpdateMap())

            if (catatKeBukuKas) {
                val category = when (dues.jenisIuranEnum()) {
                    DuesType.KHUSUS_KEGIATAN -> CashCategory.DANA_KEGIATAN
                    else -> CashCategory.IURAN_BULANAN_WARGA
                }
                val kasTx = CashTransaction(
                    userId = uid,
                    tipe = CashFlowType.PEMASUKAN.label,
                    kategori = category.label,
                    judul = "${dues.jenisIuranEnum().shortLabel} - ${dues.kepalaKeluarga} (Rmh ${dues.nomorRumah})",
                    deskripsi = "Pembayaran ${dues.jenisIuranEnum().label} periode ${FinanceReportHelper.formatBulanLabel(dues.bulanTahun)} via $metodeBayar.",
                    nominal = paymentDeltaNominal,
                    tanggalTransaksi = updated.tanggalBayar,
                    bulanTahun = dues.bulanTahun,
                    picNama = treasurerName.trim().ifBlank { "Bendahara RT" },
                    terkaitKkId = dues.householdId,
                    terkaitDuesId = dues.id,
                    statusPersetujuan = ExpenseApprovalStatus.DISETUJUI.label,
                    disetujuiOleh = treasurerName.trim().ifBlank { "Bendahara RT" },
                    buktiFotoNama = buktiNama,
                    buktiFotoBase64 = buktiBase64,
                    sampleData = false
                )
                val kasRef = userDoc.collection("cashTransactions").document()
                batch.set(kasRef, kasTx.toCreateMap(uid))
            }

            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun verifyDuesPayment(
        userId: String,
        dues: DuesRecord,
        approve: Boolean,
        treasurerName: String,
        catatKeBukuKasIfNeeded: Boolean
    ): Result<Unit> {
        val docPath = "users/$userId/dues/${dues.id}"
        return try {
            val uid = requireUserId(userId)
            require(dues.id.isNotBlank()) { "ID tagihan tidak valid." }
            val userDoc = db.collection("users").document(uid)
            val verifyStatus = if (approve) TreasurerVerifyStatus.TERVERIFIKASI else TreasurerVerifyStatus.DITOLAK
            val batch = db.batch()
            batch.update(
                userDoc.collection("dues").document(dues.id),
                mapOf<String, Any>(
                    "verifikasiBendahara" to verifyStatus.label,
                    "verifiedBy" to if (approve) treasurerName.trim().ifBlank { "Bendahara RT" } else "",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            if (approve && catatKeBukuKasIfNeeded && dues.nominalDibayar > 0L) {
                val existingKas = userDoc.collection("cashTransactions")
                    .whereEqualTo("terkaitDuesId", dues.id)
                    .limit(1)
                    .get()
                    .await()
                if (existingKas.isEmpty) {
                    val kasTx = CashTransaction(
                        userId = uid,
                        tipe = CashFlowType.PEMASUKAN.label,
                        kategori = if (dues.jenisIuranEnum() == DuesType.KHUSUS_KEGIATAN) {
                            CashCategory.DANA_KEGIATAN.label
                        } else {
                            CashCategory.IURAN_BULANAN_WARGA.label
                        },
                        judul = "Verifikasi ${dues.jenisIuranEnum().shortLabel} - ${dues.kepalaKeluarga} (Rmh ${dues.nomorRumah})",
                        deskripsi = "Verifikasi bendahara atas pembayaran periode ${FinanceReportHelper.formatBulanLabel(dues.bulanTahun)}.",
                        nominal = dues.nominalDibayar,
                        tanggalTransaksi = dues.tanggalBayar.ifBlank { FinanceReportHelper.currentTanggalDdMmYyyy() },
                        bulanTahun = dues.bulanTahun,
                        picNama = treasurerName.trim().ifBlank { "Bendahara RT" },
                        terkaitKkId = dues.householdId,
                        terkaitDuesId = dues.id,
                        statusPersetujuan = ExpenseApprovalStatus.DISETUJUI.label,
                        disetujuiOleh = treasurerName.trim().ifBlank { "Bendahara RT" },
                        buktiFotoNama = dues.buktiTransferNama,
                        buktiFotoBase64 = dues.buktiTransferBase64,
                        sampleData = dues.sampleData
                    )
                    batch.set(userDoc.collection("cashTransactions").document(), kasTx.toCreateMap(uid))
                }
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteDuesRecord(userId: String, duesId: String): Result<Unit> {
        val docPath = "users/$userId/dues/$duesId"
        return try {
            val uid = requireUserId(userId)
            require(duesId.isNotBlank()) { "ID tagihan tidak valid." }
            db.collection("users").document(uid).collection("dues").document(duesId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun saveCashTransaction(userId: String, tx: CashTransaction): Result<String> {
        var docPath = "users/$userId/cashTransactions"
        return try {
            val uid = requireUserId(userId)
            require(tx.judul.trim().length in 1..120) { "Judul transaksi wajib diisi (maks. 120 karakter)." }
            require(tx.nominal > 0L) { "Nominal transaksi harus lebih dari Rp 0." }
            val coll = db.collection("users").document(uid).collection("cashTransactions")
            if (tx.id.isBlank()) {
                val ref = coll.document()
                docPath = ref.path
                ref.set(tx.toCreateMap(uid)).await()
                Result.success(ref.id)
            } else {
                val ref = coll.document(tx.id)
                docPath = ref.path
                ref.update(tx.toUpdateMap()).await()
                Result.success(tx.id)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun approveCashTransaction(
        userId: String,
        txId: String,
        approve: Boolean,
        chairmanName: String
    ): Result<Unit> {
        val docPath = "users/$userId/cashTransactions/$txId"
        return try {
            val uid = requireUserId(userId)
            require(txId.isNotBlank()) { "ID transaksi kas tidak valid." }
            val status = if (approve) ExpenseApprovalStatus.DISETUJUI else ExpenseApprovalStatus.DITOLAK
            db.collection("users").document(uid).collection("cashTransactions").document(txId)
                .update(
                    mapOf<String, Any>(
                        "statusPersetujuan" to status.label,
                        "disetujuiOleh" to if (approve) chairmanName.trim().ifBlank { "Ketua RT 02" } else chairmanName.trim(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteCashTransaction(userId: String, txId: String): Result<Unit> {
        val docPath = "users/$userId/cashTransactions/$txId"
        return try {
            val uid = requireUserId(userId)
            require(txId.isNotBlank()) { "ID transaksi kas tidak valid." }
            db.collection("users").document(uid).collection("cashTransactions").document(txId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun exportBackupJson(userId: String): Result<Pair<FirestoreBackupPackage, String>> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId(userId)
            val userDoc = db.collection("users").document(uid)
            val behavior = DocumentSnapshot.ServerTimestampBehavior.ESTIMATE

            val households = userDoc.collection("households").get().await()
                .toObjects(Household::class.java, behavior)
                .sortedBy { it.nomorRumah.lowercase() }
            val residents = userDoc.collection("residents").get().await()
                .toObjects(Resident::class.java, behavior)
                .sortedBy { it.namaLengkap.lowercase() }
            val announcements = userDoc.collection("announcements").get().await()
                .toObjects(Announcement::class.java, behavior)
            val letters = userDoc.collection("letters").get().await()
                .toObjects(CoverLetter::class.java, behavior)
            val dues = userDoc.collection("dues").get().await()
                .toObjects(DuesRecord::class.java, behavior)
            val cashTransactions = userDoc.collection("cashTransactions").get().await()
                .toObjects(CashTransaction::class.java, behavior)

            val duesConfigSnap = userDoc.collection("duesSettings").document("config").get().await()
            val duesConfig = if (duesConfigSnap.exists()) {
                duesConfigSnap.toObject(DuesConfig::class.java)
            } else {
                null
            }
            val letterConfigSnap = userDoc.collection("letterSettings").document("config").get().await()
            val letterConfig = if (letterConfigSnap.exists()) {
                letterConfigSnap.toObject(LetterTemplateConfig::class.java)
            } else {
                null
            }

            val now = System.currentTimeMillis()
            val wilayah = letterConfig?.let {
                "${it.rtLabel} ${it.rwLabel} ${it.kelurahan}".trim()
            }?.ifBlank { null } ?: "RT 02 RW 08 Kel. Pasir Kuda"

            val pkg = FirestoreBackupPackage(
                exportedAtMillis = now,
                exportedAtIso = FirestoreBackupHelper.formatIsoUtc(now),
                wilayahLabel = wilayah,
                households = households,
                residents = residents,
                announcements = announcements,
                letters = letters,
                dues = dues,
                cashTransactions = cashTransactions,
                duesConfig = duesConfig,
                letterConfig = letterConfig
            )
            val jsonText = FirestoreBackupHelper.serializeBackupPackage(pkg)
            Result.success(pkg to jsonText)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, path)
            Result.failure(e)
        }
    }

    private data class RestoreWriteOp(
        val ref: DocumentReference,
        val isUpdate: Boolean,
        val payload: Map<String, Any>
    )

    suspend fun restoreBackupPackage(
        userId: String,
        pkg: FirestoreBackupPackage,
        mode: BackupRestoreMode
    ): Result<RestoreSummary> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId(userId)
            val safePkg = FirestoreBackupHelper.sanitizePackageForRestore(pkg)
            val userDoc = db.collection("users").document(uid)

            val householdsColl = userDoc.collection("households")
            val residentsColl = userDoc.collection("residents")
            val announcementsColl = userDoc.collection("announcements")
            val lettersColl = userDoc.collection("letters")
            val duesColl = userDoc.collection("dues")
            val cashColl = userDoc.collection("cashTransactions")

            val existingHouseholdsSnap = householdsColl.get().await()
            val existingResidentsSnap = residentsColl.get().await()
            val existingAnnouncementsSnap = announcementsColl.get().await()
            val existingLettersSnap = lettersColl.get().await()
            val existingDuesSnap = duesColl.get().await()
            val existingCashSnap = cashColl.get().await()

            var deletedCount = 0
            val existingHouseholdIds: Set<String>
            val existingResidentIds: Set<String>
            val existingAnnouncementIds: Set<String>
            val existingLetterIds: Set<String>
            val existingDuesIds: Set<String>
            val existingCashIds: Set<String>

            if (mode == BackupRestoreMode.REPLACE_ALL) {
                val deleteRefs = existingHouseholdsSnap.documents.map { it.reference } +
                    existingResidentsSnap.documents.map { it.reference } +
                    existingAnnouncementsSnap.documents.map { it.reference } +
                    existingLettersSnap.documents.map { it.reference } +
                    existingDuesSnap.documents.map { it.reference } +
                    existingCashSnap.documents.map { it.reference }

                deleteRefs.chunked(400).forEach { chunk ->
                    val batch = db.batch()
                    chunk.forEach { ref -> batch.delete(ref) }
                    batch.commit().await()
                }
                deletedCount = deleteRefs.size
                existingHouseholdIds = emptySet()
                existingResidentIds = emptySet()
                existingAnnouncementIds = emptySet()
                existingLetterIds = emptySet()
                existingDuesIds = emptySet()
                existingCashIds = emptySet()
            } else {
                existingHouseholdIds = existingHouseholdsSnap.documents.map { it.id }.toSet()
                existingResidentIds = existingResidentsSnap.documents.map { it.id }.toSet()
                existingAnnouncementIds = existingAnnouncementsSnap.documents.map { it.id }.toSet()
                existingLetterIds = existingLettersSnap.documents.map { it.id }.toSet()
                existingDuesIds = existingDuesSnap.documents.map { it.id }.toSet()
                existingCashIds = existingCashSnap.documents.map { it.id }.toSet()
            }

            val writeOps = mutableListOf<RestoreWriteOp>()

            safePkg.households.forEach { item ->
                val ref = householdsColl.document(item.id)
                val isUpdate = item.id in existingHouseholdIds
                writeOps.add(
                    RestoreWriteOp(
                        ref = ref,
                        isUpdate = isUpdate,
                        payload = if (isUpdate) item.toUpdateMap() else item.toCreateMap(uid)
                    )
                )
            }
            safePkg.residents.forEach { item ->
                val ref = residentsColl.document(item.id)
                val isUpdate = item.id in existingResidentIds
                writeOps.add(
                    RestoreWriteOp(
                        ref = ref,
                        isUpdate = isUpdate,
                        payload = if (isUpdate) item.toUpdateMap() else item.toCreateMap(uid)
                    )
                )
            }
            safePkg.announcements.forEach { item ->
                val ref = announcementsColl.document(item.id)
                val isUpdate = item.id in existingAnnouncementIds
                writeOps.add(
                    RestoreWriteOp(
                        ref = ref,
                        isUpdate = isUpdate,
                        payload = if (isUpdate) item.toUpdateMap() else item.toCreateMap(uid)
                    )
                )
            }
            safePkg.letters.forEach { rawLetter ->
                val item = normalizeLetterForPersistence(rawLetter)
                val ref = lettersColl.document(item.id)
                val isUpdate = item.id in existingLetterIds
                writeOps.add(
                    RestoreWriteOp(
                        ref = ref,
                        isUpdate = isUpdate,
                        payload = if (isUpdate) item.toUpdateMap() else item.toCreateMap(uid)
                    )
                )
            }
            safePkg.dues.forEach { item ->
                val ref = duesColl.document(item.id)
                val isUpdate = item.id in existingDuesIds
                writeOps.add(
                    RestoreWriteOp(
                        ref = ref,
                        isUpdate = isUpdate,
                        payload = if (isUpdate) item.toUpdateMap() else item.toCreateMap(uid)
                    )
                )
            }
            safePkg.cashTransactions.forEach { item ->
                val ref = cashColl.document(item.id)
                val isUpdate = item.id in existingCashIds
                writeOps.add(
                    RestoreWriteOp(
                        ref = ref,
                        isUpdate = isUpdate,
                        payload = if (isUpdate) item.toUpdateMap() else item.toCreateMap(uid)
                    )
                )
            }

            var restoredConfigs = 0
            safePkg.duesConfig?.let { cfg ->
                val ref = userDoc.collection("duesSettings").document("config")
                val exists = ref.get().await().exists()
                writeOps.add(
                    RestoreWriteOp(
                        ref = ref,
                        isUpdate = exists,
                        payload = if (exists) cfg.toUpdateMap() else cfg.toCreateMap(uid)
                    )
                )
                restoredConfigs++
            }
            safePkg.letterConfig?.let { cfg ->
                val ref = userDoc.collection("letterSettings").document("config")
                val exists = ref.get().await().exists()
                writeOps.add(
                    RestoreWriteOp(
                        ref = ref,
                        isUpdate = exists,
                        payload = if (exists) cfg.toUpdateMap() else cfg.toCreateMap(uid)
                    )
                )
                restoredConfigs++
            }

            val metaRef = userDoc.collection("meta").document("app")
            val metaSnap = metaRef.get().await()
            if (!metaSnap.exists()) {
                writeOps.add(
                    RestoreWriteOp(
                        ref = metaRef,
                        isUpdate = false,
                        payload = mapOf(
                            "userId" to uid,
                            "seededInitialSample" to true,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                )
            }

            writeOps.chunked(400).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { op ->
                    if (op.isUpdate) {
                        batch.update(op.ref, op.payload)
                    } else {
                        batch.set(op.ref, op.payload)
                    }
                }
                batch.commit().await()
            }

            Result.success(
                RestoreSummary(
                    householdsCount = safePkg.households.size,
                    residentsCount = safePkg.residents.size,
                    announcementsCount = safePkg.announcements.size,
                    lettersCount = safePkg.letters.size,
                    duesCount = safePkg.dues.size,
                    cashTransactionsCount = safePkg.cashTransactions.size,
                    restoredConfigs = restoredConfigs,
                    deletedCount = deletedCount
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // =========================================================================
    // RBAC Users, Security Activity Logs, Citizen Complaints & Agenda RSVPs
    // =========================================================================

    fun observeRbacUsers(userId: String): Flow<List<RbacUserAccount>> {
        val path = "users/$userId/rbacUsers"
        return db.collection("users").document(userId).collection("rbacUsers")
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    RbacUserAccount::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ).sortedWith(
                    compareByDescending<RbacUserAccount> { it.isPrimaryOwner }
                        .thenBy { it.roleEnum().ordinal }
                        .thenBy { it.fullName.lowercase() }
                )
            }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val toLog = firestoreError ?: (error as? Exception)
                if (toLog != null && auth.currentUser?.uid == userId) {
                    handleFirestoreError(toLog, OperationType.LIST, path)
                }
                throw error
            }
    }

    fun observeActivityLogs(userId: String): Flow<List<ActivityLogEntry>> {
        val path = "users/$userId/activityLogs"
        return db.collection("users").document(userId).collection("activityLogs")
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    ActivityLogEntry::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ).sortedByDescending { it.timestampMillis }
                    .take(200)
            }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val toLog = firestoreError ?: (error as? Exception)
                if (toLog != null && auth.currentUser?.uid == userId) {
                    handleFirestoreError(toLog, OperationType.LIST, path)
                }
                throw error
            }
    }

    fun observeComplaints(userId: String): Flow<List<CitizenComplaint>> {
        val path = "users/$userId/complaints"
        return db.collection("users").document(userId).collection("complaints")
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    CitizenComplaint::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ).sortedByDescending {
                    it.updatedAt?.toDate()?.time ?: it.createdAt?.toDate()?.time ?: 0L
                }
            }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val toLog = firestoreError ?: (error as? Exception)
                if (toLog != null && auth.currentUser?.uid == userId) {
                    handleFirestoreError(toLog, OperationType.LIST, path)
                }
                throw error
            }
    }

    fun observeAgendaRsvps(userId: String): Flow<List<AgendaRsvp>> {
        val path = "users/$userId/agendaRsvps"
        return db.collection("users").document(userId).collection("agendaRsvps")
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    AgendaRsvp::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
            }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val toLog = firestoreError ?: (error as? Exception)
                if (toLog != null && auth.currentUser?.uid == userId) {
                    handleFirestoreError(toLog, OperationType.LIST, path)
                }
                throw error
            }
    }

    suspend fun ensureDefaultRbacOwnerAccount(
        userId: String,
        ownerEmail: String,
        ownerName: String
    ): Result<RbacUserAccount> {
        val docPath = "users/$userId/rbacUsers/owner_admin"
        return try {
            val uid = requireUserId(userId)
            val normalizedEmail = ownerEmail.trim().lowercase().ifBlank { "admin@rt02rw08.id" }
            val normalizedName = ownerName.trim().ifBlank { "Ketua / Admin RT 02" }
            val ref = db.collection("users").document(uid).collection("rbacUsers").document("owner_admin")
            val snap = ref.get().await()
            if (snap.exists()) {
                val existing = snap.toObject(RbacUserAccount::class.java)
                if (existing != null) return Result.success(existing)
            }
            val ownerAccount = RbacUserAccount(
                id = "owner_admin",
                userId = uid,
                email = normalizedEmail,
                fullName = normalizedName,
                role = UserRole.ADMIN.label,
                passwordHash = "", // Pemilik Google dapat mengatur password lokal di menu Profil
                isActive = true,
                isPrimaryOwner = true,
                lastLoginAtMillis = System.currentTimeMillis()
            )
            ref.set(ownerAccount.toCreateMap(uid)).await()
            Result.success(ownerAccount)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun upsertRbacUser(
        userId: String,
        account: RbacUserAccount,
        isNew: Boolean
    ): Result<String> {
        var docPath = "users/$userId/rbacUsers"
        return try {
            val uid = requireUserId(userId)
            require(account.email.trim().isNotBlank()) { "Email pengguna wajib diisi." }
            require(account.fullName.trim().isNotBlank()) { "Nama lengkap pengguna wajib diisi." }
            val coll = db.collection("users").document(uid).collection("rbacUsers")
            if (isNew || account.id.isBlank()) {
                val docRef = coll.document()
                docPath = docRef.path
                docRef.set(account.toCreateMap(uid)).await()
                Result.success(docRef.id)
            } else {
                val docRef = coll.document(account.id)
                docPath = docRef.path
                docRef.update(account.toUpdateMap()).await()
                Result.success(account.id)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (isNew) OperationType.CREATE else OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteRbacUser(userId: String, accountId: String): Result<Unit> {
        val docPath = "users/$userId/rbacUsers/$accountId"
        return try {
            val uid = requireUserId(userId)
            require(accountId.isNotBlank()) { "ID akun tidak valid." }
            db.collection("users").document(uid).collection("rbacUsers").document(accountId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun addActivityLog(userId: String, entry: ActivityLogEntry): Result<String> {
        var docPath = "users/$userId/activityLogs"
        return try {
            val uid = requireUserId(userId)
            val docRef = db.collection("users").document(uid).collection("activityLogs").document()
            docPath = docRef.path
            docRef.set(entry.toCreateMap(uid)).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun saveComplaint(userId: String, complaint: CitizenComplaint): Result<String> {
        var docPath = "users/$userId/complaints"
        return try {
            val uid = requireUserId(userId)
            require(complaint.judul.trim().length in 1..120) { "Judul pengaduan wajib diisi (maks. 120 karakter)." }
            require(complaint.deskripsi.trim().length in 1..600) { "Deskripsi pengaduan wajib diisi (maks. 600 karakter)." }
            val coll = db.collection("users").document(uid).collection("complaints")
            if (complaint.id.isBlank()) {
                val docRef = coll.document()
                docPath = docRef.path
                docRef.set(complaint.toCreateMap(uid)).await()
                Result.success(docRef.id)
            } else {
                val docRef = coll.document(complaint.id)
                docPath = docRef.path
                docRef.update(complaint.toUpdateMap()).await()
                Result.success(complaint.id)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (complaint.id.isBlank()) OperationType.CREATE else OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteComplaint(userId: String, complaintId: String): Result<Unit> {
        val docPath = "users/$userId/complaints/$complaintId"
        return try {
            val uid = requireUserId(userId)
            require(complaintId.isNotBlank()) { "ID pengaduan tidak valid." }
            db.collection("users").document(uid).collection("complaints").document(complaintId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun toggleAgendaRsvp(
        userId: String,
        announcementId: String,
        participantEmail: String,
        participantName: String
    ): Result<Boolean> {
        val safeEmail = participantEmail.trim().lowercase().ifBlank { "warga@rt02.id" }
        val safeKey = "${announcementId}_${safeEmail.replace(Regex("[^a-zA-Z0-9_-]"), "_")}".take(120)
        val docPath = "users/$userId/agendaRsvps/$safeKey"
        return try {
            val uid = requireUserId(userId)
            require(announcementId.isNotBlank()) { "ID agenda tidak valid." }
            val ref = db.collection("users").document(uid).collection("agendaRsvps").document(safeKey)
            val snap = ref.get().await()
            if (snap.exists()) {
                ref.delete().await()
                Result.success(false)
            } else {
                val rsvp = AgendaRsvp(
                    id = safeKey,
                    userId = uid,
                    announcementId = announcementId,
                    participantEmail = safeEmail,
                    participantName = participantName.ifBlank { "Warga RT 02" },
                    status = "Hadir"
                )
                ref.set(rsvp.toCreateMap(uid)).await()
                Result.success(true)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }
}
