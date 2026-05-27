package com.sitoappy.manager

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale

data class SiteMetadata(
    val title: String,
    val iconUrl: String?,
    val iconBitmap: Bitmap?
)

object IconFetcher {

    suspend fun fetch(siteUrl: String): SiteMetadata = withContext(Dispatchers.IO) {
        val html = fetchHtml(siteUrl) ?: return@withContext SiteMetadata(
            title = Uri.parse(siteUrl).host ?: siteUrl,
            iconUrl = null,
            iconBitmap = null
        )

        val title = extractTitle(html) ?: Uri.parse(siteUrl).host ?: siteUrl
        val iconUrl = findBestIconUrl(html, siteUrl)
        val iconBitmap = iconUrl?.let { downloadBitmap(it) }

        SiteMetadata(title = title, iconUrl = iconUrl, iconBitmap = iconBitmap)
    }

    private fun fetchHtml(url: String): String? = try {
        val conn = URL(url).openConnection() as HttpURLConnection
        conn.connectTimeout = 8000
        conn.readTimeout = 8000
        conn.setRequestProperty("User-Agent", "Mozilla/5.0 (Android) Chrome/120.0")
        conn.instanceFollowRedirects = true
        val text = conn.inputStream.bufferedReader(Charsets.UTF_8).use {
            it.readText().take(65536)
        }
        conn.disconnect()
        text
    } catch (e: Exception) { null }

    private fun extractTitle(html: String): String? {
        // Try application-name meta tag first (cleaner for web apps)
        val appName = Regex(
            """<meta[^>]+name=["']application-name["'][^>]+content=["']([^"']+)["']""",
            RegexOption.IGNORE_CASE
        ).find(html)?.groupValues?.getOrNull(1)?.trim()
        if (!appName.isNullOrBlank()) return appName

        val appName2 = Regex(
            """<meta[^>]+content=["']([^"']+)["'][^>]+name=["']application-name["']""",
            RegexOption.IGNORE_CASE
        ).find(html)?.groupValues?.getOrNull(1)?.trim()
        if (!appName2.isNullOrBlank()) return appName2

        // og:site_name
        val ogSite = Regex(
            """<meta[^>]+property=["']og:site_name["'][^>]+content=["']([^"']+)["']""",
            RegexOption.IGNORE_CASE
        ).find(html)?.groupValues?.getOrNull(1)?.trim()
        if (!ogSite.isNullOrBlank()) return ogSite

        // <title> tag
        return Regex("""<title[^>]*>([^<]+)</title>""", RegexOption.IGNORE_CASE)
            .find(html)?.groupValues?.getOrNull(1)?.trim()
            ?.replace(Regex("""\s*[-|–]\s*.+$"""), "") // Remove " - Site Name" suffix
            ?.trim()
    }

    private fun findBestIconUrl(html: String, baseUrl: String): String? {
        // Priority order for icons (larger/better quality first)
        val candidates = mutableListOf<Pair<Int, String>>()

        // apple-touch-icon (180x180, high quality)
        Regex("""<link[^>]+rel=["']apple-touch-icon["'][^>]+href=["']([^"']+)["']""", RegexOption.IGNORE_CASE)
            .findAll(html).forEach { candidates.add(180 to it.groupValues[1]) }
        Regex("""<link[^>]+href=["']([^"']+)["'][^>]+rel=["']apple-touch-icon["']""", RegexOption.IGNORE_CASE)
            .findAll(html).forEach { candidates.add(180 to it.groupValues[1]) }

        // icons with explicit sizes
        Regex("""<link[^>]+rel=["'][^"']*icon[^"']*["'][^>]+href=["']([^"']+)["'][^>]+sizes=["'](\d+)x\d+["']""", RegexOption.IGNORE_CASE)
            .findAll(html).forEach {
                val size = it.groupValues[2].toIntOrNull() ?: 0
                candidates.add(size to it.groupValues[1])
            }
        Regex("""<link[^>]+sizes=["'](\d+)x\d+["'][^>]+href=["']([^"']+)["'][^>]+rel=["'][^"']*icon[^"']*["']""", RegexOption.IGNORE_CASE)
            .findAll(html).forEach {
                val size = it.groupValues[1].toIntOrNull() ?: 0
                candidates.add(size to it.groupValues[2])
            }

        // any rel=icon
        Regex("""<link[^>]+rel=["'](?:icon|shortcut icon)["'][^>]+href=["']([^"']+)["']""", RegexOption.IGNORE_CASE)
            .findAll(html).forEach { candidates.add(32 to it.groupValues[1]) }

        // Pick the largest icon
        val bestIcon = candidates
            .filter { it.first > 0 && it.second.isNotBlank() }
            .maxByOrNull { it.first }
            ?.second

        if (bestIcon != null) return resolveUrl(baseUrl, bestIcon)

        // Fallback: /favicon.ico
        return try {
            val uri = Uri.parse(baseUrl)
            "${uri.scheme}://${uri.host}/favicon.ico"
        } catch (e: Exception) { null }
    }

    private fun resolveUrl(base: String, relative: String): String {
        if (relative.startsWith("http://") || relative.startsWith("https://")) return relative
        if (relative.startsWith("//")) {
            val scheme = Uri.parse(base).scheme ?: "https"
            return "$scheme:$relative"
        }
        return try {
            val baseUri = Uri.parse(base)
            if (relative.startsWith("/")) {
                "${baseUri.scheme}://${baseUri.host}$relative"
            } else {
                val basePath = baseUri.path?.substringBeforeLast("/") ?: ""
                "${baseUri.scheme}://${baseUri.host}$basePath/$relative"
            }
        } catch (e: Exception) { relative }
    }

    fun downloadBitmap(url: String): Bitmap? = try {
        val conn = URL(url).openConnection() as HttpURLConnection
        conn.connectTimeout = 6000
        conn.readTimeout = 6000
        conn.setRequestProperty("User-Agent", "Mozilla/5.0 (Android) Chrome/120.0")
        conn.instanceFollowRedirects = true
        val bitmap = BitmapFactory.decodeStream(conn.inputStream as InputStream)
        conn.disconnect()
        bitmap?.let { scaledToSquare(it, 192) }
    } catch (e: Exception) { null }

    private fun scaledToSquare(src: Bitmap, size: Int): Bitmap {
        val result = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(result)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

        val scaled = Bitmap.createScaledBitmap(src, size, size, true)
        canvas.drawBitmap(scaled, 0f, 0f, paint)
        return result
    }

    fun generateLetterIcon(name: String, size: Int = 192): Bitmap {
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val colors = intArrayOf(
            Color.parseColor("#1A73E8"), Color.parseColor("#34A853"),
            Color.parseColor("#EA4335"), Color.parseColor("#FBBC04"),
            Color.parseColor("#9C27B0"), Color.parseColor("#00ACC1"),
            Color.parseColor("#FF6D00"), Color.parseColor("#2E7D32")
        )
        val colorIdx = (name.firstOrNull()?.lowercaseChar()?.code ?: 0) % colors.size

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = colors[colorIdx] }
        canvas.drawRoundRect(RectF(0f, 0f, size.toFloat(), size.toFloat()), size * 0.2f, size * 0.2f, bgPaint)

        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = size * 0.45f
            textAlign = Paint.Align.CENTER
            isFakeBoldText = true
        }
        val letter = name.firstOrNull()?.uppercaseChar()?.toString() ?: "W"
        val y = (size / 2f) - ((textPaint.descent() + textPaint.ascent()) / 2f)
        canvas.drawText(letter, size / 2f, y, textPaint)

        return bitmap
    }

    fun domainFromUrl(url: String): String {
        return try {
            Uri.parse(url).host?.removePrefix("www.") ?: url
        } catch (e: Exception) { url }
    }
}
