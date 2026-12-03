package com.aegis.baswip.model

import java.text.NumberFormat
import java.util.Locale
import kotlin.math.roundToInt

enum class MoneyUnit(val label: String) {
    BDT("BDT"),
    LAKH("Lakh"),
    CRORE("Cr")
}

data class Project(
    val rowIndex: Int,
    val sl: Int,
    val client: String,
    val billProj: String,
    val projNo: String,
    val projName: String,
    val poNo: String,
    val sales: String,
    val incharge: String,
    val cat: String,
    val sub: String,
    val poBdt: Double,
    val billed: Double,
    val remaining: Double,
    val billCount: Int,
    val billMonth: String,
    val billNo: String,
    val billPct: Double,
    val wipPct: Double?,
    val wipLabel: String,
    val startDate: String?,
    val endDate: String?,
    val status: String,
    val remarks: String
)

data class ProjectResponse(
    val projects: List<Project>,
    val sheetName: String,
    val updatedAt: String,
    val pinRequired: Boolean
)

data class UpdateRequest(
    val rowIndex: Int,
    val projNo: String,
    val status: String,
    val wip: String,
    val remarks: String,
    val pin: String
)

data class PortfolioStats(
    val count: Int,
    val pricedCount: Int,
    val billedCount: Int,
    val totalPo: Double,
    val totalBilled: Double,
    val remaining: Double,
    val billingPct: Double,
    val avgWipPct: Double?
)

data class GroupSummary(
    val name: String,
    val stats: PortfolioStats
)

object Formatters {
    private val commaFmt = NumberFormat.getNumberInstance(Locale.US).apply {
        maximumFractionDigits = 0
    }

    fun money(amount: Double, unit: MoneyUnit): String {
        if (amount == 0.0) return "-"
        return when (unit) {
            MoneyUnit.BDT -> commaFmt.format(amount.roundToInt())
            MoneyUnit.LAKH -> {
                val lk = amount / 100_000.0
                if (kotlin.math.abs(lk) >= 0.01) String.format(Locale.US, "%.2f L", lk)
                else String.format(Locale.US, "%.4f L", lk)
            }
            MoneyUnit.CRORE -> {
                val cr = amount / 10_000_000.0
                if (kotlin.math.abs(cr) >= 0.01) String.format(Locale.US, "%.2f Cr", cr)
                else String.format(Locale.US, "%.4f Cr", cr)
            }
        }
    }

    fun pct(ratio: Double?): String {
        if (ratio == null) return "-"
        return String.format(Locale.US, "%.1f%%", ratio * 100.0)
    }

    fun computeStats(list: List<Project>): PortfolioStats {
        val totalPo = list.sumOf { it.poBdt }
        val totalBilled = list.sumOf { it.billed }
        val remaining = totalPo - totalBilled
        val wips = list.mapNotNull { it.wipPct }
        return PortfolioStats(
            count = list.size,
            pricedCount = list.count { it.poBdt > 0.0 },
            billedCount = list.count { it.billed > 0.0 },
            totalPo = totalPo,
            totalBilled = totalBilled,
            remaining = remaining,
            billingPct = if (totalPo > 0.0) totalBilled / totalPo else 0.0,
            avgWipPct = if (wips.isNotEmpty()) wips.average() else null
        )
    }
}
