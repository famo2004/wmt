package com.famo2004.hampardeh.ui.video

import android.app.Presentation
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.hardware.display.DisplayManager
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.OpenableColumns
import android.provider.Settings
import android.util.TypedValue
import android.view.Display
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.webkit.MimeTypeMap
import android.widget.FrameLayout
import android.widget.TextView
import androidx.core.content.res.ResourcesCompat
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.famo2004.hampardeh.R
import com.famo2004.hampardeh.net.localIpv4Addresses
import org.json.JSONObject
import java.io.InputStream
import java.io.OutputStream
import java.net.InetSocketAddress
import java.net.ServerSocket
import java.net.Socket
import java.util.concurrent.Executors
import kotlin.math.min

fun openSmartViewSettings(context: Context) {
    val intents = listOf(
        Intent("android.settings.CAST_SETTINGS"),
        Intent("com.samsung.wfd.LAUNCH_WFD_PICKER_DLG"),
        Intent(Settings.ACTION_WIFI_SETTINGS)
    )
    for (intent in intents) {
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        val started = runCatching { context.startActivity(intent); true }.getOrDefault(false)
        if (started) return
    }
}

fun findPresentationDisplay(context: Context): Display? {
    val dm = context.getSystemService(DisplayManager::class.java) ?: return null
    return dm.getDisplays(DisplayManager.DISPLAY_CATEGORY_PRESENTATION).firstOrNull()
}

class WmtTvPresentation(
    outerContext: Context,
    display: Display,
    private val exoPlayer: ExoPlayer
) : Presentation(outerContext, display) {

    private var playerView: PlayerView? = null
    private var subView: TextView? = null
    private var regularTypeface: Typeface? = null
    private var boldTypeface: Typeface? = null

    private fun dp(v: Float): Int = (v * context.resources.displayMetrics.density).toInt()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        regularTypeface = runCatching { ResourcesCompat.getFont(context, R.font.vazirmatn_regular) }.getOrNull()
        boldTypeface = runCatching { ResourcesCompat.getFont(context, R.font.vazirmatn_bold) }.getOrNull()

        val root = FrameLayout(context).apply {
            setBackgroundColor(Color.BLACK)
        }
        val pv = PlayerView(context).apply {
            useController = false
            resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
            setShutterBackgroundColor(Color.BLACK)
            player = exoPlayer
        }
        pv.subtitleView?.visibility = View.GONE
        playerView = pv

        val tv = TextView(context).apply {
            gravity = Gravity.CENTER
            textAlignment = View.TEXT_ALIGNMENT_CENTER
            setTextColor(Color.WHITE)
            visibility = View.GONE
            setPadding(dp(16f), dp(8f), dp(16f), dp(8f))
            maxWidth = dp(760f)
        }
        subView = tv

        val pvLp = FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT,
            FrameLayout.LayoutParams.MATCH_PARENT
        )
        val subLp = FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.WRAP_CONTENT,
            FrameLayout.LayoutParams.WRAP_CONTENT,
            Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
        ).apply {
            bottomMargin = dp(28f)
            leftMargin = dp(24f)
            rightMargin = dp(24f)
        }
        root.addView(pv, pvLp)
        root.addView(tv, subLp)
        setContentView(root)
    }

    fun updateSubtitle(
        text: String,
        sizeSp: Float,
        textArgb: Int,
        bgArgb: Int,
        opacity: Float,
        bold: Boolean,
        lineSpacing: Float
    ) {
        val tv = subView ?: return
        if (text.isBlank()) {
            if (tv.visibility != View.GONE) tv.visibility = View.GONE
            return
        }
        val baseAlpha = Color.alpha(bgArgb)
        val finalAlpha = ((baseAlpha / 255f) * opacity * 255f).toInt().coerceIn(0, 255)
        val finalBg = Color.argb(finalAlpha, Color.red(bgArgb), Color.green(bgArgb), Color.blue(bgArgb))
        tv.text = text
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, (sizeSp * 1.15f).coerceIn(12f, 48f))
        tv.setTextColor(textArgb)
        tv.typeface = if (bold) (boldTypeface ?: Typeface.DEFAULT_BOLD) else (regularTypeface ?: Typeface.DEFAULT)
        tv.setLineSpacing(0f, lineSpacing)
        tv.background = GradientDrawable().apply {
            cornerRadius = dp(12f).toFloat()
            setColor(finalBg)
        }
        if (tv.visibility != View.VISIBLE) tv.visibility = View.VISIBLE
    }

    fun releasePlayerSurface() {
        playerView?.player = null
    }

    override fun onStop() {
        releasePlayerSurface()
        super.onStop()
    }
}

class SmartTvCastServer(private val context: Context) {
    private val mainHandler = Handler(Looper.getMainLooper())
    private val executor = Executors.newCachedThreadPool()
    private var serverSocket: ServerSocket? = null
    @Volatile private var running = false
    @Volatile var port: Int = 0
        private set

    @Volatile var videoUri: String = ""
    @Volatile var videoTitle: String = "WMT"
    @Volatile var videoMime: String = "video/mp4"
    @Volatile var videoSize: Long = -1L
    @Volatile var cueText: String = ""
    @Volatile var subSizeSp: Float = 18f
    @Volatile var subTextArgb: Int = 0xFFFFFFFF.toInt()
    @Volatile var subBgArgb: Int = 0xCC000000.toInt()
    @Volatile var subOpacity: Float = 0.8f
    @Volatile var subBold: Boolean = false
    @Volatile var posMs: Long = 0L
    @Volatile var durMs: Long = 0L
    @Volatile var isPlaying: Boolean = false
    @Volatile var webVttBytes: ByteArray = "WEBVTT\n\n".toByteArray(Charsets.UTF_8)

    fun configureMedia(uriString: String, title: String) {
        videoUri = uriString
        videoTitle = title
        val uri = runCatching { Uri.parse(uriString) }.getOrNull() ?: return
        var mime = context.contentResolver.getType(uri)
        if (mime.isNullOrBlank()) {
            val ext = MimeTypeMap.getFileExtensionFromUrl(uriString).lowercase()
            mime = when (ext) {
                "mkv" -> "video/x-matroska"
                "webm" -> "video/webm"
                "mov" -> "video/quicktime"
                else -> "video/mp4"
            }
        }
        videoMime = mime
        var size = -1L
        runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.SIZE), null, null, null)?.use { c ->
                if (c.moveToFirst()) {
                    val idx = c.getColumnIndex(OpenableColumns.SIZE)
                    if (idx >= 0 && !c.isNull(idx)) size = c.getLong(idx)
                }
            }
        }
        if (size <= 0L && uri.scheme == "file") {
            size = runCatching { uri.path?.let { java.io.File(it).length() } ?: -1L }.getOrDefault(-1L)
        }
        videoSize = size
    }

    fun start(): String? {
        if (!running) {
            val ss = bindPort() ?: return null
            serverSocket = ss
            port = ss.localPort
            running = true
            val acceptThread = Thread({
                while (running) {
                    val client = runCatching { ss.accept() }.getOrNull() ?: break
                    executor.execute { handleClient(client) }
                }
            }, "wmt-tv-cast-accept")
            acceptThread.isDaemon = true
            acceptThread.start()
        }
        val ip = localIpv4Addresses().firstOrNull() ?: return null
        return "http://$ip:$port/tv"
    }

    fun stop() {
        running = false
        runCatching { serverSocket?.close() }
        serverSocket = null
        port = 0
        mainHandler.removeCallbacksAndMessages(null)
        runCatching { executor.shutdownNow() }
    }

    private fun bindPort(): ServerSocket? {
        for (p in 8780..8799) {
            runCatching {
                return ServerSocket().apply {
                    reuseAddress = true
                    bind(InetSocketAddress(p))
                }
            }
        }
        return runCatching {
            ServerSocket().apply {
                reuseAddress = true
                bind(InetSocketAddress(0))
            }
        }.getOrNull()
    }

    private fun handleClient(socket: Socket) {
        try {
            socket.use { s ->
                s.soTimeout = 30000
                val input = s.getInputStream()
                val output = s.getOutputStream()
                val header = readHeader(input) ?: return
                val lines = header.split("\r\n")
                val parts = (lines.firstOrNull() ?: return).split(" ")
                if (parts.size < 2) return
                val method = parts[0]
                val path = parts[1].substringBefore('?')
                if (method != "GET" && method != "HEAD") {
                    writeBytes(output, "405 Method Not Allowed", "text/plain; charset=utf-8", ByteArray(0), headOnly = false)
                    return
                }
                when (path) {
                    "/", "/tv" -> {
                        val html = buildTvHtml(videoTitle).toByteArray(Charsets.UTF_8)
                        writeBytes(output, "200 OK", "text/html; charset=utf-8", html, headOnly = method == "HEAD")
                    }
                    "/sub.vtt" -> {
                        writeBytes(output, "200 OK", "text/vtt; charset=utf-8", webVttBytes, headOnly = method == "HEAD")
                    }
                    "/sub.json" -> {
                        val json = buildSubJson().toByteArray(Charsets.UTF_8)
                        writeBytes(output, "200 OK", "application/json; charset=utf-8", json, headOnly = method == "HEAD", noStore = true)
                    }
                    "/video" -> serveVideo(lines, output, headOnly = method == "HEAD")
                    else -> writeBytes(output, "404 Not Found", "text/plain; charset=utf-8", "Not found".toByteArray(), headOnly = method == "HEAD")
                }
            }
        } catch (_: Exception) {
        }
    }

    private fun buildSubJson(): String {
        val baseA = Color.alpha(subBgArgb)
        val alpha = ((baseA / 255f) * subOpacity).coerceIn(0f, 1f)
        val bgCss = "rgba(${Color.red(subBgArgb)},${Color.green(subBgArgb)},${Color.blue(subBgArgb)},${String.format(java.util.Locale.US, "%.3f", alpha)})"
        val colorHex = String.format(java.util.Locale.US, "#%06X", subTextArgb and 0xFFFFFF)
        return JSONObject()
            .put("cue", cueText)
            .put("size", subSizeSp.toDouble())
            .put("color", colorHex)
            .put("bg", bgCss)
            .put("bold", subBold)
            .put("posMs", posMs)
            .put("durMs", durMs)
            .put("playing", isPlaying)
            .put("title", videoTitle)
            .toString()
    }

    private fun serveVideo(lines: List<String>, output: OutputStream, headOnly: Boolean) {
        val uriStr = videoUri
        if (uriStr.isBlank()) {
            writeBytes(output, "503 Service Unavailable", "text/plain; charset=utf-8", "No video".toByteArray(), headOnly)
            return
        }
        val uri = Uri.parse(uriStr)
        val total = videoSize
        if (total <= 0L) {
            val headers = "HTTP/1.1 200 OK\r\nContent-Type: $videoMime\r\nAccept-Ranges: none\r\nAccess-Control-Allow-Origin: *\r\nConnection: close\r\n\r\n"
            output.write(headers.toByteArray(Charsets.US_ASCII))
            if (!headOnly) {
                context.contentResolver.openInputStream(uri)?.use { inp -> copyBytes(inp, output, -1L) }
            }
            output.flush()
            return
        }
        var rangeHeader: String? = null
        for (line in lines.drop(1)) {
            val idx = line.indexOf(':')
            if (idx > 0 && line.substring(0, idx).trim().equals("Range", ignoreCase = true)) {
                rangeHeader = line.substring(idx + 1).trim()
            }
        }
        var start = 0L
        var end = total - 1
        var partial = false
        if (rangeHeader != null && rangeHeader.startsWith("bytes=")) {
            val spec = rangeHeader.removePrefix("bytes=").substringBefore(',')
            val dash = spec.indexOf('-')
            if (dash >= 0) {
                val a = spec.substring(0, dash).trim()
                val b = spec.substring(dash + 1).trim()
                if (a.isEmpty()) {
                    val suffix = b.toLongOrNull() ?: 0L
                    start = (total - suffix).coerceAtLeast(0L)
                } else {
                    start = a.toLongOrNull() ?: 0L
                    end = if (b.isEmpty()) total - 1 else (b.toLongOrNull() ?: (total - 1))
                }
                end = end.coerceAtMost(total - 1)
                start = start.coerceAtLeast(0L)
                partial = true
                if (start > end || start >= total) {
                    val head = "HTTP/1.1 416 Range Not Satisfiable\r\nContent-Range: bytes */$total\r\nContent-Length: 0\r\nConnection: close\r\n\r\n"
                    output.write(head.toByteArray(Charsets.US_ASCII))
                    output.flush()
                    return
                }
            }
        }
        val length = end - start + 1
        val headers = buildString {
            append(if (partial) "HTTP/1.1 206 Partial Content\r\n" else "HTTP/1.1 200 OK\r\n")
            append("Content-Type: $videoMime\r\n")
            append("Accept-Ranges: bytes\r\n")
            append("Access-Control-Allow-Origin: *\r\n")
            append("Content-Length: $length\r\n")
            if (partial) append("Content-Range: bytes $start-$end/$total\r\n")
            append("Connection: close\r\n\r\n")
        }
        output.write(headers.toByteArray(Charsets.US_ASCII))
        if (!headOnly) {
            context.contentResolver.openInputStream(uri)?.use { inp ->
                skipFully(inp, start)
                copyBytes(inp, output, length)
            }
        }
        output.flush()
    }

    private fun writeBytes(
        output: OutputStream,
        status: String,
        contentType: String,
        bytes: ByteArray,
        headOnly: Boolean,
        noStore: Boolean = false
    ) {
        val head = buildString {
            append("HTTP/1.1 $status\r\n")
            append("Content-Type: $contentType\r\n")
            append("Content-Length: ${bytes.size}\r\n")
            append("Access-Control-Allow-Origin: *\r\n")
            if (noStore) append("Cache-Control: no-store\r\n")
            append("Connection: close\r\n\r\n")
        }
        output.write(head.toByteArray(Charsets.US_ASCII))
        if (!headOnly && bytes.isNotEmpty()) output.write(bytes)
        output.flush()
    }

    private fun readHeader(input: InputStream): String? {
        val buf = ArrayList<Byte>(512)
        var state = 0
        while (buf.size < 16384) {
            val b = input.read()
            if (b < 0) return if (buf.isEmpty()) null else String(buf.toByteArray(), Charsets.US_ASCII)
            buf.add(b.toByte())
            when (state) {
                0 -> state = if (b == '\r'.code) 1 else 0
                1 -> state = if (b == '\n'.code) 2 else if (b == '\r'.code) 1 else 0
                2 -> state = if (b == '\r'.code) 3 else 0
                3 -> if (b == '\n'.code) return String(buf.toByteArray(), Charsets.US_ASCII) else state = 0
            }
        }
        return null
    }

    private fun skipFully(inp: InputStream, bytesToSkip: Long) {
        var remaining = bytesToSkip
        val skipBuf = ByteArray(16384)
        while (remaining > 0) {
            val skipped = inp.skip(remaining)
            if (skipped > 0) {
                remaining -= skipped
                continue
            }
            val r = inp.read(skipBuf, 0, min(skipBuf.size.toLong(), remaining).toInt())
            if (r < 0) break
            remaining -= r
        }
    }

    private fun copyBytes(inp: InputStream, out: OutputStream, count: Long) {
        val buf = ByteArray(65536)
        var left = count
        while (count < 0 || left > 0) {
            val toRead = if (count < 0) buf.size else min(buf.size.toLong(), left).toInt()
            val n = inp.read(buf, 0, toRead)
            if (n <= 0) break
            out.write(buf, 0, n)
            if (count >= 0) left -= n
        }
    }

    private fun buildTvHtml(title: String): String {
        val safeTitle = title
            .replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
        return """<!doctype html>
<html lang="fa" dir="rtl">
<head>
<meta charset="utf-8">
<meta name="viewport" content="width=device-width,initial-scale=1">
<title>$safeTitle — WMT TV</title>
<style>
  *{box-sizing:border-box}
  html,body{margin:0;padding:0;width:100%;height:100%;background:#000;color:#fff;font-family:system-ui,sans-serif;overflow:hidden}
  .stage{position:relative;width:100%;height:100%;display:flex;align-items:center;justify-content:center;background:#000}
  video{width:100%;height:100%;object-fit:contain;background:#000}
  video::cue{color:transparent!important;background:transparent!important;text-shadow:none!important}
  #sub{position:absolute;left:50%;bottom:6%;transform:translateX(-50%);max-width:86%;padding:8px 18px;border-radius:12px;text-align:center;line-height:1.45;white-space:pre-line;pointer-events:none;z-index:20;display:none}
  .bar{position:absolute;top:14px;left:14px;right:14px;display:flex;justify-content:space-between;align-items:center;z-index:30;pointer-events:none}
  .chip{pointer-events:auto;padding:8px 14px;border-radius:12px;background:rgba(15,15,28,.75);border:1px solid rgba(255,255,255,.22);color:#fff;font-size:14px;cursor:pointer}
</style>
</head>
<body>
<div class="stage" id="st">
  <video id="v" src="/video" autoplay controls playsinline crossorigin="anonymous">
    <track kind="subtitles" srclang="fa" src="/sub.vtt" default>
  </video>
  <div id="sub"></div>
  <div class="bar">
    <div class="chip">$safeTitle</div>
    <button class="chip" onclick="var e=document.getElementById('st');if(!document.fullscreenElement){(e.requestFullscreen||e.webkitRequestFullscreen||function(){}).call(e);}else{document.exitFullscreen&&document.exitFullscreen();}">تمام‌صفحه</button>
  </div>
</div>
<script>
  var subEl = document.getElementById('sub');
  var vid = document.getElementById('v');
  var syncedOnce = false;
  var liveStyle = { size: 20, color: '#ffffff', bg: 'rgba(0,0,0,0.8)', bold: false };
  function applySubBox(text) {
    if (text && text.trim()) {
      subEl.textContent = text;
      subEl.style.fontSize = Math.max(18, Math.round((liveStyle.size || 20) * 1.35)) + 'px';
      subEl.style.color = liveStyle.color || '#ffffff';
      subEl.style.background = liveStyle.bg || 'rgba(0,0,0,0.8)';
      subEl.style.fontWeight = liveStyle.bold ? '800' : '500';
      subEl.style.display = 'block';
      return true;
    }
    return false;
  }
  function vttTextAtCurrentTime() {
    try {
      var tt = vid.textTracks && vid.textTracks[0];
      if (!tt) return '';
      tt.mode = 'hidden';
      var list = tt.cues;
      if (!list || !list.length) return '';
      var t = vid.currentTime || 0;
      var out = [];
      for (var i = 0; i < list.length; i++) {
        var c = list[i];
        if (c.startTime <= t && c.endTime >= t && c.text) out.push(String(c.text).trim());
      }
      return out.join('\n');
    } catch (e) { return ''; }
  }
  function poll(){
    fetch('/sub.json?t=' + Date.now(), { cache: 'no-store' })
      .then(function(r){ return r.json(); })
      .then(function(d){
        liveStyle = { size: d.size || 20, color: d.color || '#ffffff', bg: d.bg || 'rgba(0,0,0,0.8)', bold: !!d.bold };
        if(!syncedOnce && d.posMs > 1500 && isFinite(vid.duration)){
          syncedOnce = true;
          try { vid.currentTime = d.posMs / 1000; } catch(e){}
        }
        var localCue = vttTextAtCurrentTime();
        if (!applySubBox(localCue || d.cue || '')) {
          subEl.style.display = 'none';
        }
      })
      .catch(function(){
        var localCue = vttTextAtCurrentTime();
        if (!applySubBox(localCue)) subEl.style.display = 'none';
      });
  }
  vid.addEventListener('timeupdate', function(){
    var localCue = vttTextAtCurrentTime();
    if (localCue) applySubBox(localCue);
  });
  setInterval(poll, 220);
  poll();
</script>
</body>
</html>"""
    }
}
