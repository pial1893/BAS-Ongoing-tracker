package com.aegis.baswip.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.aegis.baswip.data.AppsScriptClient
import com.aegis.baswip.data.LocalStore
import com.aegis.baswip.model.MoneyUnit
import com.aegis.baswip.model.Project
import com.aegis.baswip.model.UpdateRequest
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class BasUiState(
    val projects: List<Project> = emptyList(),
    val sheetName: String = "ALL Project Raw",
    val updatedAt: String = "",
    val scriptUrl: String = "",
    val editPin: String = "",
    val unit: MoneyUnit = MoneyUnit.BDT,
    val selectedStatus: String = "",
    val selectedCategory: String = "",
    val selectedIncharge: String = "",
    val selectedSales: String = "",
    val searchQuery: String = "",
    val isLoading: Boolean = false,
    val isSaving: Boolean = false,
    val isFromCache: Boolean = false,
    val errorMsg: String? = null,
    val bannerMsg: String? = null
) {
    val filteredProjects: List<Project>
        get() {
            val q = searchQuery.trim().lowercase()
            return projects.filter { p ->
                (selectedStatus.isEmpty() || p.status == selectedStatus) &&
                    (selectedCategory.isEmpty() || p.cat == selectedCategory) &&
                    (selectedIncharge.isEmpty() || p.incharge == selectedIncharge) &&
                    (selectedSales.isEmpty() || p.sales == selectedSales) &&
                    (q.isEmpty() || listOf(
                        p.client, p.projNo, p.billProj, p.poNo,
                        p.sales, p.incharge, p.cat, p.sub, p.status, p.remarks
                    ).any { it.lowercase().contains(q) })
            }
        }
}

class BasViewModel(application: Application) : AndroidViewModel(application) {
    private val store = LocalStore(application)
    private val _ui = MutableStateFlow(
        BasUiState(
            scriptUrl = store.scriptUrl,
            editPin = store.editPin
        )
    )
    val ui: StateFlow<BasUiState> = _ui.asStateFlow()

    init {
        store.loadCache()?.let { cached ->
            _ui.update {
                it.copy(
                    projects = cached.projects,
                    sheetName = cached.sheetName,
                    updatedAt = cached.updatedAt,
                    isFromCache = true
                )
            }
        }
        if (store.scriptUrl.isNotBlank()) {
            refresh()
        }
    }

    fun refresh() {
        val url = _ui.value.scriptUrl
        if (url.isBlank()) {
            _ui.update { it.copy(errorMsg = "Set your Google Apps Script Web App URL in Settings first.") }
            return
        }
        viewModelScope.launch {
            _ui.update { it.copy(isLoading = true, errorMsg = null, bannerMsg = null) }
            try {
                val res = AppsScriptClient.fetchProjects(url)
                store.saveCache(res)
                _ui.update {
                    it.copy(
                        projects = res.projects,
                        sheetName = res.sheetName,
                        updatedAt = res.updatedAt,
                        isLoading = false,
                        isFromCache = false,
                        errorMsg = null
                    )
                }
            } catch (e: Exception) {
                _ui.update {
                    it.copy(
                        isLoading = false,
                        errorMsg = e.message ?: "Failed to sync with Google Sheet."
                    )
                }
            }
        }
    }

    fun saveSettingsAndSync(url: String, pin: String) {
        store.scriptUrl = url
        store.editPin = pin
        _ui.update { it.copy(scriptUrl = url.trim(), editPin = pin.trim()) }
        refresh()
    }

    fun setUnit(unit: MoneyUnit) = _ui.update { it.copy(unit = unit) }
    fun setStatusFilter(v: String) = _ui.update { it.copy(selectedStatus = v) }
    fun setCategoryFilter(v: String) = _ui.update { it.copy(selectedCategory = v) }
    fun setInchargeFilter(v: String) = _ui.update { it.copy(selectedIncharge = v) }
    fun setSalesFilter(v: String) = _ui.update { it.copy(selectedSales = v) }
    fun setSearch(v: String) = _ui.update { it.copy(searchQuery = v) }
    fun resetFilters() = _ui.update {
        it.copy(selectedStatus = "", selectedCategory = "", selectedIncharge = "", selectedSales = "", searchQuery = "")
    }
    fun clearMessages() = _ui.update { it.copy(errorMsg = null, bannerMsg = null) }

    fun updateProject(
        project: Project,
        newStatus: String,
        newWip: String,
        newRemarks: String,
        onDone: () -> Unit
    ) {
        val url = _ui.value.scriptUrl
        if (url.isBlank()) {
            _ui.update { it.copy(errorMsg = "Set your Apps Script Web App URL in Settings first.") }
            return
        }
        viewModelScope.launch {
            _ui.update { it.copy(isSaving = true, errorMsg = null, bannerMsg = null) }
            try {
                val (updated, updatedAt) = AppsScriptClient.updateProject(
                    url,
                    UpdateRequest(
                        rowIndex = project.rowIndex,
                        projNo = project.projNo,
                        status = newStatus,
                        wip = newWip,
                        remarks = newRemarks,
                        pin = _ui.value.editPin
                    )
                )
                if (updated != null) {
                    store.updateCachedProject(updated, updatedAt)
                    _ui.update { st ->
                        st.copy(
                            projects = st.projects.map { if (it.rowIndex == updated.rowIndex) updated else it },
                            updatedAt = updatedAt.ifBlank { st.updatedAt },
                            isSaving = false,
                            bannerMsg = "Updated ${updated.client} in Google Sheet."
                        )
                    }
                    onDone()
                } else {
                    _ui.update { it.copy(isSaving = false, bannerMsg = "Saved! Refreshing...") }
                    onDone()
                    refresh()
                }
            } catch (e: Exception) {
                _ui.update {
                    it.copy(
                        isSaving = false,
                        errorMsg = e.message ?: "Could not save changes to Google Sheet."
                    )
                }
            }
        }
    }
}
