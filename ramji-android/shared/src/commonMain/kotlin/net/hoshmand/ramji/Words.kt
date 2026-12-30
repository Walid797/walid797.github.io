package net.hoshmand.ramji

import kotlin.math.abs

/** نوشته‌های میز، حرف به حرف از T در app.js. [names] نام‌هایی که سر میز دیده می‌شود؛ جای ۰ خود شماست. */
class Words(val fa: Boolean, val watching: Boolean = false, private val names: List<String> = listOf("", "", "")) {
    private val all = Strings(fa)
    private fun s(en: String, f: String) = if (fa) f else en
    fun n(x: Int) = if (fa) all.num(abs(x)) else abs(x).toString()
    /** تماشاچی جای ۰ نیست: همه را با نام می‌خواند. */
    private fun mine(p: Int) = p == 0 && !watching
    private fun who(p: Int) = names[p]
    val and = s(" and ", " و ")

    val scores = s("Scores", "امتیازها")
    val sheet = s("Score sheet", "جدول امتیازها")
    val sheetHint = s("Tap a round to see who won each hand.", "برای دیدن برنده هر دست، روی دور آن بزنید.")
    val close = s("Close", "بستن")
    val quit = s("Leave table", "ترک میز")
    val sure = s("Are you sure?", "مطمئن هستید؟")
    val quitBet = s("If you leave, your coins are lost.", "اگر بیرون شوید، سکه شما برنمی‌گردد.")
    fun points(x: Int) = if (fa) (if (x < 0) "منفی ${n(x)}" else "${n(x)} امتیاز") else "${if (x < 0) "−" else ""}${abs(x)} ${if (abs(x) == 1) "point" else "points"}"
    /** منفی همیشه چپ عدد می‌ماند. */
    fun signed(x: Int) = if (x < 0) "\u2066−${n(x)}\u2069" else n(x)
    fun inRound(x: Int) = s("$x this round", "${n(x)} در این دور")
    fun hand(i: Int) = s("Hand ${i + 1}", "دست " + listOf("اول", "دوم", "سوم", "چهارم", "پنجم")[i])
    fun round(x: Int) = s("Round $x", "دور ${n(x)}")
    val live = s("In play", "در جریان")
    val noneYet = s("No hand has been played yet.", "هنوز دستی بازی نشده است.")
    val noHands = s("This round ended without playing the hands.", "این دور بدون بازی دست‌ها پایان یافت.")
    val noRounds = s("No round has finished yet.", "هنوز دوری پایان نیافته است.")
    val noHand = s("No hand", "بدون دست")
    fun sum(goal: Int) = s("Total of $goal", "مجموع از ${n(goal)}")
    val shuffling = s("Shuffling the cards", "در حال بُر زدن کارت‌ها")
    fun dealing(p: Int) = if (mine(p)) s("You are dealing", "شما کارت‌ها را توزیع می‌کنید") else s("${who(p)} is dealing", "${who(p)} کارت‌ها را توزیع می‌کند")
    val dealer = s("Dealer", "توزیع‌کننده")
    val field = s("Field card", "کارت میدان")
    fun fieldTo(p: Int) = if (mine(p)) s("goes to you", "به شما رسید") else s("goes to ${who(p)}", "به ${who(p)} رسید")
    val four = s("Four 4s", "چهاروالی")
    val four2 = s("Four of a kind", "چهاروالی")
    fun fourBy(p: Int) = s("${who(p)} ${if (mine(p)) "score" else "scores"} 15 points", "${who(p)} ۱۵ امتیاز ${if (mine(p)) "گرفتید" else "گرفت"}")
    val arranging = s("Arranging", "در حال چیدن")
    val arrangeMe = s("Arrange your hands", "دست‌ها را بچینید")
    fun readyWith(x: Int) = s("Ready, $x hands", "آماده، ${n(x)} دست")
    val byRank = s("Sort by rank", "ترتیب عددی")
    val bySuit = s("Sort by suit", "ترتیب خال")
    val clear = s("Start over", "چیدن دوباره")
    fun bad(i: Int) = s("${hand(i)} is not valid", "${hand(i)} معتبر نیست")
    val badTip = s("Not a set, sequence, flush or pair", "این سه کارت، ترکیب معتبری نیست")
    fun need(x: Int) = s("Place $x more ${if (x == 1) "card" else "cards"}", "${n(x)} کارت دیگر بچینید")
    fun part(i: Int) = s("Fill or empty hand ${i + 1}", "${hand(i)} را کامل یا خالی کنید")
    fun go(x: Int) = s("Ready with $x hands", "آماده‌ام با ${n(x)} دست")
    val moved = s("Hands reordered, strongest first", "دست‌ها از قوی به ضعیف مرتب شد")
    val optional = s("Hands 4 and 5 are optional", "دست چهارم و پنجم اختیاری است")
    fun extra(x: Int) = s("$x spare cards go to the field", "${n(x)} کارت اضافه به میدان می‌رود")
    val tip = s("Tap a card or drag it", "روی کارت بزنید یا آن را بکشید")
    fun minus(x: Int) = s("Minus $x", "منفی ${n(x)}")
    fun minusTip(x: Int) = s("The round ends and you lose $x points", "دور پایان می‌یابد و ${n(x)} امتیاز از شما کم می‌شود")
    val minusOff = s("Minus closed", "منفی بسته شد")
    fun minusShut(p: Int) = s("${who(p)} dropped spare cards, so minus is closed", "${who(p)} کارت‌های اضافه را گذاشت؛ منفی بسته شد")
    val minusNote = s("Minus", "منفی")
    val waiting = s("Waiting for the others", "در انتظار دیگران")
    val timeUp = s("Time is up", "زمان به پایان رسید")
    fun kept(x: Int) = if (fa) "${n(x)} دست معتبر شما پذیرفته شد" else if (x == 1) "Your one valid hand was kept" else "Your $x valid hands were kept"
    val allReady = s("Everyone is ready", "هر سه آماده‌اند")
    fun waitFor(l: String) = s("Waiting for $l", "در انتظار $l")
    val ready = s("ready", "آماده")
    fun opens(p: Int) = if (mine(p)) s("You open first", "شما نخست کارت‌ها را نشان می‌دهید") else s("${who(p)} opens first", "${who(p)} نخست کارت‌ها را نشان می‌دهد")
    val nobody = s("Nobody has a hand", "هیچ‌کس دستی ندارد")
    val folded = s("Folded", "بدون دست")
    fun gets(p: Int) = s("The points go to ${if (mine(p)) "you" else who(p)}", "امتیاز به ${who(p)} رسید")
    fun tie(p: Int) = if (mine(p)) s("Tie: you played last and win", "مساوی؛ ${who(p)} آخر بازی کردید و بردید") else s("Tie: ${who(p)} played last and wins", "مساوی؛ ${who(p)} آخر بازی کرد و برد")
    fun won(p: Int) = if (mine(p)) s("You win", "${who(p)} بردید") else s("${who(p)} wins", "${who(p)} برد")
    val hammer = s("Hammer", "چکش")
    fun hammerBy(p: Int) = s("${who(p)} won all five hands: 20 points", "${who(p)} هر پنج دست را ${if (mine(p)) "بردید" else "برد"}: ۲۰ امتیاز")
    fun over(x: Int) = s("Round $x is over", "دور ${n(x)} پایان یافت")
    fun winner(top: List<Int>): String {
        val l = top.joinToString(and) { who(it) }
        val me = top.size == 1 && mine(top[0])
        return s("$l ${if (top.size > 1 || me) "win" else "wins"} the game", "$l برنده ${if (top.size > 1) "شدند" else if (me) "شدید" else "شد"}")
    }
    val again = s("Ready for a new game", "آماده‌ام، بازی تازه")
    fun againFor(coins: Int) = s("Play again, entry ${all.money(coins)}", "بازی دوباره، ورودی ${all.money(coins)}")
    val next = s("Ready for the next round", "آماده‌ام، دور بعدی")
    fun minusTitle(p: Int, x: Int) = if (mine(p)) s("Minus $x for you", "منفی ${n(x)} برای شما") else s("Minus $x for ${who(p)}", "منفی ${n(x)} برای ${who(p)}")
    fun minusBy(p: Int) = if (mine(p)) s("The others score 0 this round", "دیگران در این دور امتیازی نگرفتند") else s("${who(p)} ended the round. Nobody else scores.", "${who(p)} دور را پایان داد؛ دیگران امتیازی نگرفتند")
    val away = s("Offline", "آفلاین")
    fun you(name: String) = s("$name (you)", "$name (شما)")
    val to50 = s("To 50", "تا ۵۰")
    val watch = s("Watching", "در حال تماشا")
    val lastMinute = s("Last minute: press the button, or you leave the table.", "یک دقیقه آخر: دکمه را بزنید، وگرنه از میز خارج می‌شوید.")
    fun awayBet(p: Int) = s("${who(p)} lost the connection. They have 2 minutes to return.", "اتصال ${who(p)} قطع شد. تا ۲ دقیقه فرصت دارد برگردد.")
    fun awayTap(p: Int) = s("${who(p)} lost the connection. Tap their picture to let the computer play.", "اتصال ${who(p)} قطع شد. برای بازی کردن کامپیوتر به جای او، روی عکسش بزنید.")
    fun subAsk(p: Int) = s("Tap again: the computer plays until ${who(p)} returns.", "دوباره بزنید: تا برگشت ${who(p)} کامپیوتر بازی می‌کند.")
    fun subbed(name: String) = s("The computer plays until $name returns.", "تا برگشت $name، کامپیوتر به جای او بازی می‌کند.")
    fun cameBack(name: String) = s("$name is back.", "$name برگشت.")
    fun left(name: String) = s("$name left. The computer plays on.", "$name رفت؛ کامپیوتر به جای او بازی می‌کند.")
    fun outOfTime(name: String) = s("$name ran out of time and left the table. The computer takes over.", "مهلت $name تمام شد و از میز خارج شد. کامپیوتر به جای او بازی می‌کند.")

    // صفحه پایان بازی
    val youWin = s("You win!", "شما بردید!")
    fun wins(l: String, many: Boolean) = s("$l ${if (many) "win" else "wins"}!", "$l ${if (many) "بردند" else "برد"}!")
    fun score(x: Int) = s("Score ${signed(x)}", "امتیاز بازی ${signed(x)}")
    fun plus(x: Int) = s("+$x points", "${n(x)}+ پوینت")
    val noPoints = s("No points", "بدون پوینت")
    val computerPoints = s("computer points", "پوینت کامپیوتر")
    val winGuest = s("Sign in with Google to collect points and levels.", "برای گرفتن پوینت و لیول، با گوگل وارد شوید.")
    val winAlone = s("Points need at least two people at the table.", "برای پوینت، دست‌کم دو آدم باید سر میز باشند.")
    val menu = s("Menu", "منو")
    fun placed(i: Int) = if (fa) listOf("شما اول شدید", "شما دوم شدید", "شما سوم شدید")[i] else listOf("You came first", "You came second", "You came third")[i]
    fun betLine(score: Int, points: Int) = s("${signed(score)} points", "${signed(score)} امتیاز") + if (points > 0) s(", $points level points", "، ${n(points)} پوینت") else ""
    val onlyComputers = s("Against computers only: coins, but no level points.", "همه حریفان کمپیوتر بودند: سکه می‌گیرید، ولی پوینت نه.")
    val lineSecond = s("Second place", "مقام دوم")
    val lineWin = s("Winning the game", "برد بازی")
    val missions = s("Missions", "ماموریت‌ها")
    val coinLimit = s("You reached today’s coin limit.", "به سقف سکه امروز رسیدید.")
    fun newLevel(x: Int) = s("New level: $x", "لیول نو: ${n(x)}")
    fun level(x: Int) = if (fa) listOf("جوری", "فلاش", "وند", "رامجی", "روغن رامجی", "افریل")[x - 1] else listOf("Jori", "Flush", "Wand", "Ramji", "Roghan Ramji", "Afril")[x - 1]
    fun toGo(x: Int, level: String) = s("$x points to $level", "${n(x)} پوینت تا $level")
    val topLevel = s("Highest level reached", "به بالاترین لیول رسیدید")
    fun total(x: Int) = s("$x points", "${n(x)} پوینت")
    val rewards = s("New rewards", "جایزه‌های نو")
    fun title(x: Int) = if (fa) listOf("تازه‌کار", "بازیکن", "ماهر", "استاد", "قهرمان", "افسانه")[x - 1] else listOf("Newcomer", "Player", "Skilled", "Master", "Champion", "Legend")[x - 1]
}
