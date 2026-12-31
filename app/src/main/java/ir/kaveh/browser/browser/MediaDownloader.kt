package ir.kaveh.browser.browser

import android.os.Handler
import android.os.Looper
import android.util.Base64
import org.json.JSONArray
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URI
import java.net.URL
import java.util.Locale

/**
 * Finds and saves media that a page has no visible download button for: <video>/<audio>
 * sources, Open Graph video tags, direct media links and HLS (.m3u8) playlists.
 *
 * Direct files still go through Android's DownloadManager (see TabManager.downloadUrl).
 * HLS playlists and blob:/data: URLs cannot be handed to DownloadManager, so they are fetched
 * here with the same User-Agent, Referer and cookies the page used and saved to the app's
 * Downloads folder, then recorded in the normal downloads list.
 */
object MediaDownloader {

    data class Candidate(val url: String, val kind: String, val label: String)

    /** JavaScript run in the page; returns a JSON array of {u, k, l}. */
    const val SCAN_SCRIPT = """
(function(){
  try {
    var out = [];
    var seen = {};
    function add(u, k, l) {
      if (!u) return;
      try { u = new URL(u, location.href).href; } catch (e) { return; }
      if (!/^(https?:|blob:|data:)/i.test(u)) return;
      if (seen[u]) return; seen[u] = 1;
      out.push({ u: u, k: k, l: (l || document.title || '').toString().trim().slice(0, 80) });
    }
    var extRe = /\.(mp4|m4v|webm|mkv|mov|3gp|avi|mp3|m4a|ogg|wav|flac|aac)(\?|#|$)/i;
    var audRe = /\.(mp3|m4a|ogg|wav|flac|aac)(\?|#|$)/i;
    var hlsRe = /\.m3u8(\?|#|$)/i;
    var vids = document.querySelectorAll('video');
    for (var i = 0; i < vids.length && out.length < 12; i++) {
      var v = vids[i];
      var vt = v.getAttribute('title') || '';
      if (v.currentSrc) add(v.currentSrc, 'video', vt);
      if (v.src) add(v.src, hlsRe.test(v.src) ? 'hls' : 'video', vt);
      var srcs = v.querySelectorAll('source');
      for (var j = 0; j < srcs.length; j++) {
        if (srcs[j].src) add(srcs[j].src, hlsRe.test(srcs[j].src) ? 'hls' : 'video', vt);
      }
      var extra = v.getAttribute('data-src') || v.getAttribute('data-url') || v.getAttribute('data-video') || '';
      if (extra) add(extra, hlsRe.test(extra) ? 'hls' : 'video', vt);
    }
    var auds = document.querySelectorAll('audio');
    for (var i = 0; i < auds.length; i++) {
      if (auds[i].currentSrc) add(auds[i].currentSrc, 'audio', auds[i].getAttribute('title') || '');
      if (auds[i].src) add(auds[i].src, 'audio', auds[i].getAttribute('title') || '');
      var asrc = auds[i].querySelectorAll('source');
      for (var j = 0; j < asrc.length; j++) if (asrc[j].src) add(asrc[j].src, 'audio', '');
    }
    var metas = document.querySelectorAll('meta[property="og:video"], meta[property="og:video:url"], meta[property="og:video:secure_url"], meta[property="og:audio"], meta[name="twitter:player:stream"]');
    for (var i = 0; i < metas.length; i++) {
      var c = metas[i].getAttribute('content');
      if (c) add(c, hlsRe.test(c) ? 'hls' : 'video', '');
    }
    var links = document.querySelectorAll('a[href], area[href]');
    for (var i = 0; i < links.length && out.length < 16; i++) {
      var h = links[i].href || '';
      if (hlsRe.test(h)) add(h, 'hls', links[i].textContent || '');
      else if (extRe.test(h)) add(h, audRe.test(h) ? 'audio' : 'video', links[i].textContent || '');
    }
    var html = document.documentElement ? document.documentElement.innerHTML : '';
    var re = /(https?:\/\/[^"'\s\\<>]+\.m3u8(?:\?[^"'\s\\<>]*)?)/ig;
    var m; var guard = 0;
    while ((m = re.exec(html)) && guard < 10) { add(m[1], 'hls', ''); guard++; }
    return JSON.stringify(out.slice(0, 18));
  } catch (e) { return '[]'; }
})()
"""

    fun parseCandidates(json: String): List<Candidate> = runCatching {
        val arr = JSONArray(json)
        (0 until arr.length()).mapNotNull { i ->
            val o = arr.optJSONObject(i) ?: return@mapNotNull null
            val u = o.optString("u")
            if (u.isBlank()) return@mapNotNull null
            Candidate(u, o.optString("k").ifBlank { "video" }, o.optString("l"))
        }
    }.getOrDefault(emptyList())

    private fun sanitize(name: String): String {
        val clean = name.replace(Regex("[\\\\/:*?\"<>|\\r\\n]"), "_").trim().trim('.')
        return clean.ifBlank { "kaveh-download" }.take(80)
    }

    /** Builds a sensible file name for [url] with the right extension for its [kind]. */
    fun fileNameFor(url: String, kind: String, label: String, fallbackExt: String = ""): String {
        val bare = runCatching { URI(url).path }.getOrNull().orEmpty()
        val last = bare.substringAfterLast('/').substringBefore('?')
        val fromUrl = runCatching { java.net.URLDecoder.decode(last, "UTF-8") }.getOrDefault(last)
        val ext = when {
            fromUrl.contains('.') && fromUrl.substringAfterLast('.').length in 1..5 -> "." + fromUrl.substringAfterLast('.')
            fallbackExt.isNotBlank() -> fallbackExt
            kind == "audio" -> ".mp3"
            kind == "hls" -> ".ts"
            else -> ".mp4"
        }
        val base = if (label.isNotBlank() && !label.startsWith("http")) label else fromUrl.substringBeforeLast('.')
        val safeBase = sanitize(base.ifBlank { fromUrl.substringBeforeLast('.') }.ifBlank { "kaveh-video" })
        return safeBase + ext
    }

    /** Picks a free file in [dir], adding "-2", "-3", ... when a file with that name exists. */
    fun uniqueFile(dir: File, name: String): File {
        if (!dir.exists()) dir.mkdirs()
        var f = File(dir, name)
        if (!f.exists()) return f
        val dot = name.lastIndexOf('.')
        val stem = if (dot > 0) name.substring(0, dot) else name
        val ext = if (dot > 0) name.substring(dot) else ""
        var n = 2
        while (f.exists() && n < 500) {
            f = File(dir, "$stem-$n$ext")
            n++
        }
        return f
    }

    /** Decodes a data: URL (base64 or percent-encoded) and writes it to [out]. */
    fun saveDataUrl(dataUrl: String, out: File): Boolean = runCatching {
        val comma = dataUrl.indexOf(',')
        if (!dataUrl.startsWith("data:") || comma < 0) return false
        val meta = dataUrl.substring(5, comma)
        val payload = dataUrl.substring(comma + 1)
        val bytes = if (meta.contains(";base64", ignoreCase = true)) {
            Base64.decode(payload, Base64.DEFAULT)
        } else {
            java.net.URLDecoder.decode(payload, "UTF-8").toByteArray(Charsets.UTF_8)
        }
        out.parentFile?.mkdirs()
        FileOutputStream(out).use { it.write(bytes) }
        true
    }.getOrDefault(false)

    fun decodeBase64ToFile(b64: String, out: File): Boolean = runCatching {
        val bytes = Base64.decode(b64, Base64.DEFAULT)
        out.parentFile?.mkdirs()
        FileOutputStream(out).use { it.write(bytes) }
        true
    }.getOrDefault(false)

    private fun open(url: String, pageUrl: String, userAgent: String, cookie: String?): HttpURLConnection {
        val proxy = ir.kaveh.browser.browser.ProxyController.javaProxy()
        val c = (if (proxy != null) URL(url).openConnection(proxy) else URL(url).openConnection()) as HttpURLConnection
        c.instanceFollowRedirects = true
        c.connectTimeout = 20000
        c.readTimeout = 30000
        c.setRequestProperty("User-Agent", userAgent)
        if (pageUrl.isNotBlank()) c.setRequestProperty("Referer", pageUrl)
        if (!cookie.isNullOrBlank()) c.setRequestProperty("Cookie", cookie)
        c.setRequestProperty("Accept", "*/*")
        return c
    }

    private fun resolve(base: String, rel: String): String = runCatching {
        URI(base).resolve(rel).toString()
    }.getOrDefault(rel)

    private fun readText(c: HttpURLConnection): String {
        c.inputStream.use { return it.readBytes().toString(Charsets.UTF_8) }
    }

    /**
     * Downloads an HLS playlist: reads the master playlist (picks the highest-bandwidth
     * variant), then every segment in order and concatenates them into one file.
     * Encrypted (AES-128 / SAMPLE-AES) streams are rejected because the key handling differs
     * from ordinary files; the caller shows that message to the user.
     */
    fun downloadHls(
        playlistUrl: String,
        pageUrl: String,
        userAgent: String,
        cookie: String?,
        dir: File,
        preferredName: String,
        onProgress: (Int, Int) -> Unit,
        onDone: (File?, String?) -> Unit,
    ) {
        Thread {
            val main = Handler(Looper.getMainLooper())
            fun finish(file: File?, error: String?) = main.post { onDone(file, error) }
            try {
                var playlist = playlistUrl
                var text = open(playlist, pageUrl, userAgent, cookie).let { c ->
                    if (c.responseCode !in 200..299) throw IllegalStateException("HTTP ${c.responseCode}")
                    readText(c)
                }
                // Master playlist: choose the highest bandwidth variant.
                if (text.contains("#EXT-X-STREAM-INF", ignoreCase = true)) {
                    var bestUrl: String? = null
                    var bestBandwidth = -1L
                    val lines = text.lines()
                    var i = 0
                    while (i < lines.size) {
                        val line = lines[i].trim()
                        if (line.startsWith("#EXT-X-STREAM-INF", ignoreCase = true)) {
                            val bw = Regex("BANDWIDTH=(\\d+)").find(line)?.groupValues?.getOrNull(1)?.toLongOrNull() ?: 0L
                            var j = i + 1
                            while (j < lines.size && (lines[j].isBlank() || lines[j].trim().startsWith("#"))) j++
                            if (j < lines.size && bw > bestBandwidth) {
                                bestBandwidth = bw
                                bestUrl = resolve(playlist, lines[j].trim())
                            }
                        }
                        i++
                    }
                    val variant = bestUrl ?: throw IllegalStateException("no variant")
                    playlist = variant
                    text = open(playlist, pageUrl, userAgent, cookie).let { c ->
                        if (c.responseCode !in 200..299) throw IllegalStateException("HTTP ${c.responseCode}")
                        readText(c)
                    }
                }
                if (text.contains("#EXT-X-KEY", ignoreCase = true) &&
                    !text.contains("METHOD=NONE", ignoreCase = true)
                ) {
                    finish(null, "encrypted")
                    return@Thread
                }
                val segs = text.lines().map { it.trim() }
                    .filter { it.isNotBlank() && !it.startsWith("#") }
                    .map { resolve(playlist, it) }
                if (segs.isEmpty()) {
                    finish(null, "empty")
                    return@Thread
                }
                val ext = if (segs.first().contains(".m4s", true) || segs.first().contains(".mp4", true)) ".mp4" else ".ts"
                val out = uniqueFile(dir, preferredName.substringBeforeLast('.') + ext)
                FileOutputStream(out).use { fos ->
                    segs.forEachIndexed { index, seg ->
                        val conn = open(seg, pageUrl, userAgent, cookie)
                        if (conn.responseCode !in 200..299) throw IllegalStateException("HTTP ${conn.responseCode}")
                        conn.inputStream.use { input ->
                            val buf = ByteArray(64 * 1024)
                            while (true) {
                                val n = input.read(buf)
                                if (n <= 0) break
                                fos.write(buf, 0, n)
                            }
                        }
                        conn.disconnect()
                        onProgress(index + 1, segs.size)
                    }
                }
                finish(out, null)
            } catch (e: Exception) {
                finish(null, e.message ?: "failed")
            }
        }.start()
    }

    fun extensionForMime(mime: String?): String = when (mime?.lowercase(Locale.US)?.substringBefore(';')?.trim()) {
        "video/mp4" -> ".mp4"
        "video/webm" -> ".webm"
        "video/mp2t" -> ".ts"
        "video/quicktime" -> ".mov"
        "video/x-matroska" -> ".mkv"
        "audio/mpeg" -> ".mp3"
        "audio/mp4" -> ".m4a"
        "audio/ogg" -> ".ogg"
        "audio/wav", "audio/x-wav" -> ".wav"
        "audio/aac" -> ".aac"
        "image/jpeg" -> ".jpg"
        "image/png" -> ".png"
        "image/webp" -> ".webp"
        "image/gif" -> ".gif"
        "application/pdf" -> ".pdf"
        "application/zip" -> ".zip"
        else -> ""
    }

    /** Keeps only characters that are safe in a file name on Android's external storage. */
    fun safeName(name: String, fallback: String): String {
        val clean = name.replace(Regex("[\\\\/:*?\"<>|\\r\\n\\t]"), "_").trim().trim('.')
        return clean.ifBlank { fallback }.take(100)
    }

    fun mimeForKind(kind: String, fileName: String): String = when {
        fileName.endsWith(".mp4") -> "video/mp4"
        fileName.endsWith(".webm") -> "video/webm"
        fileName.endsWith(".ts") -> "video/mp2t"
        fileName.endsWith(".mp3") -> "audio/mpeg"
        fileName.endsWith(".m4a") -> "audio/mp4"
        kind == "audio" -> "audio/*"
        else -> "video/*"
    }

    fun extensionLower(fileName: String): String = fileName.substringAfterLast('.', "").lowercase(Locale.US)
}