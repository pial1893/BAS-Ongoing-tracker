package com.aegis.baswip.data

import android.content.Context
import com.aegis.baswip.BuildConfig
import com.aegis.baswip.model.Project
import com.aegis.baswip.model.ProjectResponse
import org.json.JSONArray
import org.json.JSONObject

class LocalStore(context: Context) {
    private val prefs = context.getSharedPreferences("bas_wip_prefs", Context.MODE_PRIVATE)

    var scriptUrl: String
        get() = prefs.getString("script_url", BuildConfig.DEFAULT_SCRIPT_URL) ?: BuildConfig.DEFAULT_SCRIPT_URL
        set(value) = prefs.edit().putString("script_url", value.trim()).apply()

    var editPin: String
        get() = prefs.getString("edit_pin", "") ?: ""
        set(value) = prefs.edit().putString("edit_pin", value.trim()).apply()

    fun saveCache(res: ProjectResponse) {
        val arr = JSONArray()
        res.projects.forEach { p ->
            arr.put(JSONObject().apply {
                put("rowIndex", p.rowIndex)
                put("sl", p.sl)
                put("client", p.client)
                put("billProj", p.billProj)
                put("projNo", p.projNo)
                put("projName", p.projName)
                put("poNo", p.poNo)
                put("sales", p.sales)
                put("incharge", p.incharge)
                put("cat", p.cat)
                put("sub", p.sub)
                put("poBdt", p.poBdt)
                put("billed", p.billed)
                put("remaining", p.remaining)
                put("billCount", p.billCount)
                put("billMonth", p.billMonth)
                put("billNo", p.billNo)
                put("billPct", p.billPct)
                if (p.wipPct != null) put("wipPct", p.wipPct) else put("wipPct", JSONObject.NULL)
                put("wipLabel", p.wipLabel)
                put("startDate", p.startDate ?: "")
                put("endDate", p.endDate ?: "")
                put("status", p.status)
                put("remarks", p.remarks)
            })
        }
        val root = JSONObject().apply {
            put("projects", arr)
            put("sheetName", res.sheetName)
            put("updatedAt", res.updatedAt)
            put("pinRequired", res.pinRequired)
        }
        prefs.edit().putString("cached_payload", root.toString()).apply()
    }

    fun loadCache(): ProjectResponse? {
        val raw = prefs.getString("cached_payload", null) ?: return null
        return runCatching { AppsScriptClient.parseResponse(JSONObject(raw)) }.getOrNull()
    }

    fun updateCachedProject(updated: Project, updatedAt: String) {
        val current = loadCache() ?: return
        val nextList = current.projects.map { if (it.rowIndex == updated.rowIndex) updated else it }
        saveCache(current.copy(projects = nextList, updatedAt = updatedAt.ifBlank { current.updatedAt }))
    }
}
