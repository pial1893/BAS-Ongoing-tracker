package com.aegis.baswip.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aegis.baswip.model.Formatters
import com.aegis.baswip.model.GroupSummary
import com.aegis.baswip.model.MoneyUnit
import com.aegis.baswip.model.Project
import com.aegis.baswip.ui.BasUiState
import com.aegis.baswip.ui.theme.*
import kotlin.math.max

@Composable
fun DashboardScreen(
    state: BasUiState,
    onSelectUnit: (MoneyUnit) -> Unit,
    onOpenSettings: () -> Unit,
    onJumpToStatus: (String) -> Unit
) {
    val list = state.filteredProjects
    val stats = Formatters.computeStats(list)
    val unit = state.unit

    if (state.projects.isEmpty() && state.scriptUrl.isBlank()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Card(
                colors = CardDefaults.cardColors(containerColor = Color.White),
                shape = RoundedCornerShape(14.dp)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        "Connect Your Google Sheet",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = BrandMaroon
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "Deploy WIP Dashboard Code.gs as an Apps Script Web App and paste its URL in Settings to load live data from ALL Project Raw.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = InkMuted
                    )
                    Spacer(Modifier.height(16.dp))
                    Button(
                        onClick = onOpenSettings,
                        colors = ButtonDefaults.buttonColors(containerColor = BrandMaroon)
                    ) {
                        Text("Open Settings")
                    }
                }
            }
        }
        return
    }

    val statusOrder = listOf("In progress", "Ongoing", "On Hold", "Completed", "Pending Setup")
    val statusGroups = groupSummaries(list) { it.status }
        .sortedBy { g -> statusOrder.indexOf(g.name).let { if (it < 0) 99 else it } }
    val categoryGroups = groupSummaries(list) { it.cat }.sortedByDescending { it.stats.totalPo }
    val engineerGroups = groupSummaries(list) { it.incharge }.sortedByDescending { it.stats.totalPo }
    val salesGroups = groupSummaries(list) { it.sales }.sortedByDescending { it.stats.totalPo }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        "${stats.count} project${if (stats.count == 1) "" else "s"}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = InkDark
                    )
                    val syncNote = buildString {
                        append(state.sheetName)
                        if (state.updatedAt.isNotBlank()) append(" • ${state.updatedAt}")
                        if (state.isFromCache) append(" (cached)")
                    }
                    Text(syncNote, style = MaterialTheme.typography.bodySmall, color = InkMuted)
                }
                UnitToggleRow(selected = unit, onSelect = onSelectUnit)
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    KpiCard(
                        title = "Total PO (${unit.label})",
                        value = Formatters.money(stats.totalPo, unit),
                        sub = "${stats.pricedCount} priced projects",
                        accent = BrandMaroon,
                        modifier = Modifier.weight(1f)
                    )
                    KpiCard(
                        title = "Total Billed (${unit.label})",
                        value = Formatters.money(stats.totalBilled, unit),
                        sub = "${stats.billedCount} billed (${Formatters.pct(stats.billingPct)})",
                        accent = TealCost,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    KpiCard(
                        title = "Remaining (${unit.label})",
                        value = Formatters.money(stats.remaining, unit),
                        sub = "Unbilled exposure",
                        accent = GoldHold,
                        modifier = Modifier.weight(1f)
                    )
                    KpiCard(
                        title = "Avg WIP %",
                        value = Formatters.pct(stats.avgWipPct),
                        sub = "${list.count { it.status == "On Hold" }} On Hold",
                        accent = GoodGreen,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        item {
            SectionCard(
                title = "Project Status & Financial Exposure",
                subtitle = "Tap any status row to filter Projects tab"
            ) {
                val maxPo = max(1.0, statusGroups.maxOfOrNull { it.stats.totalPo } ?: 1.0)
                statusGroups.forEach { g ->
                    DualBarRow(
                        label = "${g.name} (${g.stats.count})",
                        primaryVal = g.stats.totalPo,
                        secondaryVal = g.stats.totalBilled,
                        maxVal = maxPo,
                        rightText = "${Formatters.money(g.stats.totalPo, unit)} • ${Formatters.pct(g.stats.billingPct)}",
                        primaryColor = statusColor(g.name),
                        secondaryColor = TealCost,
                        onClick = { onJumpToStatus(g.name) }
                    )
                }
            }
        }

        item {
            SectionCard(title = "Portfolio by Category", subtitle = "PO value & project count") {
                val maxPo = max(1.0, categoryGroups.maxOfOrNull { it.stats.totalPo } ?: 1.0)
                categoryGroups.forEachIndexed { idx, g ->
                    val share = if (stats.totalPo > 0) g.stats.totalPo / stats.totalPo else 0.0
                    SingleBarRow(
                        label = "${g.name} (${g.stats.count})",
                        value = g.stats.totalPo,
                        maxVal = maxPo,
                        rightText = "${Formatters.money(g.stats.totalPo, unit)} (${Formatters.pct(share)})",
                        color = seriesColor(idx)
                    )
                }
            }
        }

        item {
            SectionCard(title = "Engineering Workload (Incharge)", subtitle = "Managed PO • Avg WIP %") {
                val maxPo = max(1.0, engineerGroups.maxOfOrNull { it.stats.totalPo } ?: 1.0)
                engineerGroups.forEach { g ->
                    DualBarRow(
                        label = "${g.name} (${g.stats.count})",
                        primaryVal = g.stats.totalPo,
                        secondaryVal = g.stats.totalBilled,
                        maxVal = maxPo,
                        rightText = "${Formatters.money(g.stats.totalPo, unit)} • WIP ${Formatters.pct(g.stats.avgWipPct)}",
                        primaryColor = BrandMaroon,
                        secondaryColor = TealCost
                    )
                }
            }
        }

        item {
            SectionCard(title = "Sales Person Pipeline", subtitle = "PO Value vs Total Billed") {
                val maxPo = max(1.0, salesGroups.maxOfOrNull { it.stats.totalPo } ?: 1.0)
                salesGroups.forEach { g ->
                    DualBarRow(
                        label = "${g.name} (${g.stats.count})",
                        primaryVal = g.stats.totalPo,
                        secondaryVal = g.stats.totalBilled,
                        maxVal = maxPo,
                        rightText = "${Formatters.money(g.stats.totalPo, unit)} (${Formatters.pct(g.stats.billingPct)})",
                        primaryColor = BrandMaroon,
                        secondaryColor = TealCost
                    )
                }
            }
        }
    }
}

@Composable
private fun UnitToggleRow(selected: MoneyUnit, onSelect: (MoneyUnit) -> Unit) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(Color.White)
            .padding(2.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        MoneyUnit.entries.forEach { u ->
            val isOn = u == selected
            Surface(
                onClick = { onSelect(u) },
                shape = RoundedCornerShape(6.dp),
                color = if (isOn) BrandMaroon else Color.Transparent
            ) {
                Text(
                    text = u.label,
                    color = if (isOn) Color.White else InkMuted,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                )
            }
        }
    }
}

@Composable
private fun KpiCard(
    title: String,
    value: String,
    sub: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = Color.White),
        shape = RoundedCornerShape(10.dp)
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.dp)
                    .background(accent)
            )
            Column(modifier = Modifier.padding(12.dp)) {
                Text(
                    text = title.uppercase(),
                    fontSize = 10.sp,
                    color = InkMuted,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = value,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = InkDark,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = sub,
                    fontSize = 11.sp,
                    color = InkMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun SectionCard(
    title: String,
    subtitle: String,
    content: @Composable ColumnScope.() -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = Color.White),
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(title, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = BrandMaroon)
            Text(subtitle, fontSize = 11.5.sp, color = InkMuted)
            Spacer(Modifier.height(10.dp))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp), content = content)
        }
    }
}

@Composable
private fun SingleBarRow(
    label: String,
    value: Double,
    maxVal: Double,
    rightText: String,
    color: Color
) {
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, fontSize = 12.5.sp, color = InkDark, fontWeight = FontWeight.Medium)
            Text(rightText, fontSize = 12.sp, color = InkMuted)
        }
        val frac = (value / maxVal).toFloat().coerceIn(0f, 1f)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(RoseSoft)
        ) {
            if (frac > 0f) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(frac)
                        .fillMaxHeight()
                        .background(color)
                )
            }
        }
    }
}

@Composable
private fun DualBarRow(
    label: String,
    primaryVal: Double,
    secondaryVal: Double,
    maxVal: Double,
    rightText: String,
    primaryColor: Color,
    secondaryColor: Color,
    onClick: (() -> Unit)? = null
) {
    val content: @Composable () -> Unit = {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 2.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(
                    label,
                    fontSize = 12.5.sp,
                    color = InkDark,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.width(8.dp))
                Text(rightText, fontSize = 11.5.sp, color = InkMuted)
            }
            val pFrac = (primaryVal / maxVal).toFloat().coerceIn(0f, 1f)
            val sFrac = (secondaryVal / maxVal).toFloat().coerceIn(0f, 1f)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(RoseSoft)
            ) {
                if (pFrac > 0f) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(pFrac)
                            .fillMaxHeight()
                            .background(primaryColor)
                    )
                }
                if (sFrac > 0f) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(sFrac)
                            .fillMaxHeight()
                            .background(secondaryColor)
                    )
                }
            }
        }
    }
    if (onClick != null) {
        Surface(onClick = onClick, color = Color.Transparent) { content() }
    } else {
        content()
    }
}

private fun groupSummaries(list: List<Project>, keySelector: (Project) -> String): List<GroupSummary> {
    return list.groupBy(keySelector).map { (k, items) ->
        GroupSummary(name = k, stats = Formatters.computeStats(items))
    }
}

fun statusColor(status: String): Color = when (status) {
    "In progress" -> BrandMaroon
    "Ongoing"     -> TealCost
    "On Hold"     -> GoldHold
    "Completed"   -> GoodGreen
    else          -> InkMuted
}

private fun seriesColor(idx: Int): Color = when (idx % 5) {
    0 -> BrandMaroon
    1 -> TealCost
    2 -> GoldHold
    3 -> GoodGreen
    else -> Color(0xFF6B5B95)
}
