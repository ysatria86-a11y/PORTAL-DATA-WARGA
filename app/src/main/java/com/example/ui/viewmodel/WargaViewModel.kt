package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.backup.BackupRestoreMode
import com.example.data.backup.FirestoreBackupHelper
import com.example.data.backup.FirestoreBackupPackage
import com.example.data.csv.CsvHelper
import com.example.data.model.ActivityLogEntry
import com.example.data.model.ActiveRbacSession
import com.example.data.model.AgendaRsvp
import com.example.data.model.AgeGroup
import com.example.data.model.Announcement
import com.example.data.model.AnnouncementCategory
import com.example.data.model.CashFlowType
import com.example.data.model.CashTransaction
import com.example.data.model.CitizenComplaint
import com.example.data.model.ComplaintStatus
import com.example.data.model.CoverLetter
import com.example.data.model.DashboardSummary
import com.example.data.model.DuesConfig
import com.example.data.model.DuesRecord
import com.example.data.model.DuesType
import com.example.data.model.Household
import com.example.data.model.JenisKelamin
import com.example.data.model.KlasifikasiKategori
import com.example.data.model.LetterApprovalStatus
import com.example.data.model.LetterSubmissionMode
import com.example.data.model.LetterTemplateConfig
import com.example.data.model.LetterType
import com.example.data.model.RbacPermission
import com.example.data.model.RbacPolicy
import com.example.data.model.RbacUserAccount
import com.example.data.model.Resident
import com.example.data.model.StatusRumah
import com.example.data.model.StatusTinggal
import com.example.data.model.UiState
import com.example.data.model.UserRole
import com.example.data.repository.WargaRepository
import com.example.data.sample.SampleRtData
import com.example.data.security.JwtClaims
import com.example.data.security.RbacSecurityManager
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.yield

enum class MainTab {
    DASHBOARD,
    WARGA,
    KLASIFIKASI,
    KOMUNIKASI,
    SURAT,
    KEUANGAN,
    KK,
    TRANSFER,
    RBAC
}

enum class KeuanganSubTab(val label: String) {
    IURAN("Iuran Warga"),
    BUKU_KAS("Buku Kas"),
    LAPORAN("Laporan & Grafik")
}

data class FilterState(
    val searchQuery: String = "",
    val statusTinggal: StatusTinggal? = null,
    val jenisKelamin: JenisKelamin? = null,
    val statusRumah: StatusRumah? = null,
    val klasifikasiKategori: KlasifikasiKategori? = null,
    val announcementCategory: AnnouncementCategory? = null,
    val letterType: LetterType? = null,
    val letterApprovalStatus: LetterApprovalStatus? = null,
    val letterOnlineOnly: Boolean = false,
    val ageGroup: AgeGroup? = null
)

@OptIn(ExperimentalCoroutinesApi::class)
class WargaViewModel(
    private val repository: WargaRepository,
    private val currentUserId: String,
    private val ownerEmail: String = ""
) : ViewModel() {

    private val dashboardRetryTrigger = MutableStateFlow(0)
    private val residentsRetryTrigger = MutableStateFlow(0)
    private val announcementsRetryTrigger = MutableStateFlow(0)
    private val lettersRetryTrigger = MutableStateFlow(0)
    private val duesRetryTrigger = MutableStateFlow(0)
    private val cashRetryTrigger = MutableStateFlow(0)

    val householdsState: StateFlow<UiState<List<Household>>> =
        repository.observeHouseholds(currentUserId)
            .map<List<Household>, UiState<List<Household>>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Gagal memuat data KK", rootError)
                emit(UiState.Error(rootError.localizedMessage ?: "Gagal memuat data Kartu Keluarga"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )

    val residentsState: StateFlow<UiState<List<Resident>>> =
        residentsRetryTrigger
            .flatMapLatest {
                repository.observeResidents(currentUserId)
                    .map<List<Resident>, UiState<List<Resident>>> { UiState.Success(it) }
                    .catch { error ->
                        val firestoreError = generateSequence(error) { it.cause }
                            .filterIsInstance<FirebaseFirestoreException>()
                            .firstOrNull()
                        if (firestoreError == null && error is CancellationException) throw error
                        val rootError = firestoreError ?: error
                        Log.w(TAG, "Gagal memuat data warga", rootError)
                        emit(UiState.Error(rootError.localizedMessage ?: "Gagal memuat data warga"))
                    }
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )

    val dashboardUiState: StateFlow<UiState<DashboardSummary>> =
        dashboardRetryTrigger
            .flatMapLatest {
                repository.observeDashboardSummary(currentUserId)
                    .map<DashboardSummary, UiState<DashboardSummary>> { UiState.Success(it) }
                    .catch { error ->
                        val firestoreError = generateSequence(error) { it.cause }
                            .filterIsInstance<FirebaseFirestoreException>()
                            .firstOrNull()
                        if (firestoreError == null && error is CancellationException) throw error
                        val rootError = firestoreError ?: error
                        Log.w(TAG, "Gagal memuat statistik dashboard Firestore", rootError)
                        emit(
                            UiState.Error(
                                rootError.localizedMessage ?: "Gagal memuat ringkasan data dari Firestore"
                            )
                        )
                    }
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )

    val announcementsState: StateFlow<UiState<List<Announcement>>> =
        announcementsRetryTrigger
            .flatMapLatest {
                repository.observeAnnouncements(currentUserId)
                    .map<List<Announcement>, UiState<List<Announcement>>> { UiState.Success(it) }
                    .catch { error ->
                        val firestoreError = generateSequence(error) { it.cause }
                            .filterIsInstance<FirebaseFirestoreException>()
                            .firstOrNull()
                        if (firestoreError == null && error is CancellationException) throw error
                        val rootError = firestoreError ?: error
                        Log.w(TAG, "Gagal memuat papan pengumuman RT", rootError)
                        emit(UiState.Error(rootError.localizedMessage ?: "Gagal memuat pengumuman & agenda RT"))
                    }
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )

    val lettersState: StateFlow<UiState<List<CoverLetter>>> =
        lettersRetryTrigger
            .flatMapLatest {
                repository.observeLetters(currentUserId)
                    .map<List<CoverLetter>, UiState<List<CoverLetter>>> { UiState.Success(it) }
                    .catch { error ->
                        val firestoreError = generateSequence(error) { it.cause }
                            .filterIsInstance<FirebaseFirestoreException>()
                            .firstOrNull()
                        if (firestoreError == null && error is CancellationException) throw error
                        val rootError = firestoreError ?: error
                        Log.w(TAG, "Gagal memuat arsip surat pengantar", rootError)
                        emit(UiState.Error(rootError.localizedMessage ?: "Gagal memuat arsip surat pengantar RT"))
                    }
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )

    val duesState: StateFlow<UiState<List<DuesRecord>>> =
        duesRetryTrigger
            .flatMapLatest {
                repository.observeDues(currentUserId)
                    .map<List<DuesRecord>, UiState<List<DuesRecord>>> { UiState.Success(it) }
                    .catch { error ->
                        val firestoreError = generateSequence(error) { it.cause }
                            .filterIsInstance<FirebaseFirestoreException>()
                            .firstOrNull()
                        if (firestoreError == null && error is CancellationException) throw error
                        val rootError = firestoreError ?: error
                        Log.w(TAG, "Gagal memuat data iuran warga", rootError)
                        emit(UiState.Error(rootError.localizedMessage ?: "Gagal memuat tagihan iuran warga"))
                    }
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )

    val cashTransactionsState: StateFlow<UiState<List<CashTransaction>>> =
        cashRetryTrigger
            .flatMapLatest {
                repository.observeCashTransactions(currentUserId)
                    .map<List<CashTransaction>, UiState<List<CashTransaction>>> { UiState.Success(it) }
                    .catch { error ->
                        val firestoreError = generateSequence(error) { it.cause }
                            .filterIsInstance<FirebaseFirestoreException>()
                            .firstOrNull()
                        if (firestoreError == null && error is CancellationException) throw error
                        val rootError = firestoreError ?: error
                        Log.w(TAG, "Gagal memuat transaksi kas RT", rootError)
                        emit(UiState.Error(rootError.localizedMessage ?: "Gagal memuat buku kas RT"))
                    }
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )

    val duesConfigState: StateFlow<DuesConfig> =
        repository.observeDuesConfig(currentUserId)
            .catch { error ->
                if (error is CancellationException) throw error
                Log.w(TAG, "Gagal memuat pengaturan tarif iuran", error)
                emit(SampleRtData.defaultDuesConfig)
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = SampleRtData.defaultDuesConfig
            )

    val letterConfigState: StateFlow<LetterTemplateConfig> =
        repository.observeLetterConfig(currentUserId)
            .catch { error ->
                if (error is CancellationException) throw error
                Log.w(TAG, "Gagal memuat konfigurasi template surat", error)
                emit(SampleRtData.defaultLetterConfig)
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = SampleRtData.defaultLetterConfig
            )

    private val rbacRetryTrigger = MutableStateFlow(0)
    private val complaintsRetryTrigger = MutableStateFlow(0)

    private val jwtSecretBytes: ByteArray = RbacSecurityManager.generateEphemeralJwtSecret()

    val rbacUsersState: StateFlow<UiState<List<RbacUserAccount>>> =
        rbacRetryTrigger
            .flatMapLatest {
                repository.observeRbacUsers(currentUserId)
                    .map<List<RbacUserAccount>, UiState<List<RbacUserAccount>>> { UiState.Success(it) }
                    .catch { error ->
                        val firestoreError = generateSequence(error) { it.cause }
                            .filterIsInstance<FirebaseFirestoreException>()
                            .firstOrNull()
                        if (firestoreError == null && error is CancellationException) throw error
                        val rootError = firestoreError ?: error
                        Log.w(TAG, "Gagal memuat daftar pengguna RBAC", rootError)
                        emit(UiState.Error(rootError.localizedMessage ?: "Gagal memuat akun pengguna"))
                    }
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )

    val activityLogsState: StateFlow<UiState<List<ActivityLogEntry>>> =
        rbacRetryTrigger
            .flatMapLatest {
                repository.observeActivityLogs(currentUserId)
                    .map<List<ActivityLogEntry>, UiState<List<ActivityLogEntry>>> { UiState.Success(it) }
                    .catch { error ->
                        val firestoreError = generateSequence(error) { it.cause }
                            .filterIsInstance<FirebaseFirestoreException>()
                            .firstOrNull()
                        if (firestoreError == null && error is CancellationException) throw error
                        val rootError = firestoreError ?: error
                        Log.w(TAG, "Gagal memuat log aktivitas RBAC", rootError)
                        emit(UiState.Error(rootError.localizedMessage ?: "Gagal memuat log aktivitas"))
                    }
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )

    val complaintsState: StateFlow<UiState<List<CitizenComplaint>>> =
        complaintsRetryTrigger
            .flatMapLatest {
                repository.observeComplaints(currentUserId)
                    .map<List<CitizenComplaint>, UiState<List<CitizenComplaint>>> { UiState.Success(it) }
                    .catch { error ->
                        val firestoreError = generateSequence(error) { it.cause }
                            .filterIsInstance<FirebaseFirestoreException>()
                            .firstOrNull()
                        if (firestoreError == null && error is CancellationException) throw error
                        val rootError = firestoreError ?: error
                        Log.w(TAG, "Gagal memuat pengaduan warga", rootError)
                        emit(UiState.Error(rootError.localizedMessage ?: "Gagal memuat pengaduan warga"))
                    }
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )

    val agendaRsvpsState: StateFlow<List<AgendaRsvp>> =
        repository.observeAgendaRsvps(currentUserId)
            .catch { error ->
                if (error is CancellationException) throw error
                Log.w(TAG, "Gagal memuat partisipasi agenda RT", error)
                emit(emptyList())
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = emptyList()
            )

    private val _activeRbacSession = MutableStateFlow(createInitialGoogleOwnerSession())
    val activeRbacSession: StateFlow<ActiveRbacSession> = _activeRbacSession.asStateFlow()

    private val _isRbacLoginGateOpen = MutableStateFlow(false)
    val isRbacLoginGateOpen: StateFlow<Boolean> = _isRbacLoginGateOpen.asStateFlow()

    private val _activeTab = MutableStateFlow(MainTab.DASHBOARD)
    val activeTab: StateFlow<MainTab> = _activeTab.asStateFlow()

    private val _keuanganSubTab = MutableStateFlow(KeuanganSubTab.IURAN)
    val keuanganSubTab: StateFlow<KeuanganSubTab> = _keuanganSubTab.asStateFlow()

    private val _filterState = MutableStateFlow(FilterState())
    val filterState: StateFlow<FilterState> = _filterState.asStateFlow()

    private val _klasifikasiOnlyPriority = MutableStateFlow(true)
    val klasifikasiOnlyPriority: StateFlow<Boolean> = _klasifikasiOnlyPriority.asStateFlow()

    private val _maskSensitiveDigits = MutableStateFlow(true)
    val maskSensitiveDigits: StateFlow<Boolean> = _maskSensitiveDigits.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _feedbackMessage = MutableStateFlow<String?>(null)
    val feedbackMessage: StateFlow<String?> = _feedbackMessage.asStateFlow()

    init {
        viewModelScope.launch(Dispatchers.IO) {
            yield()
            repository.ensureInitialSampleSeeded(currentUserId)
            repository.ensureDefaultRbacOwnerAccount(
                userId = currentUserId,
                ownerEmail = ownerEmail,
                ownerName = "Ketua / Admin RT 02"
            ).onSuccess { ownerAcc ->
                val (token, jti) = RbacSecurityManager.issueSessionJwt(ownerAcc, jwtSecretBytes)
                if (_activeRbacSession.value.accountId == "owner_admin" &&
                    _activeRbacSession.value.isGoogleOwnerFallback
                ) {
                    _activeRbacSession.value = ActiveRbacSession(
                        accountId = ownerAcc.id,
                        email = ownerAcc.email,
                        fullName = ownerAcc.fullName,
                        role = ownerAcc.roleEnum(),
                        jwtToken = token,
                        jti = jti,
                        isGoogleOwnerFallback = true
                    )
                }
            }
        }
        viewModelScope.launch {
            rbacUsersState.collect { state ->
                val users = (state as? UiState.Success)?.data ?: return@collect
                val current = _activeRbacSession.value
                val matched = users.firstOrNull {
                    (current.accountId.isNotBlank() && it.id == current.accountId) ||
                        it.email.equals(current.email, ignoreCase = true)
                } ?: return@collect
                if (!matched.isActive && !current.isGoogleOwnerFallback) {
                    _isRbacLoginGateOpen.value = true
                    _feedbackMessage.value = "Akun ${matched.email} dinonaktifkan oleh Admin."
                    return@collect
                }
                if (matched.roleEnum() != current.role || matched.fullName != current.fullName) {
                    _activeRbacSession.value = current.copy(
                        accountId = matched.id,
                        fullName = matched.fullName,
                        role = matched.roleEnum()
                    )
                    if (!current.hasPermission(RbacPermission.VIEW_CITIZEN_RECORDS) &&
                        _activeTab.value in setOf(MainTab.WARGA, MainTab.KK, MainTab.KLASIFIKASI, MainTab.TRANSFER, MainTab.RBAC)
                    ) {
                        _activeTab.value = MainTab.DASHBOARD
                    } else if (!current.hasPermission(RbacPermission.MANAGE_USERS) && _activeTab.value == MainTab.RBAC) {
                        _activeTab.value = MainTab.DASHBOARD
                    }
                }
            }
        }
    }

    private fun createInitialGoogleOwnerSession(): ActiveRbacSession {
        val safeEmail = ownerEmail.trim().lowercase().ifBlank { "admin@rt02rw08.id" }
        val ownerStub = RbacUserAccount(
            id = "owner_admin",
            userId = currentUserId,
            email = safeEmail,
            fullName = "Ketua / Admin RT 02",
            role = UserRole.ADMIN.label,
            isActive = true,
            isPrimaryOwner = true
        )
        val (jwt, jti) = RbacSecurityManager.issueSessionJwt(ownerStub, jwtSecretBytes)
        return ActiveRbacSession(
            accountId = ownerStub.id,
            email = safeEmail,
            fullName = ownerStub.fullName,
            role = UserRole.ADMIN,
            jwtToken = jwt,
            jti = jti,
            isGoogleOwnerFallback = true
        )
    }

    /**
     * Middleware RBAC & JWT di lapisan ViewModel: memverifikasi token JWT sesi aktif,
     * mengecek revocation JTI, status aktif akun, dan izin (RbacPermission) sebelum mutasi.
     */
    private fun authorizeAction(requiredPermission: RbacPermission, actionName: String): JwtClaims? {
        val session = _activeRbacSession.value
        val users = (rbacUsersState.value as? UiState.Success)?.data ?: emptyList()
        val matchedAccount = users.firstOrNull {
            (session.accountId.isNotBlank() && it.id == session.accountId) ||
                it.email.equals(session.email, ignoreCase = true)
        }
        val result = RbacSecurityManager.authorizeRequest(
            token = session.jwtToken,
            secretBytes = jwtSecretBytes,
            activeAccount = matchedAccount,
            requiredPermission = requiredPermission
        )
        return result.getOrElse { err ->
            val msg = err.localizedMessage ?: "Akses ditolak oleh middleware RBAC."
            _feedbackMessage.value = msg
            logSecurityEvent(
                actorEmail = session.email,
                actorName = session.fullName,
                actorRole = session.role.label,
                action = actionName,
                target = "${requiredPermission.code} ($msg)",
                status = "DENIED"
            )
            null
        }
    }

    private fun logSecurityEvent(
        actorEmail: String,
        actorName: String,
        actorRole: String,
        action: String,
        target: String,
        status: String = "SUCCESS"
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.addActivityLog(
                currentUserId,
                ActivityLogEntry(
                    userId = currentUserId,
                    actorEmail = actorEmail,
                    actorName = actorName,
                    actorRole = actorRole,
                    action = action,
                    target = target,
                    status = status,
                    timestampMillis = System.currentTimeMillis()
                )
            )
        }
    }

    private fun logCurrentActorEvent(action: String, target: String, status: String = "SUCCESS") {
        val session = _activeRbacSession.value
        logSecurityEvent(
            actorEmail = session.email,
            actorName = session.fullName,
            actorRole = session.role.label,
            action = action,
            target = target,
            status = status
        )
    }

    fun retryDashboardObservation() {
        dashboardRetryTrigger.value += 1
    }

    fun retryResidentsObservation() {
        residentsRetryTrigger.value += 1
    }

    fun retryAnnouncementsObservation() {
        announcementsRetryTrigger.value += 1
    }

    fun retryLettersObservation() {
        lettersRetryTrigger.value += 1
    }

    fun retryFinanceObservation() {
        duesRetryTrigger.value += 1
        cashRetryTrigger.value += 1
    }

    fun retryRbacObservation() {
        rbacRetryTrigger.value += 1
    }

    fun retryComplaintsObservation() {
        complaintsRetryTrigger.value += 1
    }

    fun openRbacLoginGate() {
        _isRbacLoginGateOpen.value = true
    }

    fun closeRbacLoginGate() {
        _isRbacLoginGateOpen.value = false
    }

    fun selectTab(tab: MainTab) {
        val session = _activeRbacSession.value
        val allowed = when (tab) {
            MainTab.RBAC -> session.hasPermission(RbacPermission.MANAGE_USERS)
            MainTab.TRANSFER -> session.hasPermission(RbacPermission.BACKUP_RESTORE)
            MainTab.WARGA, MainTab.KK, MainTab.KLASIFIKASI -> session.hasPermission(RbacPermission.VIEW_CITIZEN_RECORDS)
            else -> true
        }
        if (!allowed) {
            _feedbackMessage.value = "Menu ${tab.name} tidak tersedia untuk role ${session.role.badgeLabel}."
            return
        }
        _activeTab.value = tab
    }

    fun selectKeuanganSubTab(subTab: KeuanganSubTab) {
        _keuanganSubTab.value = subTab
    }

    fun openKeuangan(subTab: KeuanganSubTab = KeuanganSubTab.IURAN) {
        _keuanganSubTab.value = subTab
        _activeTab.value = MainTab.KEUANGAN
    }

    fun openWargaWithFilter(
        statusTinggal: StatusTinggal? = null,
        jenisKelamin: JenisKelamin? = null
    ) {
        if (!_activeRbacSession.value.hasPermission(RbacPermission.VIEW_CITIZEN_RECORDS)) {
            _feedbackMessage.value = "Role ${_activeRbacSession.value.role.badgeLabel} hanya memiliki akses baca layanan warga."
            return
        }
        _filterState.value = FilterState(
            searchQuery = "",
            statusTinggal = statusTinggal,
            jenisKelamin = jenisKelamin
        )
        _activeTab.value = MainTab.WARGA
    }

    fun openKkWithFilter(statusRumah: StatusRumah? = null) {
        if (!_activeRbacSession.value.hasPermission(RbacPermission.VIEW_CITIZEN_RECORDS)) {
            _feedbackMessage.value = "Role ${_activeRbacSession.value.role.badgeLabel} tidak dapat membuka daftar Kartu Keluarga."
            return
        }
        _filterState.value = FilterState(
            searchQuery = "",
            statusRumah = statusRumah
        )
        _activeTab.value = MainTab.KK
    }

    fun openKlasifikasiWithFilter(kategori: KlasifikasiKategori? = null) {
        _filterState.value = FilterState(
            searchQuery = "",
            klasifikasiKategori = kategori
        )
        _klasifikasiOnlyPriority.value = true
        _activeTab.value = MainTab.KLASIFIKASI
    }

    fun openKomunikasiWithFilter(kategori: AnnouncementCategory? = null) {
        _filterState.value = FilterState(
            searchQuery = "",
            announcementCategory = kategori
        )
        _activeTab.value = MainTab.KOMUNIKASI
    }

    fun openSuratWithFilter(letterType: LetterType? = null) {
        _filterState.value = FilterState(
            searchQuery = "",
            letterType = letterType
        )
        _activeTab.value = MainTab.SURAT
    }

    fun openSuratWithPendingApproval() {
        _filterState.value = FilterState(
            searchQuery = "",
            letterApprovalStatus = LetterApprovalStatus.MENUNGGU
        )
        _activeTab.value = MainTab.SURAT
    }

    fun openWargaWithAgeGroup(ageGroup: AgeGroup) {
        _filterState.value = FilterState(
            searchQuery = "",
            ageGroup = ageGroup
        )
        _activeTab.value = MainTab.WARGA
    }

    fun toggleAgeGroupFilter(ageGroup: AgeGroup?) {
        _filterState.value = _filterState.value.copy(
            ageGroup = if (_filterState.value.ageGroup == ageGroup) null else ageGroup
        )
    }

    fun updateSearchQuery(query: String) {
        _filterState.value = _filterState.value.copy(searchQuery = query)
    }

    fun toggleStatusTinggalFilter(status: StatusTinggal?) {
        _filterState.value = _filterState.value.copy(
            statusTinggal = if (_filterState.value.statusTinggal == status) null else status
        )
    }

    fun toggleJenisKelaminFilter(jk: JenisKelamin?) {
        _filterState.value = _filterState.value.copy(
            jenisKelamin = if (_filterState.value.jenisKelamin == jk) null else jk
        )
    }

    fun toggleStatusRumahFilter(status: StatusRumah?) {
        _filterState.value = _filterState.value.copy(
            statusRumah = if (_filterState.value.statusRumah == status) null else status
        )
    }

    fun toggleKlasifikasiKategoriFilter(kategori: KlasifikasiKategori?) {
        _filterState.value = _filterState.value.copy(
            klasifikasiKategori = if (_filterState.value.klasifikasiKategori == kategori) null else kategori
        )
    }

    fun toggleAnnouncementCategoryFilter(kategori: AnnouncementCategory?) {
        _filterState.value = _filterState.value.copy(
            announcementCategory = if (_filterState.value.announcementCategory == kategori) null else kategori
        )
    }

    fun toggleLetterTypeFilter(letterType: LetterType?) {
        _filterState.value = _filterState.value.copy(
            letterType = if (_filterState.value.letterType == letterType) null else letterType
        )
    }

    fun toggleLetterApprovalFilter(status: LetterApprovalStatus?) {
        _filterState.value = _filterState.value.copy(
            letterApprovalStatus = if (_filterState.value.letterApprovalStatus == status) null else status
        )
    }

    fun toggleLetterOnlineOnly() {
        _filterState.value = _filterState.value.copy(
            letterOnlineOnly = !_filterState.value.letterOnlineOnly
        )
    }

    fun setKlasifikasiOnlyPriority(onlyPriority: Boolean) {
        _klasifikasiOnlyPriority.value = onlyPriority
    }

    fun clearAllFilters() {
        _filterState.value = FilterState()
    }

    fun toggleMaskSensitiveDigits() {
        _maskSensitiveDigits.value = !_maskSensitiveDigits.value
    }

    fun clearFeedback() {
        _feedbackMessage.value = null
    }

    fun showMessage(msg: String) {
        _feedbackMessage.value = msg
    }

    fun filterHouseholds(households: List<Household>, filter: FilterState): List<Household> {
        val q = filter.searchQuery.trim().lowercase()
        return households.filter { kk ->
            val matchesQuery = q.isEmpty() ||
                kk.kepalaKeluarga.lowercase().contains(q) ||
                kk.nomorKk.lowercase().contains(q) ||
                kk.nomorRumah.lowercase().contains(q) ||
                kk.alamat.lowercase().contains(q)
            val matchesStatus = filter.statusRumah == null || kk.statusRumahEnum() == filter.statusRumah
            matchesQuery && matchesStatus
        }
    }

    fun filterResidents(
        residents: List<Resident>,
        households: List<Household>,
        filter: FilterState
    ): List<Resident> {
        val q = filter.searchQuery.trim().lowercase()
        val kkById = households.associateBy { it.id }
        val kkByNo = households.associateBy { it.nomorKk }
        return residents.filter { r ->
            val linkedKk = kkById[r.kkId] ?: kkByNo[r.nomorKk]
            val noRumah = r.nomorRumah.ifBlank { linkedKk?.nomorRumah.orEmpty() }
            val matchesQuery = q.isEmpty() ||
                r.namaLengkap.lowercase().contains(q) ||
                r.nik.lowercase().contains(q) ||
                r.nomorKk.lowercase().contains(q) ||
                noRumah.lowercase().contains(q)
            val matchesStatus = filter.statusTinggal == null || r.statusTinggalEnum() == filter.statusTinggal
            val matchesJk = filter.jenisKelamin == null || r.jenisKelaminEnum() == filter.jenisKelamin
            matchesQuery && matchesStatus && matchesJk
        }
    }

    fun saveHousehold(household: Household, onDone: () -> Unit = {}) {
        val perm = if (household.id.isBlank()) RbacPermission.CREATE_DATA else RbacPermission.EDIT_DATA
        if (authorizeAction(perm, "SAVE_KK") == null) return
        viewModelScope.launch {
            _isBusy.value = true
            val result = if (household.id.isBlank()) {
                repository.addHousehold(currentUserId, household)
            } else {
                repository.updateHousehold(currentUserId, household)
            }
            _isBusy.value = false
            result.onSuccess {
                _feedbackMessage.value = if (household.id.isBlank()) {
                    "Data KK berhasil ditambahkan."
                } else {
                    "Data KK berhasil diperbarui."
                }
                logCurrentActorEvent(if (household.id.isBlank()) "CREATE_KK" else "UPDATE_KK", household.kepalaKeluarga)
                onDone()
            }.onFailure { err ->
                _feedbackMessage.value = "Gagal menyimpan KK: ${err.localizedMessage ?: "Kesalahan tidak diketahui"}"
            }
        }
    }

    fun deleteHousehold(householdId: String, deleteLinkedResidents: Boolean, onDone: () -> Unit = {}) {
        if (authorizeAction(RbacPermission.DELETE_DATA, "DELETE_KK") == null) return
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.deleteHousehold(currentUserId, householdId, deleteLinkedResidents)
            _isBusy.value = false
            result.onSuccess {
                _feedbackMessage.value = if (deleteLinkedResidents) {
                    "Data KK beserta anggota keluarganya telah dihapus."
                } else {
                    "Data KK berhasil dihapus."
                }
                logCurrentActorEvent("DELETE_KK", householdId)
                onDone()
            }.onFailure { err ->
                _feedbackMessage.value = "Gagal menghapus KK: ${err.localizedMessage ?: "Kesalahan tidak diketahui"}"
            }
        }
    }

    fun saveResident(resident: Resident, onDone: () -> Unit = {}) {
        val perm = if (resident.id.isBlank()) RbacPermission.CREATE_DATA else RbacPermission.EDIT_DATA
        if (authorizeAction(perm, "SAVE_RESIDENT") == null) return
        viewModelScope.launch {
            _isBusy.value = true
            val result = if (resident.id.isBlank()) {
                repository.addResident(currentUserId, resident)
            } else {
                repository.updateResident(currentUserId, resident)
            }
            _isBusy.value = false
            result.onSuccess {
                _feedbackMessage.value = if (resident.id.isBlank()) {
                    "Data warga berhasil ditambahkan."
                } else {
                    "Data warga berhasil diperbarui."
                }
                logCurrentActorEvent(if (resident.id.isBlank()) "CREATE_WARGA" else "UPDATE_WARGA", resident.namaLengkap)
                onDone()
            }.onFailure { err ->
                _feedbackMessage.value = "Gagal menyimpan data warga: ${err.localizedMessage ?: "Kesalahan tidak diketahui"}"
            }
        }
    }

    fun saveResidentSpecialClassification(
        residentId: String,
        lansia: Boolean,
        balitaPosyandu: Boolean,
        disabilitas: Boolean,
        penerimaBansos: Boolean,
        jenisBansos: String,
        catatanKhusus: String,
        onDone: () -> Unit = {}
    ) {
        if (authorizeAction(RbacPermission.EDIT_DATA, "UPDATE_KLASIFIKASI") == null) return
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.updateResidentSpecialClassification(
                userId = currentUserId,
                residentId = residentId,
                lansia = lansia,
                balitaPosyandu = balitaPosyandu,
                disabilitas = disabilitas,
                penerimaBansos = penerimaBansos,
                jenisBansos = jenisBansos,
                catatanKhusus = catatanKhusus
            )
            _isBusy.value = false
            result.onSuccess {
                _feedbackMessage.value = "Penandaan klasifikasi khusus warga berhasil disimpan."
                logCurrentActorEvent("UPDATE_KLASIFIKASI", residentId)
                onDone()
            }.onFailure { err ->
                _feedbackMessage.value = "Gagal menyimpan klasifikasi khusus: ${err.localizedMessage ?: "Kesalahan tidak diketahui"}"
            }
        }
    }

    fun deleteResident(residentId: String, onDone: () -> Unit = {}) {
        if (authorizeAction(RbacPermission.DELETE_DATA, "DELETE_WARGA") == null) return
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.deleteResident(currentUserId, residentId)
            _isBusy.value = false
            result.onSuccess {
                _feedbackMessage.value = "Data warga berhasil dihapus."
                logCurrentActorEvent("DELETE_WARGA", residentId)
                onDone()
            }.onFailure { err ->
                _feedbackMessage.value = "Gagal menghapus data warga: ${err.localizedMessage ?: "Kesalahan tidak diketahui"}"
            }
        }
    }

    fun saveAnnouncement(announcement: Announcement, onDone: () -> Unit = {}) {
        val perm = if (announcement.id.isBlank()) RbacPermission.CREATE_DATA else RbacPermission.EDIT_DATA
        if (authorizeAction(perm, "SAVE_ANNOUNCEMENT") == null) return
        viewModelScope.launch {
            _isBusy.value = true
            val result = if (announcement.id.isBlank()) {
                repository.addAnnouncement(currentUserId, announcement)
            } else {
                repository.updateAnnouncement(currentUserId, announcement)
            }
            _isBusy.value = false
            result.onSuccess {
                _feedbackMessage.value = if (announcement.id.isBlank()) {
                    "Pengumuman & agenda RT berhasil dipublikasikan."
                } else {
                    "Pengumuman & agenda RT berhasil diperbarui."
                }
                logCurrentActorEvent(if (announcement.id.isBlank()) "CREATE_INFO_RT" else "UPDATE_INFO_RT", announcement.judul)
                onDone()
            }.onFailure { err ->
                _feedbackMessage.value = "Gagal menyimpan pengumuman: ${err.localizedMessage ?: "Kesalahan tidak diketahui"}"
            }
        }
    }

    fun toggleAnnouncementPinned(announcement: Announcement) {
        if (authorizeAction(RbacPermission.EDIT_DATA, "PIN_ANNOUNCEMENT") == null) return
        viewModelScope.launch {
            _isBusy.value = true
            val targetPinned = !announcement.pinned
            val result = repository.toggleAnnouncementPinned(
                userId = currentUserId,
                announcementId = announcement.id,
                pinned = targetPinned
            )
            _isBusy.value = false
            result.onSuccess {
                _feedbackMessage.value = if (targetPinned) {
                    "Pengumuman disematkan di bagian atas papan info."
                } else {
                    "Semat pengumuman dilepas."
                }
                logCurrentActorEvent("PIN_INFO_RT", announcement.judul)
            }.onFailure { err ->
                _feedbackMessage.value = "Gagal mengubah status semat: ${err.localizedMessage ?: "Kesalahan tidak diketahui"}"
            }
        }
    }

    fun deleteAnnouncement(announcementId: String, onDone: () -> Unit = {}) {
        if (authorizeAction(RbacPermission.DELETE_DATA, "DELETE_INFO_RT") == null) return
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.deleteAnnouncement(currentUserId, announcementId)
            _isBusy.value = false
            result.onSuccess {
                _feedbackMessage.value = "Pengumuman telah dihapus."
                logCurrentActorEvent("DELETE_INFO_RT", announcementId)
                onDone()
            }.onFailure { err ->
                _feedbackMessage.value = "Gagal menghapus pengumuman: ${err.localizedMessage ?: "Kesalahan tidak diketahui"}"
            }
        }
    }

    fun seedSampleAnnouncements() {
        if (authorizeAction(RbacPermission.CREATE_DATA, "SEED_ANNOUNCEMENTS") == null) return
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.seedSampleAnnouncements(currentUserId)
            _isBusy.value = false
            result.onSuccess { count ->
                _feedbackMessage.value = "$count contoh pengumuman & agenda RT berhasil dimuat."
            }.onFailure { err ->
                _feedbackMessage.value = "Gagal memuat contoh pengumuman: ${err.localizedMessage}"
            }
        }
    }

    fun saveLetterConfig(config: LetterTemplateConfig, onDone: () -> Unit = {}) {
        if (authorizeAction(RbacPermission.MANAGE_SYSTEM_SETTINGS, "SAVE_LETTER_CONFIG") == null) return
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.saveLetterConfig(currentUserId, config)
            _isBusy.value = false
            result.onSuccess {
                _feedbackMessage.value = "Pengaturan kop wilayah & template surat berhasil disimpan."
                logCurrentActorEvent("UPDATE_TEMPLATE_SURAT", "${config.rtLabel} ${config.rwLabel}")
                onDone()
            }.onFailure { err ->
                _feedbackMessage.value = "Gagal menyimpan pengaturan template: ${err.localizedMessage ?: "Kesalahan tidak diketahui"}"
            }
        }
    }

    fun saveLetter(letter: CoverLetter, onDone: () -> Unit = {}) {
        val isCitizenOnlineNew = letter.id.isBlank() && letter.submissionModeEnum() == LetterSubmissionMode.ONLINE_WARGA
        val perm = when {
            isCitizenOnlineNew -> RbacPermission.SUBMIT_LETTER
            letter.id.isBlank() -> RbacPermission.CREATE_DATA
            else -> RbacPermission.EDIT_DATA
        }
        val claims = authorizeAction(perm, "SAVE_LETTER") ?: return
        val sanitizedLetter = if (!RbacPolicy.hasPermission(claims.role, RbacPermission.APPROVE_WORKFLOW)) {
            letter.copy(
                statusPersetujuan = LetterApprovalStatus.MENUNGGU.label,
                disetujuiOleh = "",
                signedDigital = false,
                signatureCode = "",
                qrPayload = "",
                signedAtMillis = 0L
            )
        } else {
            letter
        }

        viewModelScope.launch {
            _isBusy.value = true
            val result = if (sanitizedLetter.id.isBlank()) {
                repository.addLetter(currentUserId, sanitizedLetter)
            } else {
                repository.updateLetter(currentUserId, sanitizedLetter)
            }
            _isBusy.value = false
            result.onSuccess {
                _feedbackMessage.value = when {
                    sanitizedLetter.id.isBlank() &&
                        sanitizedLetter.submissionModeEnum() == LetterSubmissionMode.ONLINE_WARGA &&
                        sanitizedLetter.approvalStatusEnum() == LetterApprovalStatus.MENUNGGU ->
                        "Pengajuan online warga terkirim. Menunggu persetujuan Ketua RT."
                    sanitizedLetter.id.isBlank() && sanitizedLetter.signedDigital ->
                        "Surat diterbitkan & disahkan Ketua RT dengan QR Code."
                    sanitizedLetter.id.isBlank() ->
                        "Draf surat berhasil disimpan."
                    else ->
                        "Data surat berhasil diperbarui."
                }
                logCurrentActorEvent(if (sanitizedLetter.id.isBlank()) "SUBMIT_SURAT" else "UPDATE_SURAT", "${sanitizedLetter.nomorSurat} (${sanitizedLetter.namaWarga})")
                onDone()
            }.onFailure { err ->
                _feedbackMessage.value = "Gagal menyimpan surat: ${err.localizedMessage ?: "Kesalahan tidak diketahui"}"
            }
        }
    }

    fun approveLetter(
        letter: CoverLetter,
        approve: Boolean,
        catatan: String = "",
        autoSignQr: Boolean = true,
        onDone: () -> Unit = {}
    ) {
        if (authorizeAction(RbacPermission.APPROVE_WORKFLOW, "APPROVE_LETTER") == null) return
        viewModelScope.launch {
            _isBusy.value = true
            val chairmanName = letterConfigState.value.namaKetuaRt
            val result = repository.approveLetter(
                userId = currentUserId,
                letter = letter,
                approve = approve,
                ketuaRtName = chairmanName,
                catatan = catatan,
                autoSignQr = autoSignQr
            )
            _isBusy.value = false
            result.onSuccess {
                _feedbackMessage.value = if (approve) {
                    if (autoSignQr) {
                        "Surat ${letter.nomorSurat} disetujui Ketua RT & disahkan dengan QR Code."
                    } else {
                        "Surat ${letter.nomorSurat} disetujui Ketua RT."
                    }
                } else {
                    "Pengajuan surat ${letter.nomorSurat} ditolak oleh Ketua RT."
                }
                logCurrentActorEvent(if (approve) "APPROVE_SURAT" else "REJECT_SURAT", letter.nomorSurat)
                onDone()
            }.onFailure { err ->
                _feedbackMessage.value = "Gagal memproses persetujuan Ketua RT: ${err.localizedMessage ?: "Kesalahan tidak diketahui"}"
            }
        }
    }

    fun setLetterDigitalSignature(letter: CoverLetter, signed: Boolean) {
        if (authorizeAction(RbacPermission.APPROVE_WORKFLOW, "SIGN_LETTER_QR") == null) return
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.setLetterDigitalSignature(currentUserId, letter, signed)
            _isBusy.value = false
            result.onSuccess {
                _feedbackMessage.value = if (signed) {
                    "Surat disahkan secara digital dengan QR Code verifikasi."
                } else {
                    "Pengesahan digital surat dibatalkan (dikembalikan ke draf)."
                }
                logCurrentActorEvent(if (signed) "SIGN_QR_SURAT" else "REVOKE_QR_SURAT", letter.nomorSurat)
            }.onFailure { err ->
                _feedbackMessage.value = "Gagal memproses pengesahan: ${err.localizedMessage ?: "Kesalahan tidak diketahui"}"
            }
        }
    }

    fun deleteLetter(letterId: String, onDone: () -> Unit = {}) {
        if (authorizeAction(RbacPermission.DELETE_DATA, "DELETE_SURAT") == null) return
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.deleteLetter(currentUserId, letterId)
            _isBusy.value = false
            result.onSuccess {
                _feedbackMessage.value = "Surat pengantar berhasil dihapus."
                logCurrentActorEvent("DELETE_SURAT", letterId)
                onDone()
            }.onFailure { err ->
                _feedbackMessage.value = "Gagal menghapus surat: ${err.localizedMessage ?: "Kesalahan tidak diketahui"}"
            }
        }
    }

    fun seedSampleLetters() {
        if (authorizeAction(RbacPermission.CREATE_DATA, "SEED_LETTERS") == null) return
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.seedSampleLetters(currentUserId)
            _isBusy.value = false
            result.onSuccess { count ->
                _feedbackMessage.value = "$count contoh surat pengantar QR berhasil dimuat."
            }.onFailure { err ->
                _feedbackMessage.value = "Gagal memuat contoh surat: ${err.localizedMessage}"
            }
        }
    }

    fun seedSampleData() {
        if (authorizeAction(RbacPermission.CREATE_DATA, "SEED_SAMPLE_DATA") == null) return
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.seedSampleData(currentUserId)
            _isBusy.value = false
            result.onSuccess { count ->
                _feedbackMessage.value = "$count data contoh RT 02 RW 08 berhasil dimuat."
            }.onFailure { err ->
                _feedbackMessage.value = "Gagal memuat data contoh: ${err.localizedMessage}"
            }
        }
    }

    fun deleteAllSampleData() {
        if (authorizeAction(RbacPermission.DELETE_DATA, "DELETE_SAMPLE_DATA") == null) return
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.deleteAllSampleData(currentUserId)
            _isBusy.value = false
            result.onSuccess { count ->
                _feedbackMessage.value = if (count > 0) {
                    "$count data contoh berhasil dihapus."
                } else {
                    "Tidak ada data contoh tersisa."
                }
                logCurrentActorEvent("DELETE_SAMPLE_DATA", "$count entri")
            }.onFailure { err ->
                _feedbackMessage.value = "Gagal menghapus data contoh: ${err.localizedMessage}"
            }
        }
    }

    fun importFromCsvText(csvContent: String) {
        if (authorizeAction(RbacPermission.CREATE_DATA, "IMPORT_CSV") == null) return
        viewModelScope.launch {
            val rows = CsvHelper.parseImportCsv(csvContent)
            if (rows.isEmpty()) {
                _feedbackMessage.value = "File CSV kosong atau format kolom (nik, nama_lengkap, nomor_kk) tidak terbaca."
                return@launch
            }
            _isBusy.value = true
            val existingKk = (householdsState.value as? UiState.Success)?.data ?: emptyList()
            val result = repository.importCsvRows(currentUserId, rows, existingKk)
            _isBusy.value = false
            result.onSuccess { summary ->
                _feedbackMessage.value =
                    "Impor selesai: ${summary.importedResidents} warga ditambahkan, ${summary.createdHouseholds} KK baru dibuat."
                logCurrentActorEvent("IMPORT_CSV", "${summary.importedResidents} warga, ${summary.createdHouseholds} KK")
            }.onFailure { err ->
                _feedbackMessage.value = "Gagal mengimpor CSV: ${err.localizedMessage}"
            }
        }
    }

    fun seedSampleFinanceData() {
        if (authorizeAction(RbacPermission.CREATE_DATA, "SEED_FINANCE") == null) return
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.seedSampleFinanceData(currentUserId)
            _isBusy.value = false
            result.onSuccess { count ->
                _feedbackMessage.value = "$count data contoh Iuran & Kas RT berhasil dimuat."
            }.onFailure { err ->
                _feedbackMessage.value = "Gagal memuat data contoh keuangan: ${err.localizedMessage}"
            }
        }
    }

    fun saveDuesConfig(config: DuesConfig, onDone: () -> Unit = {}) {
        if (authorizeAction(RbacPermission.MANAGE_SYSTEM_SETTINGS, "SAVE_DUES_CONFIG") == null) return
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.saveDuesConfig(currentUserId, config)
            _isBusy.value = false
            result.onSuccess {
                _feedbackMessage.value = "Tarif iuran & info rekening/QRIS berhasil diperbarui."
                logCurrentActorEvent("UPDATE_TARIF_IURAN", "Rp${config.tarifBulanan}/bln")
                onDone()
            }.onFailure { err ->
                _feedbackMessage.value = "Gagal menyimpan pengaturan iuran: ${err.localizedMessage}"
            }
        }
    }

    fun generateMonthlyDues(
        bulanTahun: String,
        jenisIuran: DuesType,
        nominal: Long,
        onDone: () -> Unit = {}
    ) {
        if (authorizeAction(RbacPermission.CREATE_DATA, "GENERATE_DUES") == null) return
        viewModelScope.launch {
            val kkList = (householdsState.value as? UiState.Success)?.data ?: emptyList()
            val existingDues = (duesState.value as? UiState.Success)?.data ?: emptyList()
            _isBusy.value = true
            val result = repository.generateMonthlyDues(
                userId = currentUserId,
                households = kkList,
                existingDues = existingDues,
                bulanTahun = bulanTahun,
                jenisIuran = jenisIuran,
                nominal = nominal
            )
            _isBusy.value = false
            result.onSuccess { createdCount ->
                _feedbackMessage.value = if (createdCount > 0) {
                    "$createdCount tagihan ${jenisIuran.label} periode $bulanTahun berhasil diterbitkan."
                } else {
                    "Seluruh KK sudah memiliki tagihan ${jenisIuran.label} untuk periode $bulanTahun."
                }
                logCurrentActorEvent("GENERATE_IURAN", "$createdCount tagihan ($bulanTahun)")
                onDone()
            }.onFailure { err ->
                _feedbackMessage.value = "Gagal menerbitkan tagihan bulanan: ${err.localizedMessage}"
            }
        }
    }

    fun saveDuesRecord(dues: DuesRecord, onDone: () -> Unit = {}) {
        val perm = if (dues.id.isBlank()) RbacPermission.CREATE_DATA else RbacPermission.EDIT_DATA
        if (authorizeAction(perm, "SAVE_DUES") == null) return
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.saveDuesRecord(currentUserId, dues)
            _isBusy.value = false
            result.onSuccess {
                _feedbackMessage.value = "Tagihan iuran warga berhasil disimpan."
                logCurrentActorEvent("SAVE_IURAN", "${dues.kepalaKeluarga} (${dues.bulanTahun})")
                onDone()
            }.onFailure { err ->
                _feedbackMessage.value = "Gagal menyimpan tagihan iuran: ${err.localizedMessage}"
            }
        }
    }

    fun recordDuesPayment(
        dues: DuesRecord,
        paymentDeltaNominal: Long,
        metodeBayar: String,
        tanggalBayar: String,
        buktiNama: String,
        buktiBase64: String,
        verifiedImmediately: Boolean,
        catatKeBukuKas: Boolean,
        onDone: () -> Unit = {}
    ) {
        val claims = authorizeAction(RbacPermission.PAY_DUES, "PAY_DUES") ?: return
        val canVerifyNow = RbacPolicy.hasPermission(claims.role, RbacPermission.APPROVE_WORKFLOW)
        val effectiveVerifyNow = if (canVerifyNow) verifiedImmediately else false
        val effectiveCatatKas = if (canVerifyNow) catatKeBukuKas else false

        viewModelScope.launch {
            _isBusy.value = true
            val config = duesConfigState.value
            val result = repository.recordDuesPayment(
                userId = currentUserId,
                dues = dues,
                paymentDeltaNominal = paymentDeltaNominal,
                metodeBayar = metodeBayar,
                tanggalBayar = tanggalBayar,
                buktiNama = buktiNama,
                buktiBase64 = buktiBase64,
                verifiedImmediately = effectiveVerifyNow,
                treasurerName = config.namaBendahara,
                catatKeBukuKas = effectiveCatatKas
            )
            _isBusy.value = false
            result.onSuccess {
                _feedbackMessage.value = if (effectiveVerifyNow) {
                    "Pembayaran iuran dicatat & diverifikasi bendahara."
                } else {
                    "Pembayaran dicatat, menunggu verifikasi bendahara."
                }
                logCurrentActorEvent("BAYAR_IURAN", "${dues.kepalaKeluarga} Rp$paymentDeltaNominal")
                onDone()
            }.onFailure { err ->
                _feedbackMessage.value = "Gagal mencatat pembayaran: ${err.localizedMessage}"
            }
        }
    }

    fun verifyDuesPayment(
        dues: DuesRecord,
        approve: Boolean,
        catatKeBukuKasIfNeeded: Boolean = true
    ) {
        if (authorizeAction(RbacPermission.APPROVE_WORKFLOW, "VERIFY_DUES") == null) return
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.verifyDuesPayment(
                userId = currentUserId,
                dues = dues,
                approve = approve,
                treasurerName = duesConfigState.value.namaBendahara,
                catatKeBukuKasIfNeeded = catatKeBukuKasIfNeeded
            )
            _isBusy.value = false
            result.onSuccess {
                _feedbackMessage.value = if (approve) {
                    "Pembayaran iuran ${dues.kepalaKeluarga} diverifikasi Bendahara."
                } else {
                    "Verifikasi pembayaran ${dues.kepalaKeluarga} ditolak."
                }
                logCurrentActorEvent(if (approve) "VERIFY_IURAN" else "REJECT_IURAN", dues.kepalaKeluarga)
            }.onFailure { err ->
                _feedbackMessage.value = "Gagal memverifikasi pembayaran: ${err.localizedMessage}"
            }
        }
    }

    fun deleteDuesRecord(duesId: String, onDone: () -> Unit = {}) {
        if (authorizeAction(RbacPermission.DELETE_DATA, "DELETE_DUES") == null) return
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.deleteDuesRecord(currentUserId, duesId)
            _isBusy.value = false
            result.onSuccess {
                _feedbackMessage.value = "Tagihan iuran dihapus."
                logCurrentActorEvent("DELETE_IURAN", duesId)
                onDone()
            }.onFailure { err ->
                _feedbackMessage.value = "Gagal menghapus tagihan: ${err.localizedMessage}"
            }
        }
    }

    fun saveCashTransaction(tx: CashTransaction, onDone: () -> Unit = {}) {
        val perm = if (tx.id.isBlank()) RbacPermission.CREATE_DATA else RbacPermission.EDIT_DATA
        if (authorizeAction(perm, "SAVE_CASH_TX") == null) return
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.saveCashTransaction(currentUserId, tx)
            _isBusy.value = false
            result.onSuccess {
                val flowLabel = if (tx.tipeEnum() == CashFlowType.PEMASUKAN) "Pemasukan" else "Pengeluaran"
                _feedbackMessage.value = "$flowLabel kas RT berhasil dicatat."
                logCurrentActorEvent("SAVE_KAS", "${tx.judul} (${tx.tipe})")
                onDone()
            }.onFailure { err ->
                _feedbackMessage.value = "Gagal menyimpan transaksi kas: ${err.localizedMessage}"
            }
        }
    }

    fun approveCashTransaction(tx: CashTransaction, approve: Boolean) {
        if (authorizeAction(RbacPermission.APPROVE_WORKFLOW, "APPROVE_CASH_TX") == null) return
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.approveCashTransaction(
                userId = currentUserId,
                txId = tx.id,
                approve = approve,
                chairmanName = duesConfigState.value.namaKetuaRt
            )
            _isBusy.value = false
            result.onSuccess {
                _feedbackMessage.value = if (approve) {
                    "Pengeluaran \"${tx.judul}\" disetujui Ketua RT & memotong saldo kas."
                } else {
                    "Pengeluaran \"${tx.judul}\" ditolak oleh Ketua RT."
                }
                logCurrentActorEvent(if (approve) "APPROVE_KAS" else "REJECT_KAS", tx.judul)
            }.onFailure { err ->
                _feedbackMessage.value = "Gagal memproses persetujuan Ketua RT: ${err.localizedMessage}"
            }
        }
    }

    fun deleteCashTransaction(txId: String, onDone: () -> Unit = {}) {
        if (authorizeAction(RbacPermission.DELETE_DATA, "DELETE_CASH_TX") == null) return
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.deleteCashTransaction(currentUserId, txId)
            _isBusy.value = false
            result.onSuccess {
                _feedbackMessage.value = "Transaksi kas dihapus."
                logCurrentActorEvent("DELETE_KAS", txId)
                onDone()
            }.onFailure { err ->
                _feedbackMessage.value = "Gagal menghapus transaksi kas: ${err.localizedMessage}"
            }
        }
    }

    fun exportFirestoreBackupJson(
        onReady: (suggestedFileName: String, jsonText: String, pkg: FirestoreBackupPackage) -> Unit
    ) {
        if (authorizeAction(RbacPermission.BACKUP_RESTORE, "EXPORT_BACKUP_JSON") == null) return
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.exportBackupJson(currentUserId)
            _isBusy.value = false
            result.onSuccess { (pkg, jsonText) ->
                val suggestedName = FirestoreBackupHelper.suggestedBackupFileName(pkg.exportedAtMillis)
                logCurrentActorEvent("BACKUP_JSON", "${pkg.totalDocuments} dokumen")
                onReady(suggestedName, jsonText, pkg)
            }.onFailure { err ->
                _feedbackMessage.value =
                    "Gagal menyiapkan cadangan JSON Firestore: ${err.localizedMessage ?: "Kesalahan tidak diketahui"}"
            }
        }
    }

    fun restoreFirestoreBackup(
        pkg: FirestoreBackupPackage,
        mode: BackupRestoreMode,
        onDone: () -> Unit = {}
    ) {
        if (authorizeAction(RbacPermission.BACKUP_RESTORE, "RESTORE_BACKUP_JSON") == null) return
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.restoreBackupPackage(currentUserId, pkg, mode)
            _isBusy.value = false
            result.onSuccess { summary ->
                val modeNote = if (mode == BackupRestoreMode.REPLACE_ALL && summary.deletedCount > 0) {
                    " (${summary.deletedCount} data lama diganti)"
                } else {
                    ""
                }
                _feedbackMessage.value =
                    "Restore selesai: ${summary.totalRestoredDocs} dokumen & ${summary.restoredConfigs} konfigurasi dipulihkan$modeNote."
                logCurrentActorEvent("RESTORE_JSON", "${summary.totalRestoredDocs} dok ($mode)")
                onDone()
            }.onFailure { err ->
                _feedbackMessage.value =
                    "Gagal memulihkan cadangan Firestore: ${err.localizedMessage ?: "Kesalahan tidak diketahui"}"
            }
        }
    }

    // =========================================================================
    // Endpoints Autentikasi RBAC, Password Security, Manajemen User & Pengaduan
    // =========================================================================

    fun beginPendingEmailLoginGate() {
        val current = _activeRbacSession.value
        _activeRbacSession.value = current.copy(jwtToken = "", jti = "")
        _isRbacLoginGateOpen.value = true
    }

    fun loginRbac(email: String, rawPassword: String, onSuccess: () -> Unit = {}) {
        val cleanEmail = email.trim().lowercase()
        if (cleanEmail.isBlank() || rawPassword.isEmpty()) {
            _feedbackMessage.value = "Email dan password wajib diisi."
            return
        }
        val users = (rbacUsersState.value as? UiState.Success)?.data ?: emptyList()
        val target = users.firstOrNull { it.email.equals(cleanEmail, ignoreCase = true) }
        if (target == null) {
            _feedbackMessage.value = "Email atau password tidak valid."
            logSecurityEvent(cleanEmail, cleanEmail, "-", "LOGIN_FAILED", "Email tidak terdaftar", "FAILED")
            return
        }
        if (!target.isActive) {
            _feedbackMessage.value = "Akun ini dinonaktifkan oleh Admin."
            logSecurityEvent(cleanEmail, target.fullName, target.role, "LOGIN_BLOCKED", "Akun nonaktif", "DENIED")
            return
        }
        val now = System.currentTimeMillis()
        if (RbacSecurityManager.isAccountLocked(target, now)) {
            val sec = RbacSecurityManager.remainingLockSeconds(target, now)
            val min = (sec / 60L) + 1L
            _feedbackMessage.value = "Akun terkunci sementara akibat 5x gagal login. Coba lagi dalam ±$min menit."
            logSecurityEvent(cleanEmail, target.fullName, target.role, "LOGIN_LOCKED", "Brute-force lock aktif ($sec dtk)", "DENIED")
            return
        }
        if (target.passwordHash.isBlank()) {
            _feedbackMessage.value = "Akun Google pemilik belum memiliki password lokal. Gunakan 'Masuk sebagai Pemilik Google' lalu atur password di Profil."
            return
        }

        val verified = RbacSecurityManager.verifyPassword(rawPassword, target.passwordHash)
        viewModelScope.launch {
            _isBusy.value = true
            if (!verified) {
                val nextAttempts = target.failedLoginAttempts + 1
                val shouldLock = nextAttempts >= RbacSecurityManager.MAX_FAILED_LOGIN_ATTEMPTS
                val updated = target.copy(
                    failedLoginAttempts = nextAttempts,
                    lockedUntilMillis = if (shouldLock) now + RbacSecurityManager.LOCKOUT_DURATION_MILLIS else 0L
                )
                repository.upsertRbacUser(currentUserId, updated, isNew = false)
                _isBusy.value = false
                if (shouldLock) {
                    _feedbackMessage.value = "Gagal login 5 kali berturut-turut. Akun dikunci selama 10 menit."
                    logSecurityEvent(cleanEmail, target.fullName, target.role, "ACCOUNT_LOCKED_10M", "5x gagal password", "LOCKED")
                } else {
                    val remaining = RbacSecurityManager.MAX_FAILED_LOGIN_ATTEMPTS - nextAttempts
                    _feedbackMessage.value = "Email atau password salah. Sisa percobaan: $remaining kali."
                    logSecurityEvent(cleanEmail, target.fullName, target.role, "LOGIN_FAILED", "Percobaan ke-$nextAttempts", "FAILED")
                }
                return@launch
            }

            val (jwtToken, jti) = RbacSecurityManager.issueSessionJwt(target, jwtSecretBytes, now)
            val loggedIn = target.copy(
                failedLoginAttempts = 0,
                lockedUntilMillis = 0L,
                activeSessionJti = jti,
                lastLoginAtMillis = now
            )
            repository.upsertRbacUser(currentUserId, loggedIn, isNew = false)
            _isBusy.value = false

            _activeRbacSession.value = ActiveRbacSession(
                accountId = loggedIn.id,
                email = loggedIn.email,
                fullName = loggedIn.fullName,
                role = loggedIn.roleEnum(),
                jwtToken = jwtToken,
                jti = jti,
                isGoogleOwnerFallback = false
            )
            _isRbacLoginGateOpen.value = false
            _activeTab.value = MainTab.DASHBOARD
            _feedbackMessage.value = "Login berhasil sebagai ${loggedIn.fullName} (${loggedIn.roleEnum().badgeLabel})."
            logSecurityEvent(loggedIn.email, loggedIn.fullName, loggedIn.role, "LOGIN_JWT", "Sesi JWT diterbitkan", "SUCCESS")
            onSuccess()
        }
    }

    fun registerRbacUser(
        fullName: String,
        email: String,
        rawPassword: String,
        requestedRole: UserRole = UserRole.VIEWER,
        createdByAdmin: Boolean = false,
        onSuccess: () -> Unit = {}
    ) {
        val cleanName = fullName.trim()
        val cleanEmail = email.trim().lowercase()
        if (cleanName.isBlank() || cleanEmail.isBlank() || !cleanEmail.contains("@")) {
            _feedbackMessage.value = "Nama lengkap dan format email yang valid wajib diisi."
            return
        }
        val complexity = RbacSecurityManager.validatePasswordComplexity(rawPassword)
        if (!complexity.isValid) {
            _feedbackMessage.value = complexity.errorMessage()
            return
        }
        if (createdByAdmin) {
            if (authorizeAction(RbacPermission.MANAGE_USERS, "ADMIN_CREATE_USER") == null) return
        }
        val effectiveRole = if (createdByAdmin) requestedRole else UserRole.VIEWER

        val existing = (rbacUsersState.value as? UiState.Success)?.data ?: emptyList()
        if (existing.any { it.email.equals(cleanEmail, ignoreCase = true) }) {
            _feedbackMessage.value = "Email $cleanEmail sudah terdaftar di sistem."
            return
        }

        val hashed = RbacSecurityManager.hashPassword(rawPassword)
        val newAccount = RbacUserAccount(
            userId = currentUserId,
            email = cleanEmail,
            fullName = cleanName,
            role = effectiveRole.label,
            passwordHash = hashed,
            isActive = true,
            isPrimaryOwner = false
        )

        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.upsertRbacUser(currentUserId, newAccount, isNew = true)
            _isBusy.value = false
            res.onSuccess {
                _feedbackMessage.value = if (createdByAdmin) {
                    "Akun ${cleanName} (${effectiveRole.badgeLabel}) berhasil dibuat."
                } else {
                    "Pendaftaran berhasil! Silakan masuk dengan email & password Anda."
                }
                logCurrentActorEvent(
                    action = if (createdByAdmin) "ADMIN_CREATE_USER" else "REGISTER_USER",
                    target = "$cleanEmail -> ${effectiveRole.label}"
                )
                onSuccess()
            }.onFailure { err ->
                _feedbackMessage.value = "Gagal mendaftarkan user: ${err.localizedMessage ?: "Kesalahan"}"
            }
        }
    }

    fun requestPasswordReset(
        email: String,
        onTokenIssued: (plainToken: String, targetEmail: String) -> Unit
    ) {
        val cleanEmail = email.trim().lowercase()
        val users = (rbacUsersState.value as? UiState.Success)?.data ?: emptyList()
        val target = users.firstOrNull { it.email.equals(cleanEmail, ignoreCase = true) }
        if (target == null) {
            _feedbackMessage.value = "Email tidak ditemukan pada sistem administrasi RT."
            return
        }
        val (plainToken, tokenHash) = RbacSecurityManager.generateResetToken()
        val expiresAt = System.currentTimeMillis() + RbacSecurityManager.RESET_TOKEN_TTL_MILLIS
        val updated = target.copy(
            resetTokenHash = tokenHash,
            resetTokenExpiresAtMillis = expiresAt
        )
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.upsertRbacUser(currentUserId, updated, isNew = false)
            _isBusy.value = false
            res.onSuccess {
                logSecurityEvent(cleanEmail, target.fullName, target.role, "REQUEST_RESET_PASSWORD", "Token 15 menit dikirim", "SUCCESS")
                onTokenIssued(plainToken, cleanEmail)
            }.onFailure { err ->
                _feedbackMessage.value = "Gagal membuat token reset: ${err.localizedMessage}"
            }
        }
    }

    fun completePasswordReset(
        email: String,
        candidateToken: String,
        newPassword: String,
        onSuccess: () -> Unit = {}
    ) {
        val cleanEmail = email.trim().lowercase()
        val users = (rbacUsersState.value as? UiState.Success)?.data ?: emptyList()
        val target = users.firstOrNull { it.email.equals(cleanEmail, ignoreCase = true) }
        if (target == null) {
            _feedbackMessage.value = "Akun dengan email tersebut tidak ditemukan."
            return
        }
        val verifyRes = RbacSecurityManager.verifyResetToken(target, candidateToken)
        if (verifyRes.isFailure) {
            _feedbackMessage.value = verifyRes.exceptionOrNull()?.message ?: "Token reset tidak valid."
            logSecurityEvent(cleanEmail, target.fullName, target.role, "RESET_PASSWORD_FAILED", _feedbackMessage.value.orEmpty(), "FAILED")
            return
        }
        val complexity = RbacSecurityManager.validatePasswordComplexity(newPassword)
        if (!complexity.isValid) {
            _feedbackMessage.value = complexity.errorMessage()
            return
        }

        val updated = target.copy(
            passwordHash = RbacSecurityManager.hashPassword(newPassword),
            resetTokenHash = "",
            resetTokenExpiresAtMillis = 0L,
            failedLoginAttempts = 0,
            lockedUntilMillis = 0L,
            activeSessionJti = ""
        )
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.upsertRbacUser(currentUserId, updated, isNew = false)
            _isBusy.value = false
            res.onSuccess {
                _feedbackMessage.value = "Password untuk $cleanEmail berhasil direset. Silakan login kembali."
                logSecurityEvent(cleanEmail, target.fullName, target.role, "RESET_PASSWORD_SUCCESS", "Password diperbarui via token", "SUCCESS")
                onSuccess()
            }.onFailure { err ->
                _feedbackMessage.value = "Gagal mereset password: ${err.localizedMessage}"
            }
        }
    }

    fun changeOwnPassword(
        oldPassword: String,
        newPassword: String,
        onSuccess: () -> Unit = {}
    ) {
        val session = _activeRbacSession.value
        val users = (rbacUsersState.value as? UiState.Success)?.data ?: emptyList()
        val target = users.firstOrNull {
            (session.accountId.isNotBlank() && it.id == session.accountId) ||
                it.email.equals(session.email, ignoreCase = true)
        }
        if (target == null) {
            _feedbackMessage.value = "Profil akun RBAC tidak ditemukan."
            return
        }
        if (target.passwordHash.isNotBlank() && !RbacSecurityManager.verifyPassword(oldPassword, target.passwordHash)) {
            _feedbackMessage.value = "Password lama tidak sesuai."
            logCurrentActorEvent("CHANGE_PASSWORD_FAILED", "Password lama salah", "FAILED")
            return
        }
        val complexity = RbacSecurityManager.validatePasswordComplexity(newPassword)
        if (!complexity.isValid) {
            _feedbackMessage.value = complexity.errorMessage()
            return
        }
        val updated = target.copy(
            passwordHash = RbacSecurityManager.hashPassword(newPassword),
            failedLoginAttempts = 0,
            lockedUntilMillis = 0L
        )
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.upsertRbacUser(currentUserId, updated, isNew = false)
            _isBusy.value = false
            res.onSuccess {
                _feedbackMessage.value = "Password akun ${target.email} berhasil diubah & dienkripsi."
                logCurrentActorEvent("CHANGE_PASSWORD", target.email)
                onSuccess()
            }.onFailure { err ->
                _feedbackMessage.value = "Gagal mengubah password: ${err.localizedMessage}"
            }
        }
    }

    fun updateRbacUserRole(targetAccount: RbacUserAccount, newRole: UserRole) {
        if (authorizeAction(RbacPermission.MANAGE_USERS, "CHANGE_USER_ROLE") == null) return
        if (targetAccount.isPrimaryOwner && newRole != UserRole.ADMIN) {
            _feedbackMessage.value = "Pemilik utama aplikasi harus tetap memiliki role Admin."
            return
        }
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.upsertRbacUser(currentUserId, targetAccount.copy(role = newRole.label), isNew = false)
            _isBusy.value = false
            res.onSuccess {
                _feedbackMessage.value = "Role ${targetAccount.fullName} diubah menjadi ${newRole.badgeLabel}."
                logCurrentActorEvent("CHANGE_USER_ROLE", "${targetAccount.email} -> ${newRole.label}")
            }.onFailure { err ->
                _feedbackMessage.value = "Gagal mengubah role: ${err.localizedMessage}"
            }
        }
    }

    fun toggleRbacUserActive(targetAccount: RbacUserAccount) {
        if (authorizeAction(RbacPermission.MANAGE_USERS, "TOGGLE_USER_ACTIVE") == null) return
        if (targetAccount.isPrimaryOwner) {
            _feedbackMessage.value = "Akun pemilik utama tidak dapat dinonaktifkan."
            return
        }
        val nextActive = !targetAccount.isActive
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.upsertRbacUser(
                currentUserId,
                targetAccount.copy(isActive = nextActive, activeSessionJti = if (nextActive) targetAccount.activeSessionJti else ""),
                isNew = false
            )
            _isBusy.value = false
            res.onSuccess {
                _feedbackMessage.value = if (nextActive) "Akun ${targetAccount.email} diaktifkan kembali." else "Akun ${targetAccount.email} dinonaktifkan."
                logCurrentActorEvent(if (nextActive) "ENABLE_USER" else "DISABLE_USER", targetAccount.email)
            }.onFailure { err ->
                _feedbackMessage.value = "Gagal memperbarui status user: ${err.localizedMessage}"
            }
        }
    }

    fun unlockRbacAccount(targetAccount: RbacUserAccount) {
        if (authorizeAction(RbacPermission.MANAGE_USERS, "UNLOCK_USER") == null) return
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.upsertRbacUser(
                currentUserId,
                targetAccount.copy(failedLoginAttempts = 0, lockedUntilMillis = 0L),
                isNew = false
            )
            _isBusy.value = false
            res.onSuccess {
                _feedbackMessage.value = "Kunci keamanan akun ${targetAccount.email} telah dibuka."
                logCurrentActorEvent("UNLOCK_USER", targetAccount.email)
            }.onFailure { err ->
                _feedbackMessage.value = "Gagal membuka kunci akun: ${err.localizedMessage}"
            }
        }
    }

    fun deleteRbacUser(targetAccount: RbacUserAccount, onDone: () -> Unit = {}) {
        if (authorizeAction(RbacPermission.MANAGE_USERS, "DELETE_USER") == null) return
        if (targetAccount.isPrimaryOwner || targetAccount.id == _activeRbacSession.value.accountId) {
            _feedbackMessage.value = "Tidak dapat menghapus akun pemilik utama atau akun yang sedang digunakan."
            return
        }
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.deleteRbacUser(currentUserId, targetAccount.id)
            _isBusy.value = false
            res.onSuccess {
                _feedbackMessage.value = "Akun pengguna ${targetAccount.email} telah dihapus."
                logCurrentActorEvent("DELETE_USER", targetAccount.email)
                onDone()
            }.onFailure { err ->
                _feedbackMessage.value = "Gagal menghapus akun: ${err.localizedMessage}"
            }
        }
    }

    fun logoutRbacSession() {
        val current = _activeRbacSession.value
        val users = (rbacUsersState.value as? UiState.Success)?.data ?: emptyList()
        val matched = users.firstOrNull { it.id == current.accountId }
        if (matched != null && matched.activeSessionJti.isNotBlank()) {
            viewModelScope.launch(Dispatchers.IO) {
                repository.upsertRbacUser(currentUserId, matched.copy(activeSessionJti = ""), isNew = false)
            }
        }
        logCurrentActorEvent("LOGOUT_JWT", current.email)
        _activeRbacSession.value = current.copy(jwtToken = "", jti = "")
        _isRbacLoginGateOpen.value = true
        _feedbackMessage.value = "Sesi JWT diakhiri. Silakan login kembali."
    }

    fun switchToGoogleOwnerSession() {
        val users = (rbacUsersState.value as? UiState.Success)?.data ?: emptyList()
        val ownerAcc = users.firstOrNull { it.isPrimaryOwner }
        val base = ownerAcc ?: RbacUserAccount(
            id = "owner_admin",
            userId = currentUserId,
            email = ownerEmail.trim().lowercase().ifBlank { "admin@rt02rw08.id" },
            fullName = "Ketua / Admin RT 02",
            role = UserRole.ADMIN.label,
            isActive = true,
            isPrimaryOwner = true
        )
        val (token, jti) = RbacSecurityManager.issueSessionJwt(base, jwtSecretBytes)
        _activeRbacSession.value = ActiveRbacSession(
            accountId = base.id,
            email = base.email,
            fullName = base.fullName,
            role = UserRole.ADMIN,
            jwtToken = token,
            jti = jti,
            isGoogleOwnerFallback = true
        )
        _isRbacLoginGateOpen.value = false
        _feedbackMessage.value = "Masuk sebagai Pemilik Utama (Admin RT 02)."
        logCurrentActorEvent("LOGIN_GOOGLE_OWNER", base.email)
    }

    fun saveComplaint(complaint: CitizenComplaint, onDone: () -> Unit = {}) {
        val isNew = complaint.id.isBlank()
        val perm = if (isNew) RbacPermission.SUBMIT_COMPLAINT else RbacPermission.EDIT_DATA
        val claims = authorizeAction(perm, "SAVE_COMPLAINT") ?: return
        val prepared = if (isNew) {
            complaint.copy(
                reporterName = complaint.reporterName.ifBlank { claims.fullName },
                reporterEmail = complaint.reporterEmail.ifBlank { claims.email },
                status = ComplaintStatus.MENUNGGU.label
            )
        } else {
            complaint
        }
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.saveComplaint(currentUserId, prepared)
            _isBusy.value = false
            res.onSuccess {
                _feedbackMessage.value = if (isNew) {
                    "Pengaduan warga terkirim & dapat dipantau statusnya."
                } else {
                    "Status / tanggapan pengaduan warga diperbarui."
                }
                logCurrentActorEvent(if (isNew) "SUBMIT_PENGADUAN" else "UPDATE_PENGADUAN", prepared.judul)
                onDone()
            }.onFailure { err ->
                _feedbackMessage.value = "Gagal menyimpan pengaduan: ${err.localizedMessage}"
            }
        }
    }

    fun deleteComplaint(complaintId: String, onDone: () -> Unit = {}) {
        if (authorizeAction(RbacPermission.DELETE_DATA, "DELETE_COMPLAINT") == null) return
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.deleteComplaint(currentUserId, complaintId)
            _isBusy.value = false
            res.onSuccess {
                _feedbackMessage.value = "Pengaduan telah dihapus."
                logCurrentActorEvent("DELETE_PENGADUAN", complaintId)
                onDone()
            }.onFailure { err ->
                _feedbackMessage.value = "Gagal menghapus pengaduan: ${err.localizedMessage}"
            }
        }
    }

    fun toggleAgendaRsvp(announcement: Announcement) {
        val claims = authorizeAction(RbacPermission.JOIN_AGENDA, "JOIN_AGENDA") ?: return
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.toggleAgendaRsvp(
                userId = currentUserId,
                announcementId = announcement.id,
                participantEmail = claims.email,
                participantName = claims.fullName
            )
            _isBusy.value = false
            res.onSuccess { joined ->
                _feedbackMessage.value = if (joined) {
                    "Anda terdaftar mengikuti agenda \"${announcement.judul}\"."
                } else {
                    "Partisipasi pada agenda \"${announcement.judul}\" dibatalkan."
                }
                logCurrentActorEvent(if (joined) "JOIN_AGENDA" else "LEAVE_AGENDA", announcement.judul)
            }.onFailure { err ->
                _feedbackMessage.value = "Gagal memproses keikutsertaan agenda: ${err.localizedMessage}"
            }
        }
    }

    private companion object {
        const val TAG = "WargaViewModel"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
