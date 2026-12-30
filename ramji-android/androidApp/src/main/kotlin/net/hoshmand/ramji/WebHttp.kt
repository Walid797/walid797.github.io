package net.hoshmand.ramji

import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** عکس طرح‌ها: یک بار بارگیری می‌شود و در گوشی می‌ماند. */
class ArtFiles(private val cache: File, private val base: String = "https://ramji.hoshmand.net") {
    private fun file(path: String) = File(cache, "art" + path.replace('/', '_'))

    /** تنها از حافظه گوشی. */
    suspend fun saved(path: String): ByteArray? = withContext(Dispatchers.IO) { file(path).takeIf { it.length() > 0 }?.readBytes() }

    suspend fun load(path: String): ByteArray? = withContext(Dispatchers.IO) {
        val file = file(path)
        if (file.length() > 0) return@withContext file.readBytes()
        val c = URL(base + path).openConnection() as HttpURLConnection
        c.connectTimeout = 8_000
        c.readTimeout = 15_000
        c.instanceFollowRedirects = false
        if (c.responseCode != 200 || c.contentType?.startsWith("image/") != true) return@withContext null
        val bytes = c.inputStream.use { it.readBytes() }
        // نیمه‌کاره در حافظه نماند
        val part = File(file.path + ".part")
        part.writeBytes(bytes)
        part.renameTo(file)
        bytes
    }
}

/** درخواست‌ها به سرور بازی؛ فقط HTTPS. */
class WebHttp(private val base: String = "https://ramji.hoshmand.net") : Http {
    override suspend fun send(method: String, path: String, headers: Map<String, String>, body: String?): Reply =
        bytes(method, path, headers, body?.toByteArray()).let { Reply(it.status, it.body.decodeToString()) }

    override suspend fun bytes(method: String, path: String, headers: Map<String, String>, body: ByteArray?): Bytes =
        withContext(Dispatchers.IO) {
            val c = URL(base + path).openConnection() as HttpURLConnection
            c.requestMethod = method
            c.connectTimeout = 8_000
            c.readTimeout = 12_000
            c.instanceFollowRedirects = false
            c.useCaches = false
            headers.forEach { (k, v) -> c.setRequestProperty(k, v) }
            if (body != null) {
                c.doOutput = true
                c.outputStream.use { it.write(body) }
            }
            val status = c.responseCode
            // بستن جریان، اتصال را برای پرسش بعدی باز نگه می‌دارد
            val stream = if (status < 400) c.inputStream else c.errorStream
            Bytes(status, stream?.use { it.readBytes() } ?: ByteArray(0))
        }
}
