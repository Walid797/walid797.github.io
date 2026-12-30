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
    val friends = s("Play with friends", "بازی با دوستان")
    val yourName = s("Your name", "نام شما")
    val newTable = s("New table", "میز نو")
    val joinHint = s("Or paste the invite link or table code", "یا لینک دعوت یا کد میز را بگذارید")
    val join = s("Join", "رفتن سر میز")
    val back = s("Back", "برگشت")
    val waitingPlayers = s("Waiting for players", "در انتظار بازیکنان")
    val invite = s("Send the invite link", "فرستادن لینک دعوت")
    fun code(c: String) = s("Table code: $c", "کد میز: $c")
    val copied = s("Link copied", "لینک کاپی شد")
    val empty = s("Empty chair", "چوکی خالی")
    val addComputer = s("Add computer", "کامپیوتر بنشیند")
    val remove = s("Remove", "برداشتن")
    fun starting(n: Int) = s("Starting in $n", "آغاز تا ${num(n)}")
    val returnTable = s("Return to your table", "برگشت به میز خود")
    val connecting = s("Connecting…", "در حال پیوستن…")
    val me = s("Me", "من")
    val signIn = s("Sign in with Google", "ورود با گوگل")
    val signWhy = s("Sign in to keep your level, coins, missions and designs. It is the same account as on the website.", "برای نگه داشتن لیول، سکه، ماموریت‌ها و طرح‌ها وارد شوید. همان حساب سایت است.")
    val signFailed = s("Sign-in did not finish. Try again.", "ورود کامل نشد. دوباره کوشش کنید.")
    val retry = s("Try again", "دوباره")
    fun coinTable(n: Int) = s("Coin table: ${num(n)} coins each", "میز سکه‌دار: هر کس ${num(n)} سکه")
    fun accept(n: Int) = s("Join for ${num(n)} coins", "پذیرفتن با ${num(n)} سکه")
    val reconnecting = s("No connection, trying again…", "پیوند قطع است، دوباره کوشش می‌شود…")
    val leaveTitle = s("Leave the table?", "از میز می‌روید؟")
    val leaveText = s("A computer takes your chair.", "جای شما را کامپیوتر می‌گیرد.")
    val leave = s("Leave", "رفتن")
    val stay = s("Stay", "ماندن")
    val subIn = s("Computer plays", "کامپیوتر بازی کند")
    val waitingOthers = s("Waiting for the others", "منتظر دیگران")
    val chat = s("Say something", "چیزی بگویید")
    val typeMessage = s("Write a message", "پیام بنویسید")
    val sendIt = s("Send", "فرستادن")
    val quick = if (fa) listOf("آفرین!", "لطفاً سریع‌تر", "چه دست خوبی!", "این بار بخت یارت نبود", "لطفاً یک دقیقه صبر کنید", "سلام!", "موفق باشید!", "تشکر", "ببخشید", "من آماده‌ام", "یک بازی دیگر؟", "خیلی نزدیک بود!", "همین حالا برمی‌گردم", "خدا حافظ!")
    else listOf("Well played!", "Please hurry", "What a hand!", "Better luck next time", "One minute, please", "Hello!", "Good luck!", "Thank you", "Sorry", "I am ready", "One more game?", "That was close!", "I will be right back", "Goodbye!")
    fun error(code: String) = when (code) {
        "net" -> s("No internet connection", "انترنت وصل نیست")
        "full" -> s("This table is full", "این میز پر است")
        "gone" -> s("This table no longer exists", "این میز دیگر نیست")
        "name" -> s("Write your name first", "اول نام خود را بنویسید")
        "out" -> s("You were away too long; a computer took your chair", "دیر غایب بودید؛ کامپیوتر جای شما نشست")
        "kicked" -> s("The table leader removed you", "لیدر میز شما را برداشت")
        "slow" -> s("Too fast, wait a moment", "بسیار تند شد، کمی صبر کنید")
        "locked" -> s("Too late for Minus: someone is ready", "منفی دیگر نمی‌شود: یکی آماده شده")
        "late" -> s("Time is up", "وقت ختم شده")
        "few" -> s("Make at least three hands", "دست‌کم سه دست بسازید")
        "ban", "login", "login1" -> s("This table needs the website account", "این میز حساب سایت می‌خواهد")
        "left" -> s("You left the table", "از میز رفتید")
        else -> s("That did not work", "نشد")
    }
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
