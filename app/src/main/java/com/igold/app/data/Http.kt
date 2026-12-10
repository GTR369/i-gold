package com.igold.app.data

import java.io.ByteArrayOutputStream
import java.net.HttpURLConnection
import java.net.URL

/** 轻量 HTTP（GBK 解码，带国内行情站点需要的 Referer） */
object Http {
    private const val REFERER = "https://finance.sina.com.cn"
    private const val UA =
        "Mozilla/5.0 (Macintosh; Intel Mac OS X 10_15_7) AppleWebKit/605.1.15 (KHTML, like Gecko) Version/17.0 Safari/605.1.15"

    fun get(url: String, timeoutMs: Int = 8000): String {
        val conn = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = timeoutMs
            readTimeout = timeoutMs
            setRequestProperty("User-Agent", UA)
            setRequestProperty("Referer", REFERER)
            setRequestProperty("Accept", "*/*")
        }
        try {
            val code = conn.responseCode
            if (code !in 200..299) throw RuntimeException("HTTP $code")
            val bytes = conn.inputStream.use { input ->
                val buf = ByteArrayOutputStream()
                input.copyTo(buf)
                buf.toByteArray()
            }
            return String(bytes, charset("GBK"))
        } finally {
            conn.disconnect()
        }
    }
}