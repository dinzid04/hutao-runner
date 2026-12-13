package id.dinzid.hutaorunner.data

import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.TimeUnit

enum class RuntimeMode(val label: String) {
    LOCAL("Lokal HP"),
    PANEL("Panel")
}

data class PanelConfig(
    val mode: RuntimeMode = RuntimeMode.LOCAL,
    val panelUrl: String = "",
    val apiKey: String = "",
    val serverId: String = ""
) {
    val isConfigured: Boolean
        get() = panelUrl.trim().startsWith("http") && apiKey.trim().length >= 10 && serverId.trim().length >= 4

    val normalizedBaseUrl: String
        get() = panelUrl.trim().trimEnd('/')
}

data class PanelResources(
    val state: String,
    val memoryMb: Int,
    val cpuPercent: Double,
    val diskMb: Int,
    val uptimeSec: Int
)

class PterodactylClient {
    private val http = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(45, TimeUnit.SECONDS)
        .writeTimeout(45, TimeUnit.SECONDS)
        .pingInterval(20, TimeUnit.SECONDS)
        .build()

    @Volatile
    private var activeSocket: WebSocket? = null

    private fun baseServerUrl(cfg: PanelConfig): String {
        return "${cfg.normalizedBaseUrl}/api/client/servers/${cfg.serverId.trim()}"
    }

    private fun authRequest(cfg: PanelConfig, url: String): Request.Builder {
        return Request.Builder()
            .url(url)
            .header("Authorization", "Bearer ${cfg.apiKey.trim()}")
            .header("Accept", "application/json")
            .header("User-Agent", "HuTaoRunner/2.2")
    }

    private fun enc(value: String): String = URLEncoder.encode(value, "UTF-8")

    fun testConnection(cfg: PanelConfig): Result<String> = runCatching {
        if (!cfg.isConfigured) throw IllegalArgumentException("Lengkapi Domain Panel, API Key (ptlc_), dan Server ID.")
        val req = authRequest(cfg, baseServerUrl(cfg)).get().build()
        http.newCall(req).execute().use { res ->
            val body = res.body?.string().orEmpty()
            if (!res.isSuccessful) throw IllegalStateException("Panel HTTP ${res.code}: ${extractError(body)}")
            val name = JSONObject(body).optJSONObject("attributes")?.optString("name", cfg.serverId) ?: cfg.serverId
            name
        }
    }

    fun fetchResources(cfg: PanelConfig): Result<PanelResources> = runCatching {
        val req = authRequest(cfg, "${baseServerUrl(cfg)}/resources").get().build()
        http.newCall(req).execute().use { res ->
            val body = res.body?.string().orEmpty()
            if (!res.isSuccessful) throw IllegalStateException("Panel HTTP ${res.code}")
            val attr = JSONObject(body).optJSONObject("attributes") ?: JSONObject()
            val resObj = attr.optJSONObject("resources") ?: JSONObject()
            PanelResources(
                state = attr.optString("current_state", "offline"),
                memoryMb = (resObj.optLong("memory_bytes", 0L) / (1024L * 1024L)).toInt(),
                cpuPercent = resObj.optDouble("cpu_absolute", 0.0),
                diskMb = (resObj.optLong("disk_bytes", 0L) / (1024L * 1024L)).toInt(),
                uptimeSec = (resObj.optLong("uptime", 0L) / 1000L).toInt()
            )
        }
    }

    fun sendPower(cfg: PanelConfig, signal: String): Result<Unit> = runCatching {
        val json = JSONObject().put("signal", signal).toString()
        val req = authRequest(cfg, "${baseServerUrl(cfg)}/power")
            .post(json.toRequestBody("application/json".toMediaType()))
            .build()
        http.newCall(req).execute().use { res ->
            if (!res.isSuccessful) {
                throw IllegalStateException("Power $signal gagal (HTTP ${res.code}): ${extractError(res.body?.string().orEmpty())}")
            }
        }
    }

    fun sendCommand(cfg: PanelConfig, command: String): Result<Unit> = runCatching {
        val ws = activeSocket
        if (ws != null) {
            val frame = JSONObject()
                .put("event", "send command")
                .put("args", JSONArray().put(command))
                .toString()
            if (ws.send(frame)) return@runCatching
        }
        val json = JSONObject().put("command", command).toString()
        val req = authRequest(cfg, "${baseServerUrl(cfg)}/command")
            .post(json.toRequestBody("application/json".toMediaType()))
            .build()
        http.newCall(req).execute().use { res ->
            if (!res.isSuccessful) {
                throw IllegalStateException("Kirim perintah gagal (HTTP ${res.code})")
            }
        }
    }

    fun listFiles(cfg: PanelConfig, relativePath: String, query: String = ""): Result<List<FileEntry>> = runCatching {
        val dir = if (relativePath.trim('/').isEmpty()) "/" else "/${relativePath.trim('/')}"
        val req = authRequest(cfg, "${baseServerUrl(cfg)}/files/list?directory=${enc(dir)}").get().build()
        http.newCall(req).execute().use { res ->
            val body = res.body?.string().orEmpty()
            if (!res.isSuccessful) throw IllegalStateException("Gagal memuat file panel (HTTP ${res.code})")
            val data = JSONObject(body).optJSONArray("data") ?: JSONArray()
            val needle = query.trim().lowercase(Locale.ROOT)
            val result = mutableListOf<FileEntry>()
            val prefix = relativePath.trim('/')
            for (i in 0 until data.length()) {
                val attr = data.getJSONObject(i).optJSONObject("attributes") ?: continue
                val name = attr.optString("name", "")
                if (name.isEmpty()) continue
                if (needle.isNotEmpty() && !name.lowercase(Locale.ROOT).contains(needle)) continue
                val isFile = attr.optBoolean("is_file", true)
                val isDir = !isFile
                val rel = if (prefix.isEmpty()) name else "$prefix/$name"
                val ext = if (isDir) "DIR" else name.substringAfterLast('.', "").uppercase(Locale.ROOT).ifBlank { "FILE" }
                result.add(
                    FileEntry(
                        name = name,
                        relativePath = rel,
                        absolutePath = "/$rel",
                        isDirectory = isDir,
                        sizeBytes = attr.optLong("size", 0L),
                        childCount = 0,
                        lastModified = parseIsoTime(attr.optString("modified_at", "")),
                        extension = ext
                    )
                )
            }
            result.sortedWith(compareBy<FileEntry> { !it.isDirectory }.thenBy { it.name.lowercase(Locale.ROOT) })
        }
    }

    fun readFile(cfg: PanelConfig, relativePath: String): Result<String> = runCatching {
        val target = "/${relativePath.trim('/')}"
        val req = authRequest(cfg, "${baseServerUrl(cfg)}/files/contents?file=${enc(target)}")
            .header("Accept", "text/plain, application/json, */*")
            .get()
            .build()
        http.newCall(req).execute().use { res ->
            val body = res.body?.string().orEmpty()
            if (!res.isSuccessful) throw IllegalStateException("Gagal membaca file (HTTP ${res.code})")
            body
        }
    }

    fun writeFile(cfg: PanelConfig, relativePath: String, content: String): Result<Unit> = runCatching {
        val target = "/${relativePath.trim('/')}"
        val req = authRequest(cfg, "${baseServerUrl(cfg)}/files/write?file=${enc(target)}")
            .post(content.toRequestBody("text/plain; charset=utf-8".toMediaType()))
            .build()
        http.newCall(req).execute().use { res ->
            if (!res.isSuccessful) throw IllegalStateException("Gagal menyimpan ke panel (HTTP ${res.code})")
        }
    }

    fun uploadBinaryFile(cfg: PanelConfig, parentRelative: String, fileName: String, bytes: ByteArray): Result<Unit> = runCatching {
        val urlReq = authRequest(cfg, "${baseServerUrl(cfg)}/files/upload").get().build()
        val signedUrl = http.newCall(urlReq).execute().use { res ->
            val body = res.body?.string().orEmpty()
            if (!res.isSuccessful) throw IllegalStateException("Upload URL gagal (HTTP ${res.code})")
            JSONObject(body).getJSONObject("attributes").getString("url")
        }
        val dir = if (parentRelative.trim('/').isEmpty()) "/" else "/${parentRelative.trim('/')}"
        val finalUrl = if (signedUrl.contains("?")) "$signedUrl&directory=${enc(dir)}" else "$signedUrl?directory=${enc(dir)}"
        val multipart = MultipartBody.Builder()
            .setType(MultipartBody.FORM)
            .addFormDataPart("files", fileName, bytes.toRequestBody("application/octet-stream".toMediaType()))
            .build()
        val upReq = Request.Builder()
            .url(finalUrl)
            .header("User-Agent", "HuTaoRunner/2.2")
            .post(multipart)
            .build()
        http.newCall(upReq).execute().use { res ->
            if (!res.isSuccessful) throw IllegalStateException("Unggah ke panel gagal (HTTP ${res.code})")
        }
    }

    fun downloadFileToTemp(cfg: PanelConfig, relativePath: String, outFile: File, maxBytes: Long = 30L * 1024L * 1024L): Result<File> = runCatching {
        val target = "/${relativePath.trim('/')}"
        val urlReq = authRequest(cfg, "${baseServerUrl(cfg)}/files/download?file=${enc(target)}").get().build()
        val dlUrl = http.newCall(urlReq).execute().use { res ->
            val body = res.body?.string().orEmpty()
            if (!res.isSuccessful) throw IllegalStateException("Download URL gagal (HTTP ${res.code})")
            JSONObject(body).getJSONObject("attributes").getString("url")
        }
        val dlReq = Request.Builder().url(dlUrl).header("User-Agent", "HuTaoRunner/2.2").get().build()
        http.newCall(dlReq).execute().use { res ->
            if (!res.isSuccessful) throw IllegalStateException("Unduh file gagal (HTTP ${res.code})")
            val len = res.body?.contentLength() ?: -1L
            if (len > maxBytes) throw IllegalStateException("Ukuran arsip terlalu besar untuk pratinjau (> 30 MB).")
            outFile.parentFile?.mkdirs()
            res.body?.byteStream()?.use { ins ->
                FileOutputStream(outFile).use { outs -> ins.copyTo(outs) }
            } ?: throw IllegalStateException("Body unduhan kosong.")
        }
        outFile
    }

    fun createFolder(cfg: PanelConfig, parentRelative: String, folderName: String): Result<Unit> = runCatching {
        val root = if (parentRelative.trim('/').isEmpty()) "/" else "/${parentRelative.trim('/')}"
        val json = JSONObject().put("root", root).put("name", folderName.trim()).toString()
        val req = authRequest(cfg, "${baseServerUrl(cfg)}/files/create-folder")
            .post(json.toRequestBody("application/json".toMediaType()))
            .build()
        http.newCall(req).execute().use { res ->
            if (!res.isSuccessful) throw IllegalStateException("Gagal membuat folder (HTTP ${res.code})")
        }
    }

    fun renameFile(cfg: PanelConfig, relativePath: String, newName: String): Result<Unit> = runCatching {
        val clean = relativePath.trim('/')
        val parent = clean.substringBeforeLast('/', "")
        val oldName = clean.substringAfterLast('/')
        val root = if (parent.isEmpty()) "/" else "/$parent"
        val json = JSONObject()
            .put("root", root)
            .put("files", JSONArray().put(JSONObject().put("from", oldName).put("to", newName.trim())))
            .toString()
        val req = authRequest(cfg, "${baseServerUrl(cfg)}/files/rename")
            .put(json.toRequestBody("application/json".toMediaType()))
            .build()
        http.newCall(req).execute().use { res ->
            if (!res.isSuccessful) throw IllegalStateException("Gagal mengganti nama (HTTP ${res.code})")
        }
    }

    fun moveFile(cfg: PanelConfig, sourceRelative: String, destDirRelative: String): Result<Unit> = runCatching {
        val cleanSrc = sourceRelative.trim('/')
        val name = cleanSrc.substringAfterLast('/')
        val cleanDestDir = destDirRelative.trim('/')
        val destRel = if (cleanDestDir.isEmpty()) name else "$cleanDestDir/$name"
        if (cleanSrc == destRel) return@runCatching
        val json = JSONObject()
            .put("root", "/")
            .put("files", JSONArray().put(JSONObject().put("from", cleanSrc).put("to", destRel)))
            .toString()
        val req = authRequest(cfg, "${baseServerUrl(cfg)}/files/rename")
            .put(json.toRequestBody("application/json".toMediaType()))
            .build()
        http.newCall(req).execute().use { res ->
            if (!res.isSuccessful) throw IllegalStateException("Gagal memindahkan item (HTTP ${res.code})")
        }
    }

    fun duplicateFile(cfg: PanelConfig, relativePath: String): Result<Unit> = runCatching {
        val location = "/${relativePath.trim('/')}"
        val json = JSONObject().put("location", location).toString()
        val req = authRequest(cfg, "${baseServerUrl(cfg)}/files/copy")
            .post(json.toRequestBody("application/json".toMediaType()))
            .build()
        http.newCall(req).execute().use { res ->
            if (!res.isSuccessful) throw IllegalStateException("Gagal menduplikasi file (HTTP ${res.code})")
        }
    }

    fun copyFileTo(cfg: PanelConfig, sourceRelative: String, destDirRelative: String, isDirectory: Boolean): Result<Unit> = runCatching {
        val cleanSrc = sourceRelative.trim('/')
        val srcParent = cleanSrc.substringBeforeLast('/', "")
        val destDir = destDirRelative.trim('/')
        if (srcParent == destDir) {
            duplicateFile(cfg, cleanSrc).getOrThrow()
            return@runCatching
        }
        if (isDirectory) {
            throw IllegalStateException("Salin folder lintas direktori di Panel gunakan Kompres ZIP lalu Ekstrak di tujuan.")
        }
        val text = readFile(cfg, cleanSrc).getOrThrow()
        val name = cleanSrc.substringAfterLast('/')
        val destRel = if (destDir.isEmpty()) name else "$destDir/$name"
        writeFile(cfg, destRel, text).getOrThrow()
    }

    fun decompressArchive(cfg: PanelConfig, relativePath: String): Result<Unit> = runCatching {
        val clean = relativePath.trim('/')
        val parent = clean.substringBeforeLast('/', "")
        val name = clean.substringAfterLast('/')
        val root = if (parent.isEmpty()) "/" else "/$parent"
        val json = JSONObject().put("root", root).put("file", name).toString()
        val req = authRequest(cfg, "${baseServerUrl(cfg)}/files/decompress")
            .post(json.toRequestBody("application/json".toMediaType()))
            .build()
        http.newCall(req).execute().use { res ->
            if (!res.isSuccessful) throw IllegalStateException("Gagal mengekstrak arsip (HTTP ${res.code})")
        }
    }

    fun compressItem(cfg: PanelConfig, relativePath: String): Result<Unit> = runCatching {
        val clean = relativePath.trim('/')
        val parent = clean.substringBeforeLast('/', "")
        val name = clean.substringAfterLast('/')
        val root = if (parent.isEmpty()) "/" else "/$parent"
        val json = JSONObject()
            .put("root", root)
            .put("files", JSONArray().put(name))
            .toString()
        val req = authRequest(cfg, "${baseServerUrl(cfg)}/files/compress")
            .post(json.toRequestBody("application/json".toMediaType()))
            .build()
        http.newCall(req).execute().use { res ->
            if (!res.isSuccessful) throw IllegalStateException("Gagal mengompres item (HTTP ${res.code})")
        }
    }

    fun deleteFile(cfg: PanelConfig, relativePath: String): Result<Unit> = runCatching {
        val clean = relativePath.trim('/')
        val parent = clean.substringBeforeLast('/', "")
        val name = clean.substringAfterLast('/')
        val root = if (parent.isEmpty()) "/" else "/$parent"
        val json = JSONObject()
            .put("root", root)
            .put("files", JSONArray().put(name))
            .toString()
        val req = authRequest(cfg, "${baseServerUrl(cfg)}/files/delete")
            .post(json.toRequestBody("application/json".toMediaType()))
            .build()
        http.newCall(req).execute().use { res ->
            if (!res.isSuccessful) throw IllegalStateException("Gagal menghapus item (HTTP ${res.code})")
        }
    }

    private fun fetchWebsocketCreds(cfg: PanelConfig): Pair<String, String> {
        val req = authRequest(cfg, "${baseServerUrl(cfg)}/websocket").get().build()
        http.newCall(req).execute().use { res ->
            val body = res.body?.string().orEmpty()
            if (!res.isSuccessful) throw IllegalStateException("WebSocket auth gagal (HTTP ${res.code})")
            val data = JSONObject(body).getJSONObject("data")
            return data.getString("token") to data.getString("socket")
        }
    }

    fun connectConsole(
        cfg: PanelConfig,
        onLine: (String) -> Unit,
        onStatus: (String) -> Unit,
        onError: (String) -> Unit
    ) {
        disconnectConsole()
        try {
            val (token, socketUrl) = fetchWebsocketCreds(cfg)
            val wsReq = Request.Builder()
                .url(socketUrl)
                .header("Origin", cfg.normalizedBaseUrl)
                .header("User-Agent", "HuTaoRunner/2.2")
                .build()
            activeSocket = http.newWebSocket(wsReq, object : WebSocketListener() {
                override fun onOpen(webSocket: WebSocket, response: Response) {
                    val auth = JSONObject()
                        .put("event", "auth")
                        .put("args", JSONArray().put(token))
                        .toString()
                    webSocket.send(auth)
                }

                override fun onMessage(webSocket: WebSocket, text: String) {
                    runCatching {
                        val obj = JSONObject(text)
                        val event = obj.optString("event", "")
                        val args = obj.optJSONArray("args")
                        when (event) {
                            "auth success" -> {
                                val reqLogs = JSONObject()
                                    .put("event", "send logs")
                                    .put("args", JSONArray().put(JSONObject.NULL))
                                    .toString()
                                webSocket.send(reqLogs)
                            }
                            "console output" -> {
                                if (args != null && args.length() > 0) {
                                    onLine(args.optString(0, ""))
                                }
                            }
                            "status" -> {
                                if (args != null && args.length() > 0) {
                                    onStatus(args.optString(0, "offline"))
                                }
                            }
                            "token expiring", "token expired" -> {
                                runCatching {
                                    val (freshToken, _) = fetchWebsocketCreds(cfg)
                                    val reAuth = JSONObject()
                                        .put("event", "auth")
                                        .put("args", JSONArray().put(freshToken))
                                        .toString()
                                    webSocket.send(reAuth)
                                }
                            }
                        }
                    }
                }

                override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                    if (activeSocket == webSocket) {
                        activeSocket = null
                        onError(t.message ?: "Koneksi console panel terputus")
                    }
                }

                override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
                    if (activeSocket == webSocket) activeSocket = null
                }
            })
        } catch (err: Exception) {
            onError(err.message ?: "Gagal menghubungkan console panel")
        }
    }

    fun disconnectConsole() {
        try {
            activeSocket?.close(1000, "switch")
        } catch (_: Exception) {
        }
        activeSocket = null
    }

    private fun extractError(body: String): String {
        return runCatching {
            val arr = JSONObject(body).optJSONArray("errors")
            if (arr != null && arr.length() > 0) {
                arr.getJSONObject(0).optString("detail", body.take(120))
            } else {
                body.take(120)
            }
        }.getOrDefault(body.take(120))
    }

    private fun parseIsoTime(iso: String): Long {
        if (iso.isBlank()) return 0L
        return runCatching {
            val clean = iso.substringBefore(".").substringBefore("+").substringBefore("Z")
            val sdf = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US)
            sdf.timeZone = TimeZone.getTimeZone("UTC")
            sdf.parse(clean)?.time ?: 0L
        }.getOrDefault(0L)
    }
}
