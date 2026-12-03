package com.aegis.baswip.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aegis.baswip.model.Formatters
import com.aegis.baswip.model.MoneyUnit
import com.aegis.baswip.model.Project
import com.aegis.baswip.ui.BasUiState
import com.aegis.baswip.ui.theme.*
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProjectsScreen(
    state: BasUiState,
    onSearch: (String) -> Unit,
    onStatusFilter: (String) -> Unit,
    onCategoryFilter: (String) -> Unit,
    onInchargeFilter: (String) -> Unit,
    onSalesFilter: (String) -> Unit,
    onResetFilters: () -> Unit,
    onUpdateProject: (Project, String, String, String, () -> Unit) -> Unit
) {
    var editing by remember { mutableStateOf<Project?>(null) }

    val statuses = remember(state.projects) { state.projects.map { it.status }.distinct().sorted() }
    val categories = remember(state.projects) { state.projects.map { it.cat }.distinct().sorted() }
    val incharges = remember(state.projects) { state.projects.map { it.incharge }.distinct().sorted() }
    val salesList = remember(state.projects) { state.projects.map { it.sales }.distinct().sorted() }

    val filtered = state.filteredProjects

    Column(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(RoseBg)
                .padding(horizontal = 14.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = state.searchQuery,
                onValueChange = onSearch,
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("Search client, project no., PO, remarks...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                trailingIcon = {
                    if (state.searchQuery.isNotEmpty()) {
                        IconButton(onClick = { onSearch("") }) {
                            Icon(Icons.Default.Close, contentDescription = "Clear")
                        }
                    }
                },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = Color.White,
                    unfocusedContainerColor = Color.White
                )
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                DropdownFilterChip(
                    label = state.selectedStatus.ifEmpty { "Status" },
                    selected = state.selectedStatus.isNotEmpty(),
                    options = listOf("") + statuses,
                    optionLabel = { it.ifEmpty { "All Statuses" } },
                    onSelect = onStatusFilter
                )
                DropdownFilterChip(
                    label = state.selectedCategory.ifEmpty { "Category" },
                    selected = state.selectedCategory.isNotEmpty(),
                    options = listOf("") + categories,
                    optionLabel = { it.ifEmpty { "All Categories" } },
                    onSelect = onCategoryFilter
                )
                DropdownFilterChip(
                    label = state.selectedIncharge.ifEmpty { "Incharge" },
                    selected = state.selectedIncharge.isNotEmpty(),
                    options = listOf("") + incharges,
                    optionLabel = { it.ifEmpty { "All Incharge" } },
                    onSelect = onInchargeFilter
                )
                DropdownFilterChip(
                    label = state.selectedSales.ifEmpty { "Sales" },
                    selected = state.selectedSales.isNotEmpty(),
                    options = listOf("") + salesList,
                    optionLabel = { it.ifEmpty { "All Sales" } },
                    onSelect = onSalesFilter
                )
                if (state.selectedStatus.isNotEmpty() || state.selectedCategory.isNotEmpty() ||
                    state.selectedIncharge.isNotEmpty() || state.selectedSales.isNotEmpty() ||
                    state.searchQuery.isNotEmpty()
                ) {
                    TextButton(onClick = onResetFilters) {
                        Text("Reset", color = BrandMaroon, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Text(
                    "Showing ${filtered.size} of ${state.projects.size} projects",
                    fontSize = 12.sp,
                    color = InkMuted
                )
            }
            items(filtered, key = { "${it.rowIndex}_${it.projNo}" }) { p ->
                ProjectCard(
                    project = p,
                    unit = state.unit,
                    onEdit = { editing = p }
                )
            }
        }
    }

    editing?.let { target ->
        UpdateProjectSheet(
            project = target,
            isSaving = state.isSaving,
            onDismiss = { if (!state.isSaving) editing = null },
            onSave = { newStatus, newWip, newRemarks ->
                onUpdateProject(target, newStatus, newWip, newRemarks) {
                    editing = null
                }
            }
        )
    }
}

@Composable
private fun DropdownFilterChip(
    label: String,
    selected: Boolean,
    options: List<String>,
    optionLabel: (String) -> String,
    onSelect: (String) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        FilterChip(
            selected = selected,
            onClick = { expanded = true },
            label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
            colors = FilterChipDefaults.filterChipColors(
                selectedContainerColor = RoseTint,
                selectedLabelColor = BrandDark
            )
        )
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            options.forEach { opt ->
                DropdownMenuItem(
                    text = { Text(optionLabel(opt)) },
                    onClick = {
                        expanded = false
                        onSelect(opt)
                    }
                )
            }
        }
    }
}

@Composable
private fun ProjectCard(
    project: Project,
    unit: MoneyUnit,
    onEdit: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = Color.White),
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        project.client,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.5.sp,
                        color = InkDark
                    )
                    val subTitle = listOfNotNull(
                        project.projNo.ifBlank { null },
                        project.cat.ifBlank { null },
                        project.sub.ifBlank { null }
                    ).joinToString(" • ")
                    if (subTitle.isNotBlank()) {
                        Text(subTitle, fontSize = 12.sp, color = InkMuted)
                    }
                }
                Spacer(Modifier.width(8.dp))
                val pillColor = statusColor(project.status)
                Surface(
                    color = pillColor.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(50)
                ) {
                    Text(
                        project.status,
                        color = pillColor,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Sales: ${project.sales}", fontSize = 12.sp, color = InkMuted)
                Text("Incharge: ${project.incharge}", fontSize = 12.sp, color = InkMuted)
            }

            HorizontalDivider(color = RoseSoft)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                MetricCol("PO (${unit.label})", Formatters.money(project.poBdt, unit))
                MetricCol("Billed", Formatters.money(project.billed, unit))
                MetricCol("Remaining", Formatters.money(project.remaining, unit))
                MetricCol("WIP", project.wipLabel)
            }

            if (project.poBdt > 0.0) {
                val frac = project.billPct.toFloat().coerceIn(0f, 1f)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(RoseSoft)
                    ) {
                        if (frac > 0f) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(frac)
                                    .fillMaxHeight()
                                    .background(TealCost)
                            )
                        }
                    }
                    Text(
                        "Billed ${Formatters.pct(project.billPct)}",
                        fontSize = 11.sp,
                        color = TealCost,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            if (project.remarks.isNotBlank() || project.endDate != null) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(6.dp))
                        .background(RoseBg)
                        .padding(8.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    if (project.endDate != null) {
                        Text("End Date: ${project.endDate}", fontSize = 11.5.sp, color = InkMuted)
                    }
                    if (project.remarks.isNotBlank()) {
                        Text(project.remarks, fontSize = 12.sp, color = InkDark)
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    if (project.poNo.isNotBlank()) "PO: ${project.poNo}" else "Sl #${project.sl}",
                    fontSize = 11.5.sp,
                    color = InkMuted,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                OutlinedButton(
                    onClick = onEdit,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                ) {
                    Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(5.dp))
                    Text("Update", fontSize = 12.5.sp)
                }
            }
        }
    }
}

@Composable
private fun MetricCol(label: String, value: String) {
    Column {
        Text(label, fontSize = 10.5.sp, color = InkMuted)
        Text(value, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = InkDark)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun UpdateProjectSheet(
    project: Project,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onSave: (String, String, String) -> Unit
) {
    val statusOptions = listOf("In progress", "Ongoing", "On Hold", "Completed", "Pending Setup")
    var status by remember(project) { mutableStateOf(project.status) }
    var wipText by remember(project) {
        mutableStateOf(if (project.wipLabel == "-") "" else project.wipLabel)
    }
    var sliderVal by remember(project) {
        mutableFloatStateOf(((project.wipPct ?: 0.0) * 100.0).toFloat().coerceIn(0f, 100f))
    }
    var remarks by remember(project) { mutableStateOf(project.remarks) }

    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = Color.White) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                project.client,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = BrandMaroon
            )
            Text(
                "${project.projNo.ifBlank { "Sl #${project.sl}" }} • ${project.incharge}",
                style = MaterialTheme.typography.bodySmall,
                color = InkMuted
            )

            Text("Current Status", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                statusOptions.forEach { st ->
                    FilterChip(
                        selected = status == st,
                        onClick = { status = st },
                        label = { Text(st) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = BrandMaroon,
                            selectedLabelColor = Color.White
                        )
                    )
                }
            }

            Text("Work in Progress %", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
            Slider(
                value = sliderVal,
                onValueChange = { v ->
                    val rounded = (v / 5f).roundToInt() * 5
                    sliderVal = rounded.toFloat()
                    wipText = "$rounded%"
                },
                valueRange = 0f..100f,
                colors = SliderDefaults.colors(
                    thumbColor = BrandMaroon,
                    activeTrackColor = BrandMaroon
                )
            )
            OutlinedTextField(
                value = wipText,
                onValueChange = { wipText = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("WIP % (e.g. 85% or custom note)") },
                singleLine = true
            )

            OutlinedTextField(
                value = remarks,
                onValueChange = { remarks = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Remarks") },
                minLines = 3,
                maxLines = 5
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    enabled = !isSaving,
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Cancel")
                }
                Button(
                    onClick = { onSave(status, wipText, remarks) },
                    enabled = !isSaving,
                    colors = ButtonDefaults.buttonColors(containerColor = BrandMaroon),
                    modifier = Modifier.weight(1f)
                ) {
                    if (isSaving) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            color = Color.White,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Text("Save to Sheet")
                    }
                }
            }
        }
    }
}
