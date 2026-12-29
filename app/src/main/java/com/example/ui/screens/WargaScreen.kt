package com.example.ui.screens

import androidx.compose.runtime.Composable
import com.example.data.model.Household
import com.example.data.model.JenisKelamin
import com.example.data.model.Resident
import com.example.data.model.StatusTinggal
import com.example.data.model.UiState
import com.example.ui.viewmodel.FilterState

/**
 * Legacy wrapper delegating to CitizenListScreen so callers using a pre-filtered list
 * share the exact same LazyColumn UI, search bar, and card/table layouts.
 */
@Composable
fun WargaScreen(
    residents: List<Resident>,
    households: List<Household>,
    filter: FilterState,
    maskSensitive: Boolean,
    onSearchChange: (String) -> Unit,
    onStatusTinggalToggle: (StatusTinggal) -> Unit,
    onJenisKelaminToggle: (JenisKelamin) -> Unit,
    onClearFilters: () -> Unit,
    onToggleMask: () -> Unit,
    onAddResident: () -> Unit,
    onViewResident: (Resident) -> Unit,
    onEditResident: (Resident) -> Unit,
    onDeleteResident: (Resident) -> Unit
) {
    CitizenListScreen(
        residentsState = UiState.Success(residents),
        households = households,
        filter = filter,
        maskSensitive = maskSensitive,
        onRetry = {},
        onSearchChange = onSearchChange,
        onStatusTinggalToggle = onStatusTinggalToggle,
        onJenisKelaminToggle = onJenisKelaminToggle,
        onClearFilters = onClearFilters,
        onToggleMask = onToggleMask,
        onAddResident = onAddResident,
        onViewResident = onViewResident,
        onEditResident = onEditResident,
        onDeleteResident = onDeleteResident
    )
}
