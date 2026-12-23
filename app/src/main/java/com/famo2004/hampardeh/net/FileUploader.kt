package com.famo2004.hampardeh.net

import android.content.Context
import android.net.Uri
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody
import okio.BufferedSink
import org.json.JSONObject
import java.util.concurrent.TimeUnit

/**
 * Uploads a phone film to a free anonymous host and returns a DIRECT playback link.
 * pomf2.lain.la is reachable without an account and serves real files with Range/seek support
 * (Content-Type video/mp4), so ExoPlayer/desktop/web can all play it directly. Limit ~1 GiB.
 * (temp.sh / tmpfiles.org return HTML pages instead of direct video files, so they were removed.)
 */
object FileUploader {
    const val SERVICE = "pomf2.lain.la"
    private const val UPLOAD_URL = "https://pomf2.lain.la/upload.php"

    data class UploadResult(val url: String, val service: String)

    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(90, TimeUnit.SECONDS)
        .callTimeout(10, TimeUnit.MINUTES)
        .retryOnConnectionFailure(true)
        .build()

    fun uploadBlocking(
        context: Context,
        uri: Uri,
        name: String,
        onProgress: (Float) -> Unit = {}
    ): UploadResult = doUpload(context, uri, name, onProgress)

    fun upload(
        context: Context,
        uri: Uri,
        name: String,
        service: String = SERVICE,
        onProgress: (Float) -> Unit = {},
        onResult: (Result<UploadResult>) -> Unit
    ) {
        Thread {
            val result = runCatching { doUpload(context, uri, name, onProgress) }
            onResult(result)
        }.start()
    }

    private fun doUpload(
        context: Context,
        uri: Uri,
        name: String,
        onProgress: (Float) -> Unit
    ): UploadResult {
        val resolver = context.applicationContext.contentResolver
        val size = querySize(context, uri)
        val mime = resolver.getType(uri) ?: "application/octet-stream"
        val safeName = name.substringAfterLast('/').ifBlank { "media.bin" }.replace("\"", "")

        val errors = mutableListOf<String>()

        // 0. Our Cloudflare Worker + KV storage: works on Wi-Fi and mobile networks.
        if (size <= 0 || size <= 24L * 1024 * 1024) {
            runCatching {
                val body = ProgressUriBody(resolver, uri, mime.toMediaType(), size, onProgress)
                val multipart = MultipartBody.Builder()
                    .setType(MultipartBody.FORM)
                    .addFormDataPart("file", safeName, body)
                    .addFormDataPart("name", safeName)
                    .build()
                val req = Request.Builder()
                    .url("https://wmt-media-proxy.ssosohmjpt509mj6ie5lzl.workers.dev/upload")
                    .header("Accept", "application/json")
                    .post(multipart)
                    .build()
                client.newCall(req).execute().use { resp ->
                    val text = resp.body?.string().orEmpty()
                    if (!resp.isSuccessful) error("worker HTTP ${resp.code}")
                    val json = JSONObject(text)
                    if (!json.optBoolean("ok", false)) error("worker upload rejected")
                    val link = json.optString("proxyUrl").ifBlank { json.optString("url") }
                    if (!link.startsWith("https://")) error("worker: no url")
                    return UploadResult(link, "wmt-storage")
                }
            }.onFailure { errors += "worker:${it.message}" }
        }

        // 1. litterbox.catbox.moe — fast edge CDN with Range/seek support (72h TTL, up to 1 GB)
        runCatching {
            val body = ProgressUriBody(resolver, uri, mime.toMediaType(), size, onProgress)
            val multipart = MultipartBody.Builder()
                .setType(MultipartBody.FORM)
                .addFormDataPart("reqtype", "fileupload")
                .addFormDataPart("time", "72h")
                .addFormDataPart("fileToUpload", safeName, body)
                .build()
            val req = Request.Builder()
                .url("https://litterbox.catbox.moe/resources/internals/api.php")
                .header("User-Agent", "WMT-Android")
                .post(multipart)
                .build()
            client.newCall(req).execute().use { resp ->
                val text = resp.body?.string().orEmpty().trim()
                if (!resp.isSuccessful || !text.startsWith("https://")) error("litterbox HTTP ${resp.code}")
                return UploadResult(text, "litterbox.catbox.moe")
            }
        }.onFailure { errors += "litterbox:${it.message}" }

        // 2. catbox.moe — permanent direct HTTPS files with Range support
        runCatching {
            val body = ProgressUriBody(resolver, uri, mime.toMediaType(), size, onProgress)
            val multipart = MultipartBody.Builder()
                .setType(MultipartBody.FORM)
                .addFormDataPart("reqtype", "fileupload")
                .addFormDataPart("fileToUpload", safeName, body)
                .build()
            val req = Request.Builder()
                .url("https://catbox.moe/user/api.php")
                .header("User-Agent", "WMT-Android")
                .post(multipart)
                .build()
            client.newCall(req).execute().use { resp ->
                val text = resp.body?.string().orEmpty().trim()
                if (!resp.isSuccessful || !text.startsWith("https://")) error("catbox HTTP ${resp.code}")
                return UploadResult(text, "catbox.moe")
            }
        }.onFailure { errors += "catbox:${it.message}" }

        // 3. pomf2.lain.la — direct Range-capable media links up to 1 GiB
        runCatching {
            val body = ProgressUriBody(resolver, uri, mime.toMediaType(), size, onProgress)
            val multipart = MultipartBody.Builder()
                .setType(MultipartBody.FORM)
                .addFormDataPart("files[]", safeName, body)
                .build()
            val req = Request.Builder()
                .url(UPLOAD_URL)
                .header("User-Agent", "WMT-Android")
                .header("Accept", "application/json")
                .post(multipart)
                .build()
            client.newCall(req).execute().use { resp ->
                val text = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) error("HTTP ${resp.code}")
                val json = JSONObject(text)
                if (!json.optBoolean("success", true)) error("upload rejected")
                val raw = json.optJSONArray("files")?.optJSONObject(0)?.optString("url").orEmpty()
                val url = if (raw.startsWith("http://")) raw.replaceFirst("http://", "https://") else raw
                if (!url.startsWith("https://")) error("pomf2: no url")
                return UploadResult(url, SERVICE)
            }
        }.onFailure { errors += "pomf2:${it.message}" }

        // 4. tmpfiles.org/dl/ direct fallback
        runCatching {
            val body = ProgressUriBody(resolver, uri, mime.toMediaType(), size, onProgress)
            val multipart = MultipartBody.Builder()
                .setType(MultipartBody.FORM)
                .addFormDataPart("file", safeName, body)
                .build()
            val req = Request.Builder()
                .url("https://tmpfiles.org/api/v1/upload")
                .header("User-Agent", "WMT-Android")
                .post(multipart)
                .build()
            client.newCall(req).execute().use { resp ->
                val text = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) error("tmpfiles HTTP ${resp.code}")
                val rawUrl = JSONObject(text).optJSONObject("data")?.optString("url").orEmpty()
                val direct = rawUrl.replace("http://", "https://").replace("tmpfiles.org/", "tmpfiles.org/dl/")
                if (!direct.startsWith("https://")) error("tmpfiles: no url")
                return UploadResult(direct, "tmpfiles.org")
            }
        }.onFailure { errors += "tmpfiles:${it.message}" }

        error("All upload hosts failed: ${errors.joinToString("; ")}")
    }

    private fun querySize(context: Context, uri: Uri): Long = runCatching {
        context.contentResolver.query(uri, arrayOf(android.provider.OpenableColumns.SIZE), null, null, null)?.use { c ->
            if (c.moveToFirst() && !c.isNull(0)) c.getLong(0) else -1L
        } ?: -1L
    }.getOrDefault(-1L)

    private class ProgressUriBody(
        private val resolver: android.content.ContentResolver,
        private val uri: Uri,
        private val mediaType: okhttp3.MediaType,
        private val total: Long,
        private val onProgress: (Float) -> Unit
    ) : RequestBody() {
        override fun contentType() = mediaType
        override fun contentLength(): Long = if (total > 0) total else -1L

        override fun writeTo(sink: BufferedSink) {
            resolver.openInputStream(uri)?.use { input ->
                val buf = ByteArray(256 * 1024)
                var done = 0L
                var lastEmit = 0L
                while (true) {
                    val n = input.read(buf)
                    if (n <= 0) break
                    sink.write(buf, 0, n)
                    done += n
                    if (total > 0 && (done - lastEmit > total / 100 || done - lastEmit > 256 * 1024)) {
                        lastEmit = done
                        onProgress((done.toFloat() / total.toFloat()).coerceIn(0f, 1f))
                    }
                }
                onProgress(1f)
            } ?: error("Cannot read file")
        }
    }
}
