package net.hoshmand.ramji

/** متن‌های برنامه: انگلیسی و فارسی رسمی، همان واژه‌های سایت. */
class Strings(val fa: Boolean) {
    private fun s(en: String, f: String) = if (fa) f else en

    fun num(n: Int): String {
        val text = if (n < 0) "−${-n}" else "$n"
        return if (!fa) text else text.map { if (it in '0'..'9') '۰' + (it - '0') else it }.joinToString("")
    }

    val name = s("Ramji", "رامجی")
    val beta = s("Beta version", "نسخه آزمایشی")
    val play = s("Play the computer", "بازی با کامپیوتر")
    val resume = s("Continue the game", "ادامه بازی")
    val fresh = s("New game", "بازی نو")
    val goal = s("Play to", "بازی تا")
    val how = s("How to play", "طرز بازی")
    val close = s("Close", "بستن")
    val you = s("You", "شما")
    fun computer(n: Int) = s("Computer ${num(n)}", "کامپیوتر ${num(n)}")
    val arranging = s("Arranging", "در حال چیدن")
    val readyNow = s("Ready", "آماده")
    fun hand(n: Int) = (if (fa) listOf("دست اول", "دست دوم", "دست سوم", "دست چهارم", "دست پنجم")
    else listOf("Hand 1", "Hand 2", "Hand 3", "Hand 4", "Hand 5"))[n]
    val tapHint = s("Tap a card to put it in a hand", "روی کارت بزنید تا در دست بنشیند")
    val badHint = s("These three cards do not make a hand", "این سه کارت ترکیب درست نیست")
    fun extraHint(n: Int) = s("$n extra cards go to the middle", "${num(n)} کارت اضافه به میدان می‌رود")
    fun need(n: Int) = s(if (n == 1) "Pick 1 more card" else "Pick $n more cards", "${num(n)} کارت دیگر بچینید")
    fun ready(n: Int) = s("Ready with $n hands", "آماده‌ام با ${num(n)} دست")
    val waiting = s("Waiting", "در انتظار")
    fun minus(n: Int) = s("Minus $n", "منفی ${num(n)}")
    val again = s("Start over", "چیدن دوباره")
    val bySuit = s("Sort by suit", "ترتیب خال")
    val byRank = s("Sort by rank", "ترتیب عدد")
    val scores = s("Scores", "امتیازها")
    val home = s("Home", "خانه")
    fun takes(who: String, n: Int, me: Boolean) =
        if (fa) "$who ${if (me) "می‌برید" else "می‌برد"}: ${num(n)}+" else "$who ${if (me) "take" else "takes"} +$n"
    val hammer = s("Hammer! All five hands: 20", "چکش! هر پنج دست: ۲۰")
    val four = s("Four of a kind! 15", "چهاروالی! ۱۵")
    fun minusBy(who: String, n: Int) = s("$who: minus $n", "$who: منفی ${num(n)}")
    val skip = s("Skip", "رد کردن")
    fun round(n: Int) = s("Round $n", "دور ${num(n)}")
    val total = s("Total", "مجموع")
    val next = s("Next round", "دور بعد")
    val youWin = s("You win!", "شما بردید!")
    fun wins(who: String) = s("$who wins", "$who برنده شد")
    val rules = if (fa) listOf(
        "هر نفر ۱۷ کارت می‌گیرد و تا پنج دست سه‌کارتی می‌سازد؛ کم‌ترین تعداد سه دست است.",
        "قوت دست‌ها از قوی به ضعیف: افریل (سه عدد برابر)، روغن رامجی (۵-۳-۲ هم‌خال)، پی‌درپی هم‌خال، رامجی (۵-۳-۲)، پی‌درپی، فلاش (هم‌خال)، جوری (دو عدد برابر).",
        "دست اول ۱ امتیاز، دوم ۲، سوم ۳، چهارم ۴ و پنجم ۵ امتیاز دارد. در دست مساوی آخرین کسی که بازی کرده می‌برد.",
        "هر پنج دست: چکش، ۲۰ امتیاز. چهار دانه ۴، یا چهار دانه از دو عدد دیگر: چهاروالی، ۱۵ امتیاز و دور ختم می‌شود.",
        "اگر دست خوب ندارید، پیش از آماده شدن دیگران «منفی» بزنید.",
    ) else listOf(
        "Each player gets 17 cards and builds up to five hands of three cards; the minimum is three hands.",
        "Hands from strong to weak: Afril (three of a rank), Roghan Ramji (5-3-2 of one suit), suited run, Ramji (5-3-2), run, flush (one suit), Jori (a pair).",
        "The first hand is worth 1 point, then 2, 3, 4 and 5. In a tie, the last one who played wins.",
        "All five hands: hammer, 20 points. All four 4s, or four of a kind of two other ranks: 15 points and the round ends.",
        "With poor cards, press Minus before anyone else is ready.",
    )
}
