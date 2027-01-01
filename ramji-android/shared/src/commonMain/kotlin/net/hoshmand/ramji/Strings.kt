package net.hoshmand.ramji

/** متن‌های برنامه: انگلیسی و فارسی رسمی، همان واژه‌های سایت. */
class Strings(val fa: Boolean) {
    private fun s(en: String, f: String) = if (fa) f else en

    fun num(n: Int): String {
        val text = if (n < 0) "−${-n}" else "$n"
        return if (!fa) text else text.map { if (it in '0'..'9') '۰' + (it - '0') else it }.joinToString("")
    }

    val name = "Ramji"
    val play = s("Play the computer", "بازی با کامپیوتر")
    val resume = s("Continue the game", "ادامه بازی")
    val fresh = s("New game", "بازی نو")
    val goal = s("Play to", "بازی تا")
    val close = s("Close", "بستن")
    val you = s("You", "شما")
    fun computer(n: Int) = s("Computer ${num(n)}", "کامپیوتر ${num(n)}")
    val arranging = s("Arranging", "در حال چیدن")
    fun hand(n: Int) = (if (fa) listOf("دست اول", "دست دوم", "دست سوم", "دست چهارم", "دست پنجم")
    else listOf("Hand 1", "Hand 2", "Hand 3", "Hand 4", "Hand 5"))[n]
    fun need(n: Int) = s(if (n == 1) "Pick 1 more card" else "Pick $n more cards", "${num(n)} کارت دیگر بچینید")
    fun ready(n: Int) = s("Ready with $n hands", "آماده‌ام با ${num(n)} دست")
    val waiting = s("Waiting", "در انتظار")
    fun minus(n: Int) = s("Minus $n", "منفی ${num(n)}")
    val again = s("Start over", "چیدن دوباره")
    val bySuit = s("Sort by suit", "ترتیب خال")
    val byRank = s("Sort by rank", "ترتیب عدد")
    val scores = s("Scores", "امتیازها")
    fun takes(who: String, n: Int, me: Boolean) =
        if (fa) "$who ${if (me) "می‌برید" else "می‌برد"}: ${num(n)}+" else "$who ${if (me) "take" else "takes"} +$n"
    val hammer = s("Hammer! All five hands: 20", "چکش! هر پنج دست: ۲۰")
    val four = s("Four of a kind! 15", "چهاروالی! ۱۵")
    fun minusBy(who: String, n: Int) = s("$who: minus $n", "$who: منفی ${num(n)}")
    fun round(n: Int) = s("Round $n", "دور ${num(n)}")
    val total = s("Total", "مجموع")
    val next = s("Next round", "دور بعد")
    val youWin = s("You win!", "شما بردید!")
    fun wins(who: String) = s("$who wins", "$who برنده شد")
    val friends = s("Play with friends", "بازی با دوستان")
    val connecting = s("Connecting…", "در حال پیوستن…")
    val me = s("Me", "من")
    val signIn = s("Sign in with Google", "ورود با گوگل")
    val signFailed = s("Sign-in did not finish. Try again.", "ورود کامل نشد. دوباره کوشش کنید.")
    val retry = s("Try again", "دوباره")
    val reconnecting = s("No connection, trying again…", "پیوند قطع است، دوباره کوشش می‌شود…")
    val leave = s("Leave", "رفتن")
    val messages = s("Messages", "پیام‌ها")
    val typeMessage = s("Write a message", "پیام خود را بنویسید")
    val sendIt = s("Send", "ارسال")
    val emojiTo = s("Send emoji to", "ارسال ایموجی به")
    fun emojiFor(n: String) = s("Send an emoji to $n", "ایموجی برای $n")
    val everyone = s("Everyone", "همه")
    val emoji = s("Emoji", "ایموجی")
    val chat = s("Chat", "پیام")
    val sound = s("Game sounds", "صدای بازی")
    val voice = s("Voice", "صدا")

    // کارت بازیکن
    val player = s("Player", "بازیکن")
    val losses = s("Losses", "باخت")
    val computerCard = s("Computer player", "بازیکن کامپیوتری")
    val guestCard = s("Playing as a guest. No statistics.", "مهمان است و آمار ندارد.")
    val loading = s("Loading…", "در حال آوردن…")
    val cardFailed = s("The statistics did not load. Check the internet and tap the player again.", "آمار نیامد. انترنت را ببینید و دوباره روی بازیکن بزنید.")
    val activeTable = s("Active table", "میز فعال")
    val activeChair = s("Active chair", "چوکی فعال")
    val openChairs = s("Opened chairs", "چوکی‌های باز")
    fun mute(n: String) = s("Mute $n for me", "صدای $n را نشنوم")
    fun unmute(n: String) = s("Unmute $n", "صدای $n را بشنوم")
    fun makeLeader(n: String) = s("Make $n the leader", "لیدری را به $n بدهید")
    fun leaderAsked(n: String) = s("Asked $n. The answer comes within 30 seconds.", "از $n پرسیده شد. تا ۳۰ ثانیه جواب می‌آید.")
    fun friendIs(n: String) = s("$n is your friend", "$n دوست شماست")
    val friendAsked = s("Friend request sent", "درخواست دوستی فرستاده شد")
    fun friendAccept(n: String) = s("Accept $n as a friend", "پذیرفتن دوستی $n")

    // اتاق تماشاچی‌ها
    val room = s("Table", "میز")
    val leader = s("Leader", "لیدر")
    val mix = s("Everyone talks together", "همه با هم گپ بزنند")
    val mixWhy = s("Off: watchers talk only among themselves.", "خاموش: تماشاچی‌ها فقط میان خود گپ می‌زنند.")
    fun crowd(n: Int) = if (n == 0) s("Nobody is watching", "هنوز کسی تماشا نمی‌کند") else s("Watching: $n", "تماشاچی‌ها: ${num(n)}")
    val nextRound = s("Sits down next round", "از دور بعد می‌نشیند")
    val giveSeat = s("Give a seat", "بنشیند")
    val cancelSeat = s("Cancel seat", "لغو نشستن")
    val noSeat = s("No free seat", "جای خالی نیست")
    fun voice(on: Boolean) = if (on) s("Allow voice", "اجازه صدا") else s("Stop voice", "بستن صدا")
    val sendOut = s("Send out", "بیرون کردن")
    val letMeTalk = s("Let me talk", "می‌خواهم گپ بزنم")
    val letMePlay = s("I want to play", "می‌خواهم بازی کنم")
    val stopWatching = s("Stop watching", "پایان تماشا")
    val sentToLeader = s("Sent to the leader.", "به لیدر فرستاده شد.")
    val askLater = s("Please wait a little before asking again.", "کمی صبر کنید و بعد دوباره بپرسید.")
    val noSeatNow = s("There is no free seat now.", "اکنون جای خالی نیست.")
    fun wants(n: String, talk: Boolean) = if (talk) s("$n wants to talk.", "$n می‌خواهد گپ بزند.") else s("$n wants to play.", "$n می‌خواهد بازی کند.")
    fun offersLead(n: String) = s("$n wants to make you the leader of the table.", "$n می‌خواهد لیدری میز را به شما بدهد.")
    val yes = s("Yes", "بله")
    val no = s("No", "نه")
    val quick = if (fa) listOf("آفرین!", "لطفاً سریع‌تر", "چه دست خوبی!", "این بار بخت یارت نبود", "لطفاً یک دقیقه صبر کنید", "سلام!", "موفق باشید!", "تشکر", "ببخشید", "من آماده‌ام", "یک بازی دیگر؟", "خیلی نزدیک بود!", "همین حالا برمی‌گردم", "خدا حافظ!")
    else listOf("Well played!", "Please hurry", "What a hand!", "Better luck next time", "One minute, please", "Hello!", "Good luck!", "Thank you", "Sorry", "I am ready", "One more game?", "That was close!", "I will be right back", "Goodbye!")
    fun error(code: String) = when (code) {
        "full" -> s("This table already has three players.", "این میز سه بازیکن دارد و پر است.")
        "closed" -> s("This table is closed for watching.", "تماشای این میز بسته است.")
        "crowd" -> s("Five people are already watching.", "پنج نفر این میز را تماشا می‌کنند و جا نیست.")
        "gone" -> s("This table is no longer open.", "این میز دیگر باز نیست.")
        "busy" -> s("You have coins on another table. Finish that game or leave that table first.", "سکه شما روی میز دیگری است. نخست آن بازی را تمام کنید یا از آن میز بیرون شوید.")
        "busy1" -> s("All tables are full now. Please try again later.", "اکنون همه میزها پر است. کمی بعد دوباره کوشش کنید.")
        "poor" -> s("You do not have enough coins.", "سکه شما کافی نیست.")
        "login" -> arenaLogin
        "login1" -> s("This table is played with coins. Sign in with Google first.", "این میز با سکه بازی می‌شود. نخست با گوگل وارد شوید.")
        "slow" -> s("Too many tries. Please wait a few minutes.", "تلاش‌ها زیاد شد. چند دقیقه صبر کنید.")
        "name" -> s("Enter your name first", "نخست نام خود را بنویسید")
        "seat" -> s("You are no longer at this table.", "شما دیگر سر این میز نیستید.")
        "out" -> s("You were away too long, so the computer took your place at the table.", "مهلت شما تمام شد و کامپیوتر جای شما را سر میز گرفت.")
        "kicked" -> s("The leader ended your watching.", "لیدر تماشای شما را پایان داد.")
        "faded" -> s("The connection was lost, so watching ended.", "انترنت قطع شد و تماشا پایان یافت.")
        "none" -> s("Three players did not gather. Your coins are back.", "سه بازیکن جمع نشد. سکه شما برگشت.")
        "moved" -> s("You started a search somewhere else.", "جستجو را در جای دیگر آغاز کردید.")
        "locked" -> s("Too late for Minus: someone is ready", "منفی دیگر نمی‌شود: یکی آماده شده")
        "late" -> s("Time is up", "وقت ختم شده")
        "few" -> s("Make at least three hands", "دست‌کم سه دست بسازید")
        else -> s("No internet connection. Please try again.", "اینترنت وصل نیست. دوباره تلاش کنید.")
    }
    fun banned(ms: Long): String {
        // از یک روز بیشتر، رو به بالا (span در سایت)
        val left = if (ms > 86_400_000) ms + 86_400_000 - 60_000 else ms
        val days = (left / 86_400_000).toInt()
        val hours = (left % 86_400_000 / 3_600_000).toInt()
        val span = when {
            days > 0 -> s("$days day${if (days > 1) "s" else ""}", "${num(days)} روز")
            hours > 0 -> s("$hours hour${if (hours > 1) "s" else ""}", "${num(hours)} ساعت")
            else -> s("less than an hour", "کمتر از یک ساعت")
        }
        return s("Online play is closed for you for $span. You can play with the computer.", "بازی آنلاین برای شما $span بسته است. با کامپیوتر می‌توانید بازی کنید.")
    }

    // میدان‌های سکه
    val arenaLogin get() = s("Coin games need a Google account. Your account starts with 1,000 coins.", "بازی با سکه حساب گوگل می‌خواهد. حساب شما با ۱٬۰۰۰ سکه آغاز می‌شود.")
    val arenaTitle = s("Arenas", "میدان‌ها")
    fun arenaName(n: Int) = (if (fa) listOf("کلاسیک", "فیروزه", "زمرد", "رویال", "بلک گلد", "پرستیژ", "دایموند", "امپراتور")
    else listOf("Classic", "Turquoise", "Emerald", "Royal", "Black Gold", "Prestige", "Diamond", "Emperor"))[n - 1]
    fun arenaLook(n: Int) = (if (fa) listOf("قالین سرخ و چوب چهارمغز", "کاشی فیروزه‌ای و طلا", "زمرد و نقره", "لاجورد، طلا و لعل", "سنگ سیاه، آفتاب طلا و فیروزه", "مرمر سفید، یاقوت و طلا", "الماس و پلاتین", "طلا، مخمل و همه جواهرات")
    else listOf("Red carpet and walnut", "Turquoise tile and gold", "Emerald and silver", "Lapis, gold and ruby", "Black stone, gold sun and turquoise", "White marble, ruby and gold", "Diamond and platinum", "Gold, velvet and every jewel"))[n - 1]
    fun arenaOf(n: Int) = s("${arenaName(n)} arena", "میدان ${arenaName(n)}")
    fun toPoints(n: Int) = s("To $n points", "${num(n)} امتیازی")
    fun lengthNote(n: Int) = if (n == 50) s("Short, 15 level points", "بازی کوتاه، ۱۵ پوینت") else s("Full, 30 level points", "بازی کامل، ۳۰ پوینت")
    val entry = s("Entry", "ورودی")
    val firstGets = s("First place gets", "نفر اول می‌گیرد")
    val secondBack = s("Second place takes back", "نفر دوم پس می‌گیرد")
    val arenaNote = s("Second place gets the entry back, third gets nothing. If you leave during the game, your coins are lost.", "نفر دوم ورودی خود را پس می‌گیرد و نفر سوم چیزی نمی‌گیرد. اگر در میان بازی بیرون شوید، سکه شما برنمی‌گردد.")
    fun needCoins(n: Int) = s("You do not have enough coins. ${money(n)} more needed.", "سکه شما کافی نیست. ${money(n)} سکه دیگر لازم است.")
    /** ثانیه‌های مانده؛ از یک دقیقه به بالا ۱:۰۵. */
    fun looking(seconds: Int): String {
        if (seconds <= 0) return s("Looking for players…", "در جستجوی بازیکن…")
        val left = if (seconds > 59) "\u2066${num(seconds / 60)}:${num(seconds % 60).padStart(2, if (fa) '۰' else '0')}\u2069" else num(seconds)
        return s("Looking for players… $left", "در جستجوی بازیکن… $left")
    }
    val everyoneHere = s("Everyone is here. The game is starting.", "همه رسیدند. بازی آغاز می‌شود.")
    fun arenaRules(goal: Int, coins: Int) = s("To $goal points, entry ${money(coins)} coins", "${num(goal)} امتیازی، ورودی ${money(coins)} سکه")
    val computersCome = s("If no one comes in time, the computer takes the empty seats.", "اگر تا پایان زمان کسی نیاید، کمپیوتر جای خالی را می‌گیرد.")
    val onlyPeople = s("Only real players here. If three do not gather, your coins come back.", "اینجا فقط بازیکن واقعی می‌نشیند. اگر سه نفر جمع نشود، سکه شما برمی‌گردد.")
    val cancelSearch = s("Cancel and take the coins back", "لغو و پس گرفتن سکه")
    val searching = s("Searching", "در جستجو")
    val here = s("Ready", "آماده")
    val coinsBack = s("Your coins are back.", "سکه شما برگشت.")
    val unfinished = s("Your unfinished coin game has been opened.", "بازی سکه‌ای ناتمام شما باز شد.")

    // ساختن میز
    val withFriends = s("Table with friends", "میز با دوستان")
    val length = s("Game length", "طول بازی")
    val coinsTitle = s("Coins", "سکه")
    fun stakeKind(on: Boolean) = if (on) s("With stake", "با شرط") else s("Without stake", "بدون شرط")
    fun freePrize(goal: Int): String {
        val (a, b) = if (goal == 50) 100 to 50 else 200 to 100
        return s("Gift from us: first ${money(a)}, second ${money(b)} coins. At most 1,000 coins a day.", "جایزه از طرف ما: نفر اول ${money(a)} و نفر دوم ${money(b)} سکه. در روز تا ۱٬۰۰۰ سکه.")
    }
    val stakeAsk = s("How many coins does each player put in? Type the amount.", "هر نفر چند سکه بگذارد؟ خودتان بنویسید.")
    val stakeLogin = s("Playing for coins needs a Google account.", "بازی با سکه حساب گوگل می‌خواهد.")
    fun stakeRange(a: Int, b: Int) = s("Between ${money(a)} and ${money(b)} coins", "از ${money(a)} تا ${money(b)} سکه")
    val makeTable = s("Make the table", "ساختن میز")

    // میز انتظار
    val yourTable = s("Your table", "میز شما")
    fun youAre(n: String) = s("$n (you)", "$n (شما)")
    val putComputer = s("Computer", "کامپیوتر")
    val remove = s("Remove", "برداشتن")
    fun seated(n: Int) = s("$n of 3 seated", "${num(n)} از ۳ بازیکن")
    val tableFull = s("Table full, starting the game", "میز تکمیل شد؛ بازی آغاز می‌شود")
    val shareTable = s("Send table link", "ارسال لینک میز")
    val shareWhy = s("Anyone with this link can take a seat", "هر کس این لینک را داشته باشد می‌تواند سر میز بنشیند")
    val tableCopied = s("Table link copied. Send it to your friends.", "لینک میز کاپی شد. آن را برای دوستان خود بفرستید.")
    val quit = s("Leave table", "ترک میز")
    fun stakeRules(goal: Int, bet: Int) = if (bet > 0) s("To $goal points, each player puts in ${money(bet)} coins", "${num(goal)} امتیازی، هر نفر ${money(bet)} سکه می‌گذارد")
    else s("To $goal points, without stake", "${num(goal)} امتیازی، بدون شرط")
    fun accept(n: Int) = s("I accept, ${money(n)} coins", "قبول می‌کنم، ${money(n)} سکه")
    val acceptedNote = s("You accepted. If you leave before the start, your coins come back.", "قبول کردید. اگر پیش از آغاز بیرون شوید، سکه شما برمی‌گردد.")
    fun hasPaid(yes: Boolean) = if (yes) s("Accepted", "قبول کرد") else s("Not yet", "هنوز نه")
    val watching = s("Friends may watch", "دوستان تماشا کنند")
    val watchingWhy = s("Friends of the players, up to five. They never see hidden cards.", "دوستان بازیکن‌ها، تا پنج نفر. کارت پنهان را نمی‌بینند.")
    val callFriends = s("Invite online friends", "دعوت دوستان آنلاین")
    val inviteOne = s("Invite", "دعوت")
    val invited = s("Invited", "دعوت شد")

    // دوستان
    val friendLink = s("Friend link", "لینک دوستی")
    val howFriend = s("How do I add a friend?", "چطور دوست اضافه کنم؟")
    val friendId = s("Friend’s ID", "شناسه دوست")
    val search = s("Search", "جستجو")
    val friendPrize = s("A new friend signs in through your link and finishes 3 online games: you get 2,000 coins and they get 500. Up to 5 friends a day.", "دوست نوی که با لینک شما وارد شود و ۳ بازی آنلاین را تمام کند: ۲٬۰۰۰ سکه برای شما و ۵۰۰ سکه برای او. در روز تا ۵ دوست.")
    val nobody = s("Nobody has this ID. Check the digits.", "کسی با این شناسه یافت نشد. رقم‌ها را بررسی کنید.")
    val badId = s("An ID has 8 digits.", "شناسه ۸ رقم دارد.")
    val ownId = s("This is your own ID", "این شناسه خود شماست")
    val isFriend = s("Friend", "دوست شماست")
    val requestSent = s("Sent", "فرستاده شد")
    val acceptOne = s("Accept", "پذیرفتن")
    val addOne = s("Add friend", "افزودن دوست")
    val wants = s("Wants to be your friend", "می‌خواهد دوست شما شود")
    val decline = s("Decline", "رد کردن")
    val online = s("Online", "آنلاین")
    val offline = s("Offline", "آفلاین")
    fun status(on: Int) = when (on) { 2 -> s("At a table", "سر میز"); 0 -> offline; else -> online }
    val noFriends = s("No friends yet. Send your friend link.", "هنوز دوستی ندارید. لینک دوستی خود را بفرستید.")
    val watch = s("Watch", "تماشا")
    val linkCopied = s("Friend link copied.", "لینک دوستی کاپی شد.")
    val linkText = s("Be my friend on Ramji:", "در Ramji دوست من شوید:")
    val tableText = s("Join my Ramji table:", "به میز Ramji من بیایید:")
    val friendNeedsGoogle = s("Sign in to become friends.", "برای دوست شدن وارد حساب شوید.")
    fun asked(word: String) = when (word) {
        "none" -> s("This friend link does not work.", "این لینک دوستی کار نمی‌کند.")
        "already" -> s("You are already friends.", "از پیش دوست هستید.")
        "friends" -> s("You are now friends.", "اکنون دوست هستید.")
        "asked" -> s("Friend request sent", "درخواست دوستی فرستاده شد")
        "slow" -> error("slow")
        else -> null
    }
    fun invitedTo(n: String) = s("$n invites you to a table.", "$n شما را به میز دعوت می‌کند.")
    fun wantsFriend(n: String) = s("$n wants to be your friend.", "$n می‌خواهد دوست شما شود.")
    fun nowFriends(n: String) = s("You and $n are now friends.", "شما و $n اکنون دوست هستید.")
    /* صفحه «من» */
    val myId = s("My ID", "شناسه من")
    fun coins(n: Int) = s("${money(n)} coins", "${money(n)} سکه")
    val idCopied = s("ID copied.", "شناسه کاپی شد.")
    val changeFace = s("Change picture", "تغییر چهره")
    val rewards = s("Rewards & shop", "جایزه‌ها و فروشگاه")
    val missionsTab = s("Missions", "ماموریت‌ها")
    val changePhoto = s("Change photo", "تغییر عکس")
    val accountPhoto = s("Use account photo", "استفاده از عکس حساب")
    val badPhoto = s("This photo could not be used. Choose another one.", "این عکس قابل استفاده نیست. عکس دیگری انتخاب کنید.")
    val yourName = s("Your name", "نام شما")
    val save = s("Save", "ذخیره")
    val saved = s("Saved.", "ذخیره شد.")
    val language = s("Language", "زبان")
    val soundOn = s("Game sounds are on", "صدای بازی روشن است")
    val soundOff = s("Game sounds are off", "صدای بازی خاموش است")
    val cardSize = s("Card size", "اندازه کارت‌ها")
    val cardSmall = s("Small", "کوچک")
    val cardLarge = s("Large", "بزرگ")
    val showChairs = s("Show my opened chairs to others", "چوکی‌های بازم را به دیگران نشان بده")
    val googleAccount = s("Google account", "حساب گوگل")
    val connectGoogle = s("Also connect Google", "اتصال گوگل هم")
    val connected = s("Connected", "وصل است")
    val signOut = s("Sign out", "خروج")
    val leaveGuest = s("Leave guest", "خروج از مهمان")
    val deleteMe = s("Delete my account", "حذف حساب من")
    val deleteSure = s("Tap again to delete everything", "برای حذف همه چیز دوباره بزنید")
    val accountGone = s("Your account has been deleted.", "حساب شما حذف شد.")
    fun version(v: String) = s("Version $v", "نسخه ${v.map { if (it in '0'..'9') '۰' + (it - '0') else it }.joinToString("")}")
    fun levelNo(n: Int) = s("Level $n", "لیول ${num(n)}")
    fun levelName(n: Int) = (if (fa) listOf("جوری", "فلاش", "وند", "رامجی", "روغن رامجی", "افریل") else listOf("Jori", "Flush", "Wand", "Ramji", "Roghan Ramji", "Afril"))[(n - 1).coerceIn(0, 5)]
    fun title(n: Int) = (if (fa) listOf("تازه‌کار", "بازیکن", "ماهر", "استاد", "قهرمان", "افسانه") else listOf("Newcomer", "Player", "Skilled", "Master", "Champion", "Legend"))[(n - 1).coerceIn(0, 5)]
    fun points(n: Int) = s("$n points", "${num(n)} پوینت")
    val games = s("Games", "بازی")
    val wins = s("Wins", "برد")
    val winRate = s("Win rate", "درصد برد")
    val hammers = s("Hammers", "چکش")
    fun percent(n: Int) = s("$n%", "${num(n)}٪")
    val inviteTable = s("Invite to a table", "دعوت به میز")
    val unfriend = s("Remove friend", "حذف از دوستان")
    val unfriendSure = s("Tap again to remove", "برای حذف دوباره بزنید")

    // گزارش و مسدود کردن
    val reportOrBlock = s("Report or block", "گزارش یا مسدود کردن")
    fun reportOf(n: String) = s("Report or block $n", "گزارش یا مسدود کردن $n")
    val whatWrong = s("What is wrong?", "مشکل چیست؟")
    val reasons = listOf(
        "talk" to s("Rude messages or voice", "پیام یا صدای زشت"), "name" to s("Bad name", "نام نامناسب"),
        "photo" to s("Bad photo", "عکس نامناسب"), "cheat" to s("Cheating", "تقلب"),
    )
    val reported = s("Thank you. The report was sent.", "تشکر. گزارش فرستاده شد.")
    fun block(n: String) = s("Block $n", "مسدود کردن $n")
    val blockWhy = s("You are no longer friends, cannot invite each other, and you do not see or hear this player. They are not told.", "دیگر دوست نیستید، یکدیگر را دعوت نمی‌توانید و پیام و صدایش به شما نمی‌رسد. به او خبر داده نمی‌شود.")
    val blockSure = s("Tap again to block", "برای مسدود کردن دوباره بزنید")
    fun blocked(n: String) = s("$n is blocked.", "$n مسدود شد.")

    // رهنمای دوست شدن؛ <b> کلمه‌های برجسته است
    fun step(a: Int, b: Int) = s("$a of $b", "${num(a)} از ${num(b)}")
    val understood = s("I understand", "فهمیدم")
    val previous = s("Previous", "قبلی")
    val following = s("Next", "بعدی")
    val onYours = s("On your phone", "در گوشی شما")
    val onTheirs = s("On your friend’s phone", "در گوشی دوست شما")
    val topOfPage = s("At the top of the Friends page", "بالای صفحه دوستان")
    val someone = s("Sara", "سارا")
    fun addAs(n: String) = s("Add $n as a friend", "درخواست دوستی برای $n")
    val done = s("You are friends now", "حالا دوست هستید")
    val steps: List<List<String>> = if (fa) listOf(
        listOf("راه اول: لینک خود را بفرستید", "بالای صفحه دوستان روی <b>لینک دوستی</b> بزنید.", "آن را در واتساپ، مسنجر یا پیامک بفرستید.", "دوست شما لینک را باز می‌کند و با گوگل وارد می‌شود."),
        listOf("راه دوم: با شماره شناسه", "شناسه ۸ رقمی دوست خود را بپرسید. در صفحه <b>من</b> او نوشته است.", "آن را در خانه جستجوی صفحه دوستان بنویسید و <b>جستجو</b> را بزنید.", "روی <b>افزودن دوست</b> بزنید."),
        listOf("راه سوم: سر میز بازی", "وقتی سر یک میز هستید، روی عکس بازیکن بزنید.", "در کارتی که باز می‌شود، دکمه <b>درخواست دوستی</b> را بزنید."),
        listOf("قدم آخر: قبول کردن", "درخواست بالای صفحه دوستان دیده می‌شود.", "کسی که درخواست را گرفته، <b>✓</b> سبز را می‌زند.", "بعد می‌بینید دوست‌تان کی آنلاین است و او را به بازی دعوت می‌کنید."),
    ) else listOf(
        listOf("Way 1: send your link", "Tap <b>Friend link</b> at the top of the Friends page.", "Send it on WhatsApp, Messenger or SMS.", "Your friend opens it and signs in with Google."),
        listOf("Way 2: by ID number", "Ask your friend for their 8-digit ID. It is on their <b>Me</b> page.", "Write it in the box on the Friends page and tap <b>Search</b>.", "Tap <b>Add friend</b>."),
        listOf("Way 3: at the game table", "While you are at a table, tap the player’s photo.", "On the card that opens, tap <b>Add as a friend</b>."),
        listOf("Last step: accept", "A request appears at the top of the Friends page.", "Whoever receives it taps the green <b>✓</b>.", "Then you can see when your friend is online and invite them."),
    )

    // منو و ورود: همان واژه‌های سایت
    /** عدد با جداکننده هزار. */
    fun money(n: Int): String {
        val raw = n.toString()
        return raw.mapIndexed { i, c -> (if (i > 0 && (raw.length - i) % 3 == 0) (if (fa) "٬" else ",") else "") + (if (fa) ('۰' + (c - '0')) else c) }.joinToString("")
    }
    fun guest(n: Int) = s("Guest $n", "مهمان ${num(n)}")
    val asGuest = s("Play as a guest", "ورود به عنوان مهمان")
    val whyGoogle = s("With Google you have friends and your own ID.", "با گوگل، دوستان و شناسه خود را دارید.")
    val privacy = s("Privacy", "حریم خصوصی")
    val invitedBy = s("You are invited to a Ramji table.", "شما به یک میز Ramji دعوت شده‌اید.")
    val navPlay = s("Play", "بازی")
    val navFriends = s("Friends", "دوستان")
    val seatEmpty = s("Empty seat", "جای خالی")
    val learnStart = s("New here? Learn in one minute", "تازه آمده‌اید؟ در یک دقیقه یاد بگیرید")
    fun missions(a: Int, b: Int) = s("Today’s missions: $a of $b", "ماموریت‌های امروز: ${num(a)} از ${num(b)}")
    fun giftToday(n: Int) = s("Today’s gift: ${money(n)} coins", "جایزه امروز: ${money(n)} سکه")
    val take = s("Take it", "بگیرید")
    val giftTaken = s("100 coins are yours. The next gift comes in 24 hours.", "۱۰۰ سکه از شما شد. جایزه بعدی ۲۴ ساعت بعد است.")
    val whoOnline = s("Who is online?", "چه کسی آنلاین است؟")
    val tapToSeat = s("Tap to seat them", "بزنید تا بنشیند")
    val arenas = s("Coin arenas", "میدان‌های سکه")
    val arenasWhy = s("Play with coins and win coins", "با سکه بازی کنید و سکه ببرید")
    val friendsWhy = s("Open a table and send its link", "میز باز کنید و لینک آن را بفرستید")
    val openInvite = s("Open and invite", "باز کردن و دعوت")
    val soloShort = s("Computer", "با کامپیوتر")
    val soloGo = s("Continue", "ادامه بازی")
    fun unfinishedPc(total: List<Int>) = s("You have an unfinished game. You have ${total[0]} points, the computers ${total[1]} and ${total[2]}.", "یک بازی نیمه‌کاره دارید. امتیاز شما ${num(total[0])} است و کامپیوترها ${num(total[1])} و ${num(total[2])}.")
    val pcOld = s("Continue the previous game", "ادامه بازی قبلی")
    val pcNew = s("New game", "بازی جدید")
    val pcNo = s("Back", "بازگشت")
    val and = s(" and ", " و ")
    val nearby = s("Friends, no internet", "با دوستان، بدون انترنت")
    val invitesYou = s("Invites you to a table", "شما را به میز دعوت می‌کند")
    val sitDown = s("Join", "نشستن")
    val soon = s("This part is not in the beta app yet. It works on the website.", "این بخش هنوز در نسخه آزمایشی اپ نیست. در سایت کار می‌کند.")

    /* بازی بدون انترنت با دوستان؛ همان متن‌های سایت (nr… در app.js) */
    val nrSteps = if (fa) listOf(
        "یک گوشی هات‌سپات را روشن کند و دیگران به وای‌فای آن وصل شوند. اگر همه از قبل روی یک وای‌فای هستید، همان هم کار می‌کند.",
        "گوشی هات‌سپات‌دار «من میزبان هستم» را بزند و دیگران «من مهمان هستم» را.",
        "مهمان کد میزبان را بخواند، بعد میزبان کد مهمان را.",
    ) else listOf(
        "One phone turns on its hotspot. The others join its Wi-Fi. If you are all on the same Wi-Fi already, that works too.",
        "The hotspot phone taps “I am the host”. The others tap “I am a guest”.",
        "The guest scans the host’s code, then the host scans the guest’s code.",
    )
    val nrHost = s("I am the host", "من میزبان هستم")
    val nrGuest = s("I am a guest", "من مهمان هستم")
    val nrNo = s("No points or coins in this game. The cards stay private: each phone gets only its own hand.", "این بازی پوینت و سکه ندارد. کارت‌ها پنهان می‌ماند: به هر گوشی فقط دست خودش می‌رسد.")
    fun nrGo(n: String) = s("Continue the table with $n", "ادامه میز با $n")
    val nrGo0 = s("Continue the last table", "ادامه میز قبلی")
    val nrH1 = s("1. Your friend scans this code", "۱. دوست شما این کد را بخواند")
    val nrH1p = s("When your friend’s phone shows its own code, tap below.", "وقتی گوشی دوست شما کد خودش را نشان داد، دکمه پایین را بزنید.")
    val nrScan = s("Scan the friend’s code", "خواندن کد دوست")
    val nrH2 = s("2. Scan the friend’s code", "۲. کد دوست را بخوانید")
    val nrG1 = s("1. Scan the host’s code", "۱. کد میزبان را بخوانید")
    val nrG2 = s("2. Show this code to the host", "۲. این کد را به میزبان نشان دهید")
    val nrG2p = s("Keep this page open until it connects.", "همین صفحه را باز نگه دارید تا وصل شود.")
    val nrPrep = s("Making the code…", "کد ساخته می‌شود…")
    val nrAim = s("Point the camera at the code. If it is blurry, try another camera.", "دوربین را برابر کد بگیرید. اگر تار است، دوربین دیگری را بزنید.")
    val nrBack = s("Back", "پشت")
    val nrUltra = s("Wide", "پهن")
    val nrTele = s("Zoom", "زوم")
    val nrFront = s("Front", "جلو")
    val nrCamNo = s("That camera did not open.", "آن دوربین باز نشد.")
    val nrWrong = s("This code is not for this step.", "این کد برای این قدم نیست.")
    val nrCon = s("Connecting…", "در حال وصل شدن…")
    val nrCamH = s("The camera did not open", "دوربین باز نشد")
    val nrCam = s("Allow the camera for this game and try again. It only reads the code; no picture is kept.", "اجازه دوربین را به بازی بدهید و دوباره بزنید. دوربین فقط کد را می‌خواند و تصویری نگه داشته نمی‌شود.")
    val nrAgain = s("Try again", "دوباره")
    val nrFail = s("Did not connect", "وصل نشد")
    val nrFailP = s("All phones must be on the same hotspot. Check that and try again.", "همه گوشی‌ها باید روی همان هات‌سپات باشند. این را ببینید و دوباره امتحان کنید.")
    val nrOld = s("One phone has an older version. Open the game with internet once on every phone.", "یکی از گوشی‌ها نسخه قدیمی دارد. بازی را در هر گوشی یک بار با انترنت باز کنید.")
    val nrFull = s("This table is full.", "این میز پر است.")
    val nrOther = s("That was another table. Please join again.", "آن میز دیگری بود. لطفاً دوباره وصل شوید.")
    fun nrIn(n: String) = s("$n is connected", "$n وصل شد")
    val nrWait = s("Connected. The host starts the game.", "وصل شدید. میزبان بازی را آغاز می‌کند.")
    val nrAdd = s("Connect a friend", "وصل کردن یک دوست")
    fun nrOff(n: String) = s("$n is not connected", "$n وصل نیست")
    fun nrOffH(n: String) = s("The host $n is not connected", "میزبان، $n، وصل نیست")
    val nrRe = s("Connect again", "وصل دوباره")
    val nrQuit = s("If the host leaves, the game ends for everyone.", "اگر میزبان برود، بازی برای همه تمام می‌شود.")
    val nrEnd = s("The host closed the table.", "میزبان میز را بست.")
    val nrWin = s("A game without internet has no points or coins.", "بازی بدون انترنت پوینت و سکه ندارد.")
}
