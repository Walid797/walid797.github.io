package net.hoshmand.ramji

import com.google.zxing.BinaryBitmap
import com.google.zxing.DecodeHintType
import com.google.zxing.RGBLuminanceSource
import com.google.zxing.common.HybridBinarizer
import com.google.zxing.qrcode.QRCodeReader
import java.awt.image.BufferedImage
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.util.Base64
import javax.imageio.ImageIO
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.JsonObject
import net.hoshmand.ramji.NearTest.Companion.dealt
import net.hoshmand.ramji.NearTest.Companion.until
import net.hoshmand.ramji.NearTest.Phone

/** بازی بدون انترنت میان اپ و صفحه‌های واقعی سایت (Chromium). تنها وقتی اجرا می‌شود که سرور آزمایشی روشن باشد. */
class NearWebTest {
    private class Pages(base: String, script: String) {
        private val p = ProcessBuilder("node", script, base).redirectError(ProcessBuilder.Redirect.INHERIT).start()
        private val out = p.inputStream.bufferedReader()
        private val into = p.outputStream.bufferedWriter()
        fun ask(line: String): String {
            into.write(line + "\n"); into.flush()
            while (true) {
                val r = out.readLine() ?: error("the browser is gone: $line")
                if (r.startsWith("= ")) return r.drop(2)
                if (r.startsWith("! ")) error("${line.take(40)}: $r")
                println("page: $r")
            }
        }
        fun state(n: String): JsonObject = parse(ask("state $n"))!!
        fun end() { p.destroy() }
    }
    private val base = System.getenv("RAMJI_SERVER")
    private val script = System.getenv("RAMJI_PAGES")?.replace("voice-pages", "near-pages")
    /** کد روی صفحه اپ، همان‌گونه که کشیده می‌شود: دوربین سایت این عکس را می‌بیند. */
    private fun Phone.picture(): String {
        val q = (near.page as NearPage.Code).squares
        val k = 8; val n = (q.size + 8) * k
        val im = BufferedImage(n, n, BufferedImage.TYPE_INT_RGB)
        for (y in 0 until n) for (x in 0 until n) im.setRGB(x, y, if (q.getOrNull(y / k - 4)?.getOrNull(x / k - 4) == true) 0 else 0xFFFFFF)
        return "data:image/png;base64," + Base64.getEncoder().encodeToString(ByteArrayOutputStream().also { ImageIO.write(im, "png", it) }.toByteArray())
    }
    /** عکس کد روی صفحه سایت، با همان خواننده‌ای که اپ اندروید دارد. */
    private fun seen(url: String): String {
        val im = ImageIO.read(ByteArrayInputStream(Base64.getDecoder().decode(url.substringAfter(','))))
        return QRCodeReader().decode(BinaryBitmap(HybridBinarizer(RGBLuminanceSource(im.width, im.height, im.getRGB(0, 0, im.width, im.height, null, 0, im.width)))), mapOf(DecodeHintType.TRY_HARDER to true)).text
    }
    private fun JsonObject.str(k: String) = get(k).text().orEmpty()
    private fun JsonObject.names() = get("seats").arr().map { it.text() }

    @Test fun `the app is the host, two phones have the site`() = runBlocking {
        if (base == null || script == null) return@runBlocking println("skipped: no test server")
        val web = Pages(base, script); val a = Phone("Ali")
        a.store.put("near.thumb", null)
        try {
            for (n in listOf("Sara", "Omid")) {
                web.ask("open $n")
                val before = a.near.shown
                a.on { if (a.near.playing) a.near.fix() else a.near.host(false) }
                until("a code for $n") { a.near.shown != before && a.near.page is NearPage.Code }
                val answer = seen(web.ask("guest $n ${a.picture()}"))
                a.on { (a.near.page as NearPage.Code).scan!!() }
                until("the camera") { a.near.page is NearPage.Scan }
                a.on { a.read(answer) }
                until("$n is connected") { a.near.page == null && !web.state(n)["pair"].flag() }
            }
            dealt("all have cards", { a.view }, { a.game!!.next(); for (n in listOf("Sara", "Omid")) web.ask("next $n") }) { a.view.stage == Stage.BUILD && listOf("Sara", "Omid").all { web.state(it).str("phase") == "build" } }
            assertEquals(listOf("Ali", "Sara", "Omid"), a.view.seats.map { it!!.name })
            assertEquals(listOf("Ali", "Sara", "Omid"), web.state("Sara").names())
            assertEquals("", web.ask("say Sara hello from the site"))
            until("the message") { a.game!!.said.any { it.text == "hello from the site" } }
            assertEquals("", a.game!!.write("سلام از اپ"))
            until("the site shows it") { web.state("Omid")["said"].arr().any { it.text().orEmpty().contains("سلام از اپ") } }

            // سایت از اپ قطع می‌شود و بی‌کد وصل می‌شود
            Thread.sleep(1500)
            web.ask("drop Sara")
            until("Sara is back without a code", 40) { runCatching { web.ask("say Sara again") }.getOrNull() == "" }
            until("everybody is here") { a.near.off.isEmpty() && a.view.seats.all { it!!.present } }

            a.ready()
            for (n in listOf("Sara", "Omid")) assertEquals("", web.ask("ready $n"))
            until("the result") { a.view.stage == Stage.REST && web.state("Sara").str("phase") == "rest" && web.state("Omid").str("phase") == "rest" }
            assertEquals(a.view.total, web.state("Omid")["tot"].arr().map { it.int() })
            a.game!!.next()
            for (n in listOf("Sara", "Omid")) assertEquals("", web.ask("next $n"))
            dealt("the next round", { a.view }, { a.game!!.next(); for (n in listOf("Sara", "Omid")) web.ask("next $n") }) { a.view.stage == Stage.BUILD && web.state("Omid").str("phase") == "build" }
            web.ask("quit Omid")
            until("a computer sits for Omid") { a.view.seats[2]!!.bot > 0 }
            a.game!!.leave()
            until("Sara is told") { runCatching { web.state("Sara") }.getOrNull()?.let { it["menu"].flag() && !it["play"].flag() } == true }
        } finally { runCatching { web.ask("bye") }; web.end(); a.end() }
    }

    @Test fun `the site is the host, the app and a site phone are guests`() = runBlocking {
        if (base == null || script == null) return@runBlocking println("skipped: no test server")
        val web = Pages(base, script); val b = Phone("Bahar")
        try {
            web.ask("open Hadi"); web.ask("open Omid")
            val one = seen(web.ask("host Hadi"))
            suspend fun join(code: String) {
                b.on { if (b.near.playing) b.near.fix() else b.near.join() }
                until("the camera") { b.near.page is NearPage.Scan }
                b.on { b.read(code) }
                until("an answer") { b.near.page is NearPage.Code && b.near.shown.startsWith("RL1|a|${code.split('|')[2]}") }
                web.ask("accept Hadi ${b.picture()}")
                until("the app is connected") { b.near.page == null && b.game != null && !web.state("Hadi")["pair"].flag() }
            }
            join(one)
            assertEquals(Stage.LOBBY, b.view.stage)
            val two = web.ask("more Hadi")
            web.ask("accept Hadi " + web.ask("guest Omid $two"))
            dealt("all have cards", { b.view }, { b.game!!.next(); for (n in listOf("Hadi", "Omid")) web.ask("next $n") }) { b.view.stage == Stage.BUILD && web.state("Omid").str("phase") == "build" }
            assertEquals(listOf("Bahar", "Omid", "Hadi"), b.view.seats.map { it!!.name })
            assertTrue(b.view.cards.size in 17..18)
            assertEquals("", b.game!!.write("hello from the app"))
            until("the site shows it") { web.state("Hadi")["said"].arr().any { it.text().orEmpty().contains("hello from the app") } }

            Thread.sleep(1500)
            b.gear.cut(1)
            until("the link is broken") { b.gear.opened == 0 }
            until("back without a code", 40) { b.gear.opened > 0 && b.game!!.write("back") == "" }

            b.ready()
            for (n in listOf("Hadi", "Omid")) assertEquals("", web.ask("ready $n"))
            until("the result") { b.view.stage == Stage.REST }
            assertEquals(web.state("Hadi")["tot"].arr().map { it.int() }, listOf(b.view.total[2], b.view.total[0], b.view.total[1]))
            assertTrue(b.view.result!!.hands.all { it.isNotEmpty() })
            web.ask("quit Hadi")
            until("the app is told") { b.game == null && b.state.note == Strings(false).nrEnd }
        } finally { runCatching { web.ask("bye") }; web.end(); b.end() }
    }
}
