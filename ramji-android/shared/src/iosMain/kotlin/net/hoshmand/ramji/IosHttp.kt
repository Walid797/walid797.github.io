@file:OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)

package net.hoshmand.ramji

import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.coroutines.suspendCancellableCoroutine
import platform.Foundation.NSHTTPURLResponse
import platform.Foundation.NSMutableURLRequest
import platform.Foundation.NSString
import platform.Foundation.NSURL
import platform.Foundation.NSURLSession
import platform.Foundation.NSUTF8StringEncoding
import platform.Foundation.create
import platform.Foundation.dataTaskWithRequest
import platform.Foundation.dataUsingEncoding
import platform.Foundation.setHTTPBody
import platform.Foundation.setHTTPMethod
import platform.Foundation.setValue

object IosHttp : Http {
    override suspend fun send(method: String, path: String, headers: Map<String, String>, body: String?): Reply =
        suspendCancellableCoroutine { done ->
            val request = NSMutableURLRequest(uRL = NSURL(string = "https://ramji.hoshmand.net$path"))
            request.setHTTPMethod(method)
            request.setTimeoutInterval(12.0)
            headers.forEach { (k, v) -> request.setValue(v, forHTTPHeaderField = k) }
            if (body != null) request.setHTTPBody((body as NSString).dataUsingEncoding(NSUTF8StringEncoding))
            val task = NSURLSession.sharedSession.dataTaskWithRequest(request) { data, response, error ->
                val http = response as? NSHTTPURLResponse
                if (error != null || http == null) done.resumeWithException(Exception(error?.localizedDescription ?: "no answer"))
                else {
                    val text = data?.let { NSString.create(data = it, encoding = NSUTF8StringEncoding) as String? }.orEmpty()
                    done.resume(Reply(http.statusCode.toInt(), text))
                }
            }
            done.invokeOnCancellation { task.cancel() }
            task.resume()
        }
}
