package net.hoshmand.ramji

import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** درخواست‌ها به سرور بازی؛ فقط HTTPS. */
class WebHttp(private val base: String = "https://ramji.hoshmand.net") : Http {
    override suspend fun send(method: String, path: String, headers: Map<String, String>, body: String?): Reply =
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
                c.outputStream.use { it.write(body.toByteArray()) }
            }
            val status = c.responseCode
            // بستن جریان، اتصال را برای پرسش بعدی باز نگه می‌دارد
            val stream = if (status < 400) c.inputStream else c.errorStream
            Reply(status, stream?.use { it.readBytes().decodeToString() }.orEmpty())
        }
}
