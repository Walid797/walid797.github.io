package net.hoshmand.ramji

import androidx.compose.ui.graphics.vector.PathParser

/** یک سطر فهرست «من» که صفحه‌ای از سایت را باز می‌کند. */
data class MeLink(val page: String, val icon: String, val en: String, val fa: String, val who: String, val badge: String) {
    companion object {
        private val PAGE = Regex("[a-z]{2,12}")

        fun unpack(text: String?): List<MeLink>? {
            val rows = parse(text ?: return null)?.get("links").arr().mapNotNull { it.obj() }
            return rows.mapNotNull { x ->
                val page = x["page"].text().orEmpty()
                val icon = x["icon"].text().orEmpty()
                // تنها خوانده می‌شود، رسم نمی‌شود: این‌جا کتابخانه رسم شاید هنوز آماده نباشد
                val drawn = runCatching { PathParser().parsePathString(icon).toNodes() }.isSuccess
                if (!PAGE.matches(page) || icon.isEmpty() || !drawn) null
                else MeLink(page, icon, x["en"].text() ?: return@mapNotNull null, x["fa"].text() ?: return@mapNotNull null, x["who"].text().orEmpty(), x["badge"].text().orEmpty())
            }.ifEmpty { null }
        }

        /** تا نخستین بار که فهرست از سرور برسد؛ همان me.json سایت. */
        const val FIRST = """{"links":[{"page":"hist","icon":"M3.5 12a8.5 8.5 0 1 0 17 0a8.5 8.5 0 1 0 -17 0M12 7.500V12l3 2","en":"My last games","fa":"بازی‌های آخر من","who":"user"},{"page":"learn","icon":"M12 6.500C9.500 4.500 6.500 4.500 4 5v13.500c2.500-.5 5.500-.5 8 1.500 2.500-2 5.500-2 8-1.500V5c-2.500-.5-5.500-.5-8 1.500zM12 6.500V20","en":"How to play","fa":"آموزش بازی"},{"page":"blk","icon":"M3.5 12a8.5 8.5 0 1 0 17 0a8.5 8.5 0 1 0 -17 0M6 6l12 12","en":"Blocked players","fa":"مسدودشده‌ها","who":"user","badge":"blocked"},{"page":"panel","icon":"M4 20h16M7 16v-5M12 16V5M17 16V9","en":"Admin panel","fa":"پنل مدیر","who":"owner"},{"page":"reps","icon":"M6 21V4M6 5c4-2.500 7 2 12 0v9c-5 2-8-2.500-12 0","en":"Reports","fa":"گزارش‌ها","who":"owner","badge":"reports"},{"page":"cloud","icon":"M7 18.500a4.500 4.500 0 0 1-.500-8.970A6 6 0 0 1 18 10.500a4 4 0 0 1-.500 8zM12 16v-5M9.800 12.800L12 10.600l2.200 2.200","en":"Backup in Google Drive","fa":"پشتیبان در گوگل درایو","who":"drive","badge":"drive"}]}"""
    }
}

/** پاسخ گزیدن عکس. */
sealed interface Photo {
    data object None : Photo
    data object Bad : Photo
    class Picked(val data: String) : Photo
}
