package com.aegis.baswip.data

import com.aegis.baswip.model.Project
import com.aegis.baswip.model.ProjectResponse
import com.aegis.baswip.model.UpdateRequest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL

object AppsScriptClient {

    suspend fun fetchProjects(baseUrl: String): ProjectResponse = withContext(Dispatchers.IO) {
        val cleanUrl = baseUrl.trim()
        require(cleanUrl.startsWith("https://")) {
            "Enter a valid https:// Apps Script Web App URL in Settings."
        }
        val sep = if (cleanUrl.contains("?")) "&" else "?"
        val rawJson = getFollowingRedirects("${cleanUrl}${sep}mode=api")
        val obj = JSONObject(rawJson)
        if (!obj.optBoolean("ok", true)) {
            throw IllegalStateException(obj.optString("error", "Apps Script returned an error."))
        }
        parseResponse(obj)
    }

    suspend fun updateProject(baseUrl: String, req: UpdateRequest): Pair<Project?, String> =
        withContext(Dispatchers.IO) {
            val cleanUrl = baseUrl.trim()
            require(cleanUrl.startsWith("https://")) {
                "Apps Script Web App URL is not configured."
            }

            val body = JSONObject().apply {
                put("rowIndex", req.rowIndex)
                put("projNo", req.projNo)
                put("status", req.status)
                put("wip", req.wip)
                put("remarks", req.remarks)
                if (req.pin.isNotBlank()) put("pin", req.pin)
            }.toString()

            val rawJson = postAppsScript(cleanUrl, body)
            val obj = JSONObject(rawJson)
            if (!obj.optBoolean("ok", false)) {
                throw IllegalStateException(obj.optString("error", "Failed to update project."))
            }
            val projJson = obj.optJSONObject("project")
            val updatedProj = projJson?.let { parseProject(it) }
            val updatedAt = obj.optString("updatedAt", "")
            updatedProj to updatedAt
        }

    fun parseResponse(obj: JSONObject): ProjectResponse {
        val arr = obj.optJSONArray("projects") ?: JSONArray()
        val list = ArrayList<Project>(arr.length())
        for (i in 0 until arr.length()) {
            list.add(parseProject(arr.getJSONObject(i)))
        }
        return ProjectResponse(
            projects = list,
            sheetName = obj.optString("sheetName", "ALL Project Raw"),
            updatedAt = obj.optString("updatedAt", ""),
            pinRequired = obj.optBoolean("pinRequired", false)
        )
    }

    private fun parseProject(o: JSONObject): Project {
        val wipPctVal = if (o.isNull("wipPct")) null else o.optDouble("wipPct").takeIf { !it.isNaN() }
        return Project(
            rowIndex = o.optInt("rowIndex", -1),
            sl = o.optInt("sl", 0),
            client = o.optString("client", "-"),
            billProj = o.optString("billProj", ""),
            projNo = o.optString("projNo", ""),
            projName = o.optString("projName", ""),
            poNo = o.optString("poNo", ""),
            sales = o.optString("sales", "Unassigned"),
            incharge = o.optString("incharge", "Unassigned"),
            cat = o.optString("cat", "Unassigned"),
            sub = o.optString("sub", ""),
            poBdt = o.optDouble("poBdt", 0.0).takeIf { !it.isNaN() } ?: 0.0,
            billed = o.optDouble("billed", 0.0).takeIf { !it.isNaN() } ?: 0.0,
            remaining = o.optDouble("remaining", 0.0).takeIf { !it.isNaN() } ?: 0.0,
            billCount = o.optInt("billCount", 0),
            billMonth = o.optString("billMonth", ""),
            billNo = o.optString("billNo", ""),
            billPct = o.optDouble("billPct", 0.0).takeIf { !it.isNaN() } ?: 0.0,
            wipPct = wipPctVal,
            wipLabel = o.optString("wipLabel", "-"),
            startDate = o.optString("startDate", "").takeIf { it.isNotBlank() && it != "null" },
            endDate = o.optString("endDate", "").takeIf { it.isNotBlank() && it != "null" },
            status = o.optString("status", "Pending Setup"),
            remarks = o.optString("remarks", "")
        )
    }

    private fun getFollowingRedirects(urlStr: String, maxRedirects: Int = 5): String {
        var current = urlStr
        repeat(maxRedirects + 1) {
            val conn = (URL(current).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                instanceFollowRedirects = false
                connectTimeout = 15_000
                readTimeout = 20_000
                setRequestProperty("Accept", "application/json")
            }
            try {
                val code = conn.responseCode
                if (code in 300..308) {
                    val loc = conn.getHeaderField("Location")
                        ?: throw IllegalStateException("Redirect ($code) without Location header.")
                    current = URL(URL(current), loc).toString()
                } else {
                    return readBody(conn, code)
                }
            } finally {
                conn.disconnect()
            }
        }
        throw IllegalStateException("Too many redirects while contacting Apps Script.")
    }

    /**
     * Google Apps Script executes doPost() and responds with HTTP 302 redirecting to
     * script.googleusercontent.com where the JSON output is fetched with GET.
     */
    private fun postAppsScript(urlStr: String, jsonBody: String): String {
        val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            instanceFollowRedirects = false
            doOutput = true
            connectTimeout = 15_000
            readTimeout = 25_000
            setRequestProperty("Content-Type", "application/json; charset=UTF-8")
            setRequestProperty("Accept", "application/json")
        }
        try {
            OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { writer ->
                writer.write(jsonBody)
                writer.flush()
            }
            val code = conn.responseCode
            if (code in 300..308) {
                val loc = conn.getHeaderField("Location")
                    ?: throw IllegalStateException("Apps Script POST redirect missing Location header.")
                return getFollowingRedirects(URL(URL(urlStr), loc).toString())
            }
            return readBody(conn, code)
        } finally {
            conn.disconnect()
        }
    }

    private fun readBody(conn: HttpURLConnection, code: Int): String {
        val stream = if (code in 200..299) conn.inputStream else (conn.errorStream ?: conn.inputStream)
        val text = BufferedReader(InputStreamReader(stream, Charsets.UTF_8)).use { it.readText() }
        if (code !in 200..299) {
            throw IllegalStateException("HTTP $code: ${text.take(240)}")
        }
        if (text.trimStart().startsWith("<")) {
            throw IllegalStateException(
                "Received HTML instead of JSON. Ensure your Apps Script Web App is deployed with 'Who has access: Anyone' and uses the updated Code.gs."
            )
        }
        return text
    }
}
