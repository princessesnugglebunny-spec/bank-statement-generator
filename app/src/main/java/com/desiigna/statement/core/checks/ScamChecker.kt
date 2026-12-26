package com.desiigna.statement.core.checks

data class ScamSignal(
    val id: String,
    val level: Int,
    val title: String,
    val why: String,
    val ranges: List<IntRange> = emptyList(),
)

enum class ScamVerdict(val heading: String, val summary: String) {
    LOW("Looks ordinary", "Nothing here matches known scam patterns. Stay alert — scammers change wording often."),
    MID("Be careful with this one", "Some parts match common scam tricks. Check with the company yourself before doing anything it asks."),
    HIGH("This looks like a scam", "Several things match known scams. Don't tap links, reply, or call numbers in it."),
}

data class ScamReport(
    val signals: List<ScamSignal>,
    val verdict: ScamVerdict,
    val score: Int,
    val brands: List<String>,
    val linkCount: Int,
)

internal data class AuBrand(
    val name: String,
    val pattern: Regex,
    val domains: List<String>,
    val noLinks: Boolean = false,
)

/**
 * Australian scam-text checker ported from `scam-text-checker` (Second Look):
 * 18 hand-written text rules plus link/brand analysis. Runs entirely on-device.
 * It cannot prove a message is safe.
 */
object ScamChecker {
    private val BRANDS = listOf(
        AuBrand("myGov", Regex("""\bmy\s?gov\b""", RegexOption.IGNORE_CASE), listOf("my.gov.au", "servicesaustralia.gov.au"), noLinks = true),
        AuBrand("the ATO", Regex("""\b(ATO|australian taxation office|tax office)\b""", RegexOption.IGNORE_CASE), listOf("ato.gov.au"), noLinks = true),
        AuBrand("Services Australia", Regex("""\b(centrelink|medicare|services australia)\b""", RegexOption.IGNORE_CASE), listOf("servicesaustralia.gov.au", "my.gov.au"), noLinks = true),
        AuBrand("Australia Post", Regex("""\b(aus\s?post|australia post|startrack)\b""", RegexOption.IGNORE_CASE), listOf("auspost.com.au", "startrack.com.au")),
        AuBrand("Linkt", Regex("""\b(linkt|e-?toll|toll road|unpaid toll)s?\b""", RegexOption.IGNORE_CASE), listOf("linkt.com.au")),
        AuBrand("a toll or transport agency", Regex("""\b(transport for nsw|service nsw|revenue nsw|vicroads|myki|opal)\b""", RegexOption.IGNORE_CASE), listOf("nsw.gov.au", "vic.gov.au", "transport.vic.gov.au", "opal.com.au")),
        AuBrand("CommBank", Regex("""\b(commbank|commonwealth bank|netbank)\b""", RegexOption.IGNORE_CASE), listOf("commbank.com.au")),
        AuBrand("NAB", Regex("""\bNAB\b"""), listOf("nab.com.au")),
        AuBrand("Westpac", Regex("""\bwestpac\b""", RegexOption.IGNORE_CASE), listOf("westpac.com.au")),
        AuBrand("ANZ", Regex("""\bANZ\b"""), listOf("anz.com", "anz.com.au")),
        AuBrand("Telstra", Regex("""\btelstra\b""", RegexOption.IGNORE_CASE), listOf("telstra.com.au", "telstra.com")),
        AuBrand("Optus", Regex("""\boptus\b""", RegexOption.IGNORE_CASE), listOf("optus.com.au")),
        AuBrand("PayPal", Regex("""\bpaypal\b""", RegexOption.IGNORE_CASE), listOf("paypal.com")),
        AuBrand("Netflix", Regex("""\bnetflix\b""", RegexOption.IGNORE_CASE), listOf("netflix.com")),
        AuBrand("Amazon", Regex("""\bamazon\b""", RegexOption.IGNORE_CASE), listOf("amazon.com.au", "amazon.com")),
    )

    private const val ALL_TLDS = "com|au|net|org|info|top|xyz|icu|vip|cc|live|click|link|shop|buzz|cyou|sbs|cfd|online|site|store|life|win|rest|bond|lol|mom|club|work|quest|pw|tk|ml|ga|cf|gq|io|co|ly|me|app|to|id|at|gd|de|uk|us|cn|ru|in"
    private val URL_REGEX = Regex("""\b((?:https?://)?(?:www\.)?(?:[a-z0-9](?:[a-z0-9-]{0,61}[a-z0-9])?\.)+(?:$ALL_TLDS)\b(?:[:/?#][^\s<>"')\]]*)?|https?://\d{1,3}(?:\.\d{1,3}){3}(?:[:/][^\s]*)?)""", RegexOption.IGNORE_CASE)
    private val SHORTENERS = listOf("bit.ly", "tinyurl.com", "t.co", "cutt.ly", "is.gd", "rb.gy", "shorturl.at", "t.ly", "ow.ly", "goo.gl", "s.id", "tiny.cc", "rebrand.ly", "bl.ink", "v.gd", "qrco.de")
    private val CHEAP_TLDS = setOf("top", "xyz", "icu", "vip", "cc", "live", "click", "link", "shop", "buzz", "cyou", "sbs", "cfd", "info", "online", "site", "store", "life", "win", "rest", "bond", "lol", "mom", "club", "work", "quest", "pw", "tk", "ml", "ga", "cf", "gq")
    private val BRAND_TOKENS = listOf("mygov", "ato", "auspost", "linkt", "etoll", "medicare", "centrelink", "servicesaustralia", "commbank", "netbank", "westpac", "nab", "anz", "telstra", "optus", "paypal", "netflix", "amazon", "startrack", "myki", "opal", "servicensw", "revenuensw")
    private val IP_HOST = Regex("""^\d{1,3}(\.\d{1,3}){3}$""")
    private val NEVER_SHARE = Regex("""\b(never|don't|do\s+not)\s+share\b""", RegexOption.IGNORE_CASE)
    private val AU_MOBILE = Regex("""^(\+?61|0)4\d{8}$""")

    private data class Rule(val id: String, val level: Int, val title: String, val why: String, val regex: Regex)

    private fun rule(id: String, level: Int, title: String, why: String, pattern: String): Rule =
        Rule(id, level, title, why, Regex(pattern, RegexOption.IGNORE_CASE))

    private val RULES = listOf(
        rule("family", 3, "“New number” family message", "Texts claiming a new/broken phone from an unknown number are a known scam. Call your family member on the number you already have.", """\b(new|my new)\s+(phone\s+)?number\b|\b(lost|broke|dropped|smashed)\s+my\s+phone\b|\bphone\s+(is\s+)?(broken|smashed)\b|\bsave\s+this\s+(new\s+)?number\b"""),
        rule("himum", 1, "Opens with “Hi Mum” or “Hi Dad”", "Fine if it's from your kid's saved number. From an unknown number, call them on the number you already have before doing anything.", """\b(hi|hey|hello)\s+(mum|mom|dad|mummy|daddy|nan|grandma)\b"""),
        rule("bankchange", 3, "Asks you to pay into new bank details", "“Our bank details have changed” is how payment redirection scams work. Check by calling the business on a number you already had.", """\b(new|updated|changed|change of|different)\s+(bank(ing)?|account|payment)\s+(details|account|information|info)\b|\b(bank|account)\s+details\s+(have\s+)?(changed|been\s+updated)\b|\bnew\s+(BSB|account number)\b"""),
        rule("investment", 3, "Promises investment returns", "Guaranteed or very high returns, crypto trading platforms and “AI trading bots” are among the costliest scam types in Australia.", """\bguaranteed\s+(returns?|profits?|income)\b|\b(crypto|bitcoin|btc|usdt|ethereum|forex)\b|\btrading\s+(platform|bot|signals?|account)\b|\b(double|triple)\s+your\s+(money|investment)\b|\b\d{1,3}\s?%\s+(returns?|profit|per\s+(day|week|month))\b|\bpassive\s+income\b|\brisk[-\s]?free\b"""),
        rule("remote", 3, "Asks you to install a remote access app", "Apps like AnyDesk and TeamViewer let a stranger control your phone or computer. Banks, telcos and the government won't ask you to install one.", """\b(anydesk|teamviewer|quick\s?support|ultraviewer|rustdesk|supremo|screen\s?share|remote\s+access|remote\s+desktop)\b"""),
        rule("giftcard", 3, "Wants payment in gift cards or crypto", "Real businesses and government agencies don't take payment in gift cards, crypto or through a Bitcoin ATM.", """\b(gift\s?cards?|itunes\s+cards?|apple\s+cards?|google\s+play\s+cards?|steam\s+cards?|vouchers?\s+code|bitcoin\s+atm|crypto\s+atm)\b"""),
        rule("creds", 3, "Asks for passwords, PINs or codes", "No real organisation will ask you to send your password, PIN, card number or a one-time code by text, email or over the phone.", """\b(verify|confirm|update|re-?enter|validate)\s+(your\s+)?(account|identity|details|information|card|payment\s+details|login)\b|\b(send|reply\s+with|give\s+us|provide)\s+(us\s+)?(your\s+)?(password|pin|code|one[-\s]time\s+code|otp|card\s+(number|details))\b|\bcard\s+details\b|\bsecurity\s+questions?\b"""),
        rule("moneyask", 2, "Asks you to send or transfer money", "A request to move money is where most scams end up. Check who is really asking, on a number or channel you already trust.", """\b(can|could)\s+you\s+(please\s+)?(help\s+me\s+out|pay|transfer|send|lend|cover)\b|\b(pay|transfer|send)\s+(the\s+)?(invoice|bill|money|funds|deposit)\b|\bpay\s+a\s+bill\b|\bneed\s+(to\s+pay|money|cash)\b"""),
        rule("suspend", 2, "Threatens to lock or cancel something", "Scams try to scare you into acting before you think: a suspended account, a cancelled licence, a fine about to double.", """\b(suspend(ed)?|lock(ed)?|block(ed)?|deactivat(ed|e)|disabled|cancell?ed|frozen|restricted)\b(?=[^.]{0,40}\b(account|card|licen[cs]e|access|service|payment)\b)|\b(account|card|licen[cs]e|access|service)\b[^.]{0,30}\b(suspended|locked|blocked|deactivated|disabled|cancell?ed|frozen|restricted)\b|\b(legal\s+action|arrest|warrant|police|court|penalt(y|ies)|debt\s+collect(ion|or))\b"""),
        rule("urgent", 2, "Rushes you", "Short deadlines are there to stop you checking. A real bill or parcel will still be there tomorrow.", """\b(urgent(ly)?|immediately|right\s+away|asap|final\s+(notice|reminder|warning)|last\s+(chance|notice|reminder)|act\s+now|today\s+only|expires?\s+(today|tonight|soon)|within\s+\d+\s*(hours?|hrs?|h|days?|minutes?|mins?)|in\s+the\s+next\s+\d+\s*(hours?|hrs?|minutes?))\b"""),
        rule("fee", 2, "Asks for a small payment or says you owe money", "Small “redelivery fees”, “unpaid tolls” and “outstanding fines” are common hooks. The real goal is your card details.", """\b(unpaid|outstanding|overdue|owing)\s+(toll|tolls|fee|fees|fine|fines|balance|amount|invoice|bill|tax|debt)\b|\b(redelivery|re-delivery|delivery|customs|shipping|admin|processing|release)\s+fee\b|\bpay\s+(the\s+)?(fee|balance|amount|now)\b|\$\s?\d{1,2}\.\d{2}\b"""),
        rule("parcel", 2, "Parcel couldn't be delivered", "Fake delivery texts are one of the most common scam texts. Track parcels in the courier's own app or website.", """\b(parcel|package|delivery|shipment)\b[^.]{0,40}\b(on\s+hold|held|failed|unsuccessful|could\s?n[o']t\s+be\s+delivered|was\s+not\s+delivered|returned|pending|suspended)\b|\b(incomplete|incorrect|wrong)\s+(address|delivery\s+address)\b|\bupdate\s+(your\s+)?(delivery\s+)?address\b"""),
        rule("prize", 2, "Offers a prize, refund or reward", "Surprise refunds, prizes and rewards you didn't apply for are bait to get your bank or card details.", """\b(congratulations|congrats|you('ve| have)\s+(won|been\s+selected|been\s+chosen)|winner|claim\s+(your|now)|unclaimed|tax\s+refund|refund\s+(is\s+)?(pending|available|of)|rebate\s+(is\s+)?(pending|available)|reward\s+points?|free\s+gift|cash\s?back)\b"""),
        rule("job", 2, "Easy money job offer", "Job scams offer high pay for simple online “tasks”, then ask you to pay in to unlock your earnings. Real recruiters don't hire over WhatsApp.", """\b(earn|make)\s+\$?\d[\d,]*\s*(-|to)?\s*\$?\d*[\d,]*\s*(per|a|\/)\s*(day|hour|hr|week)\b|\b(part[-\s]?time|work\s+from\s+home|remote)\s+(job|work|position|role|opportunity)\b|\b(simple|easy)\s+(tasks?|online\s+tasks?|job)\b|\b(recruiter|hr\s+department|headhunter)\b|\b(rate|review|like)\s+(products|apps|videos|hotels)\b"""),
        rule("chatapp", 2, "Moves you to WhatsApp or Telegram", "Asking you to switch to WhatsApp, Telegram or Signal takes the chat somewhere harder to trace and report.", """\b(whats\s?app|telegram|signal\s+app|wechat|wa\.me|t\.me)\b"""),
        rule("tap", 1, "Tells you to tap a link", "Most phishing just needs you to tap. Go to the organisation's app or type its web address yourself instead.", """\b(click|tap|visit|follow|open)\s+(here|the\s+link|this\s+link|below|link)\b|\b(log|sign)\s?in\s+(here|now|below)\b"""),
        rule("generic", 1, "Doesn't use your name", "“Dear customer” style greetings mean the sender may not know who you are.", """\b(dear\s+(customer|client|user|member|valued\s+customer|account\s+holder|sir/madam|sir|madam)|valued\s+customer)\b"""),
        rule("callback", 1, "Gives you a number to call", "Scammers put their own number in the message. Look up the organisation's number yourself.", """\b(call|ring|contact)\s+(us\s+)?(on|at|now)?\s*\+?\(?\d[\d\s()-]{7,}\d\b"""),
    )

    fun check(text: String, sender: String = "", unverified: Boolean = false): ScamReport {
        val blob = if (sender.isBlank()) text else "$sender\n$text"
        val brandsFound = BRANDS.filter { it.pattern.containsMatchIn(blob) }
        val signals = mutableListOf<ScamSignal>()
        RULES.forEach { r ->
            val ranges = r.regex.findAll(text).map { it.range }.toList()
            if (ranges.isNotEmpty()) signals += ScamSignal(r.id, r.level, r.title, r.why, ranges)
        }
        downgradeLegitCode(text, signals)
        val links = analyseLinks(text, brandsFound)
        signals += links.first
        signals += extraSignals(signals, sender, unverified, brandsFound, links.second)
        return buildReport(signals, brandsFound, links.second)
    }

    private fun downgradeLegitCode(text: String, signals: MutableList<ScamSignal>) {
        val index = signals.indexOfFirst { it.id == "creds" }
        val legit = index >= 0 && NEVER_SHARE.containsMatchIn(text)
        if (legit) {
            val old = signals[index]
            signals[index] = old.copy(
                level = 1,
                title = "Mentions a code, but tells you not to share it",
                why = "Real one-time codes usually say “never share this code”. That's a good sign, as long as you didn't just get a call asking you to read it out.",
            )
        }
    }

    private fun extraSignals(existing: List<ScamSignal>, sender: String, unverified: Boolean, brandsFound: List<AuBrand>, linkCount: Int): List<ScamSignal> {
        val out = mutableListOf<ScamSignal>()
        val govs = brandsFound.filter { it.noLinks }
        if (govs.isNotEmpty() && linkCount > 0) {
            val who = govs.joinToString(", ") { it.name }
            out += ScamSignal("nolinks", 3, "Government agencies don't text login links", "The message mentions $who. The ATO and myGov have said they won't send you a text or email with a link to log in or claim money. Use the myGov app, or type my.gov.au yourself.")
        }
        val hasJob = existing.any { it.id == "job" }
        val hasChat = existing.any { it.id == "chatapp" }
        if (hasJob && hasChat) out += ScamSignal("jobchat", 3, "Job offer that moves to a chat app", "High pay for simple tasks plus a WhatsApp or Telegram contact is the standard pattern for task-based job scams.")
        val compactSender = sender.replace(Regex("\\s"), "")
        if (brandsFound.isNotEmpty() && AU_MOBILE.matches(compactSender)) {
            out += ScamSignal("mobile", 2, "Sent from a personal mobile number", "It claims to be ${brandsFound[0].name}, but came from an ordinary 04 mobile number. Big organisations usually text from their name or a short number.")
        }
        if (unverified) {
            val why = if (brandsFound.isNotEmpty()) {
                "Since the SMS Sender ID Register began, Australian telcos label texts from unregistered business names as “Unverified”. A message claiming to be ${brandsFound[0].name} with that label deserves real suspicion."
            } else {
                "Australian telcos now label texts from unregistered business names as “Unverified”. It may be a small business that hasn't registered yet, or someone pretending to be one."
            }
            out += ScamSignal("unverified", if (brandsFound.isNotEmpty()) 3 else 2, "Your phone marked it “Unverified”", why)
        }
        return out
    }

    private fun buildReport(signalsIn: List<ScamSignal>, brandsFound: List<AuBrand>, linkCount: Int): ScamReport {
        val sorted = signalsIn.sortedByDescending { it.level }
        val score = sorted.sumOf { weightOf(it.level) }
        val strong = sorted.count { it.level == 3 }
        val verdict = when {
            strong >= 2 || score >= 6 -> ScamVerdict.HIGH
            strong == 1 || score >= 3 -> ScamVerdict.MID
            else -> ScamVerdict.LOW
        }
        return ScamReport(sorted, verdict, score, brandsFound.map { it.name }, linkCount)
    }

    private fun weightOf(level: Int): Int = when (level) {
        3 -> 4
        2 -> 2
        else -> 1
    }

    private fun analyseLinks(text: String, brandsFound: List<AuBrand>): Pair<List<ScamSignal>, Int> {
        val matches = URL_REGEX.findAll(text).map { it.value.trimEnd('.', ',', ';', '!', '?') to it.range }.toList()
        val real = matches.filter { (raw, _) ->
            val host = hostOf(raw)
            host.any { it.isLetter() } && host.contains('.')
        }
        val signals = real.mapNotNull { (raw, range) -> linkSignal(raw, range, brandsFound) }
        return signals to real.size
    }

    private fun linkSignal(raw: String, range: IntRange, brandsFound: List<AuBrand>): ScamSignal? {
        val host = hostOf(raw)
        if (host.isBlank()) return null
        val reasons = mutableListOf<String>()
        var level = 1
        if (IP_HOST.matches(host)) { reasons += "it goes to a raw IP address, not a named website"; level = 3 }
        if (SHORTENERS.any { endsWithDomain(host, it) }) { reasons += "$host is a link shortener, which hides where the link really goes"; level = maxOf(level, 2) }
        val tld = host.substringAfterLast('.')
        if (tld in CHEAP_TLDS) { reasons += "it ends in .$tld, a cheap domain ending scammers use a lot"; level = maxOf(level, 2) }
        val token = BRAND_TOKENS.firstOrNull { tok ->
            val parts = host.split('.', '-')
            tok in parts || (tok.length > 4 && host.contains(tok))
        }
        if (token != null && !isOfficial(host)) { reasons += "it has “$token” in the address, but $host isn't that organisation's website"; level = 3 }
        val looksGov = host.contains("gov") && !host.endsWith(".gov.au") && !host.endsWith(".gov")
        if (looksGov) { reasons += "it looks like a government address, but real Australian government sites end in .gov.au"; level = 3 }
        if (host.split('.').size >= 5) { reasons += "the address has a long chain of sub-domains, a common disguise"; level = maxOf(level, 2) }
        val mismatch = brandsFound.firstOrNull { brand -> brand.domains.none { endsWithDomain(host, it) } }
        if (mismatch != null) { reasons += "the message says it's from ${mismatch.name}, but the link goes to $host"; level = 3 }
        if (reasons.isEmpty()) reasons += "check that $host is really who you think it is before opening it"
        val title = if (level == 1) "Contains a link to $host" else "Suspicious link: $host"
        return ScamSignal("link-$host", level, title, "Flagged because ${joinReasons(reasons)}.", listOf(range))
    }

    private fun joinReasons(reasons: List<String>): String {
        val joined = if (reasons.size == 1) reasons[0] else reasons.dropLast(1).joinToString(", ") + ", and " + reasons.last()
        return joined
    }

    private fun hostOf(rawUrl: String): String {
        val stripped = rawUrl.replace(Regex("""^https?://""", RegexOption.IGNORE_CASE), "").removePrefix("www.")
        return stripped.split('/', ':', '?', '#').firstOrNull().orEmpty().trimEnd('.').lowercase()
    }

    private fun endsWithDomain(host: String, domain: String): Boolean = host == domain || host.endsWith(".$domain")

    private fun isOfficial(host: String): Boolean {
        val anyBrand = BRANDS.any { brand -> brand.domains.any { endsWithDomain(host, it) } }
        return anyBrand || host.endsWith(".gov.au")
    }
}
