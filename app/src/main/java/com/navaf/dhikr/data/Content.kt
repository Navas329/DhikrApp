package com.navaf.dhikr.data

import android.content.Context
import org.json.JSONArray

/** One supplication from Hisn al-Muslim (Fortress of the Muslim), as published on sunnah.com. */
data class Dua(
    val n: Int,            // Hisn al-Muslim number
    val arabic: String,
    val body: String,      // transliteration + English translation (as in the source)
    val ref: String,       // hadith reference / notes
    val count: Int,        // how many times to recite (1 if not stated)
    val ml: String = "",   // Malayalam meaning (AI translation of the English)
) {
    /** Malayalam meaning when available, otherwise the original English. */
    val meaning: String get() = ml.ifBlank { body }
}

data class Chapter(val id: Int, val title: String, val items: List<Dua>)

/** A group of chapters shown together in the app. */
data class Section(
    val key: String,
    val emoji: String,
    val title: String,
    val subtitle: String,
    val chapterIds: List<Int> = emptyList(),
)

object Hisn {
    @Volatile private var cache: List<Chapter>? = null

    fun chapters(context: Context): List<Chapter> {
        cache?.let { return it }
        val text = context.assets.open("hisn.json").bufferedReader(Charsets.UTF_8).use { it.readText() }
        val arr = JSONArray(text)
        val list = (0 until arr.length()).map { i ->
            val c = arr.getJSONObject(i)
            val items = c.getJSONArray("items")
            Chapter(
                id = c.getInt("id"),
                title = c.getString("title"),
                items = (0 until items.length()).map { j ->
                    val d = items.getJSONObject(j)
                    Dua(d.getInt("n"), d.getString("arabic"), d.getString("body"), d.getString("ref"), d.getInt("count"), d.optString("ml", ""))
                },
            )
        }
        cache = list
        return list
    }

    fun chapter(context: Context, id: Int): Chapter? = chapters(context).firstOrNull { it.id == id }

    /** Items used for daily reminders and the "dhikr of the day" card. */
    fun reminderPool(context: Context): List<Pair<Chapter, Dua>> =
        chapters(context).filter { it.id in Sections.REMINDER_CHAPTERS }
            .flatMap { ch -> ch.items.map { ch to it } }
}

object Sections {
    val SALAH = Section("salah", "🕌", "Dhikr in Salah",
        "From the adhan and opening dua to ruku, sujood, tashahhud and before salam", (15..24).toList())
    val AFTER_SALAH = Section("after", "📿", "After Salah",
        "Astaghfirullah, Ayatul Kursi, Subhanallah 33…", listOf(25))
    val MORNING_EVENING = Section("morning", "🌅", "Morning & Evening",
        "The protection of the day and night", listOf(27))
    val SLEEP = Section("sleep", "🌙", "Sleep & Waking",
        "Before sleeping, at night, and on waking up", listOf(28, 29, 30, 31, 1))
    val VIRTUES = Section("virtues", "⚖️", "Virtues of Dhikr",
        "Heavy on the scale — the rewards of SubhanAllah, Alhamdulillah, Istighfar, Salawat", listOf(130, 131, 129, 107))
    val QURAN_DUAS = Section("quran", "📖", "Duas from the Quran",
        "Rabbana duas and the duas of the Prophets — with Malayalam meaning")
    val MERCY = Section("mercy", "💚", "Allah's Mercy (റഹ്മത്ത്)",
        "Verses and hadith about Allah's mercy and forgiveness")
    val ALL = Section("all", "🏰", "All duas — Hisnul Muslim",
        "All 132 chapters of the Fortress of the Muslim")

    val LIST = listOf(SALAH, AFTER_SALAH, MORNING_EVENING, VIRTUES, QURAN_DUAS, MERCY, SLEEP, ALL)

    fun byKey(key: String) = LIST.firstOrNull { it.key == key }

    val REMINDER_CHAPTERS = setOf(25, 27, 107, 129, 130, 131)
}

/** A Quran passage referenced by surah:ayah (ayah text is loaded from alquran.cloud). */
data class QuranRef(val title: String, val surah: Int, val from: Int, val to: Int = from) {
    val label get() = if (from == to) "$surah:$from" else "$surah:$from-$to"
}

object QuranLists {
    val DUAS = listOf(
        QuranRef("Rabbana atina fid-dunya hasanah", 2, 201),
        QuranRef("Rabbana taqabbal minna — Ibrahim & Ismail (AS)", 2, 127),
        QuranRef("Rabbana afrigh 'alayna sabran", 2, 250),
        QuranRef("End of Al-Baqarah — la yukallifullahu nafsan…", 2, 285, 286),
        QuranRef("Rabbana la tuzigh qulubana", 3, 8),
        QuranRef("Zakariyya (AS): Rabbi hab li min ladunka dhurriyyatan tayyibah", 3, 38),
        QuranRef("Rabbanagh-fir lana dhunubana wa israfana", 3, 147),
        QuranRef("Rabbana innana sami'na munadiyan…", 3, 193, 194),
        QuranRef("Adam & Hawwa (AS): Rabbana zalamna anfusana", 7, 23),
        QuranRef("Rabbana afrigh 'alayna sabran wa tawaffana muslimin", 7, 126),
        QuranRef("Nuh (AS): Rabbi inni a'udhu bika…", 11, 47),
        QuranRef("Yusuf (AS): tawaffani musliman wa alhiqni bis-salihin", 12, 101),
        QuranRef("Ibrahim (AS): Rabbij'alni muqimas-salah", 14, 40, 41),
        QuranRef("For parents: Rabbirhamhuma kama rabbayani saghira", 17, 24),
        QuranRef("People of the Cave: Rabbana atina min ladunka rahmah", 18, 10),
        QuranRef("Musa (AS): Rabbish-rah li sadri", 20, 25, 28),
        QuranRef("Rabbi zidni 'ilma", 20, 114),
        QuranRef("Ayyub (AS): anni massaniyad-durru", 21, 83),
        QuranRef("Yunus (AS): La ilaha illa anta subhanaka", 21, 87),
        QuranRef("Zakariyya (AS): Rabbi la tadharni fardan", 21, 89),
        QuranRef("Protection from the whispers of the devils", 23, 97, 98),
        QuranRef("Rabbighfir warham wa anta khayrur-rahimin", 23, 118),
        QuranRef("Rabbanas-rif 'anna 'adhaba jahannam", 25, 65, 66),
        QuranRef("For family: Rabbana hab lana min azwajina", 25, 74),
        QuranRef("Ibrahim (AS): Rabbi hab li hukman", 26, 83, 85),
        QuranRef("Sulayman (AS): Rabbi awzi'ni an ashkura ni'mataka", 27, 19),
        QuranRef("Musa (AS): Rabbi inni zalamtu nafsi faghfir li", 28, 16),
        QuranRef("Musa (AS): Rabbi inni lima anzalta ilayya min khayrin faqir", 28, 24),
        QuranRef("Ibrahim (AS): Rabbi hab li minas-salihin", 37, 100),
        QuranRef("Gratitude & righteous children", 46, 15),
        QuranRef("For the believers before us", 59, 10),
        QuranRef("Rabbana atmim lana nurana", 66, 8),
        QuranRef("Nuh (AS): Rabbighfir li wa liwalidayya", 71, 28),
    )

    val MERCY = listOf(
        QuranRef("Do not despair of Allah's mercy", 39, 53),
        QuranRef("My mercy encompasses all things", 7, 156),
        QuranRef("He has decreed mercy upon Himself", 6, 12),
        QuranRef("Your Lord has written mercy upon Himself", 6, 54),
        QuranRef("Whoever does wrong, then seeks forgiveness…", 4, 110),
        QuranRef("Those who remember Allah and ask forgiveness", 3, 135, 136),
        QuranRef("Allah replaces their bad deeds with good", 25, 70),
        QuranRef("Do not despair of the mercy of Allah — Yaqub (AS)", 12, 87),
        QuranRef("Who despairs of the mercy of his Lord? — Ibrahim (AS)", 15, 56),
        QuranRef("The Prophet ﷺ — a mercy to the worlds", 21, 107),
        QuranRef("The angels pray for the believers' forgiveness", 40, 7),
        QuranRef("Allah loves those who repent", 2, 222),
    )
}

/** Hadith about Allah's mercy and the Prophet's ﷺ intercession (English: sunnah.com translations). */
/** text = Malayalam meaning (AI translation), en = published English. */
data class Hadith(val text: String, val ref: String, val en: String = "")

object MercyHadith {
    val LIST = listOf(
        Hadith(
            "അല്ലാഹു കാരുണ്യത്തെ നൂറ് ഭാഗങ്ങളാക്കി. അതിൽ തൊണ്ണൂറ്റിയൊമ്പത് ഭാഗങ്ങൾ അവൻ തന്റെ പക്കൽ സൂക്ഷിച്ചു; ഒരു ഭാഗം ഭൂമിയിലേക്ക് ഇറക്കി. " +
                "ആ ഒരൊറ്റ ഭാഗം കൊണ്ടാണ് സൃഷ്ടികൾ പരസ്പരം കരുണ കാണിക്കുന്നത് — കുതിര തന്റെ കുഞ്ഞിനെ ചവിട്ടാതിരിക്കാൻ കുളമ്പ് ഉയർത്തുന്നതു പോലും അതുകൊണ്ടാണ്.",
            "Sahih al-Bukhari 6000",
            "Allah divided Mercy into one hundred parts. He kept ninety nine parts with Him and sent down one part to the earth, " +
                "and because of that, its one single part, His Creations are merciful to each other, so that even the mare lifts up " +
                "its hoofs away from its baby animal, lest it should trample on it.",
        ),
        Hadith(
            "…കാരുണ്യത്തിന്റെ തൊണ്ണൂറ്റിയൊമ്പത് ഭാഗങ്ങൾ അല്ലാഹു മാറ്റിവെച്ചിരിക്കുന്നു; ഖിയാമത്ത് നാളിൽ അതുകൊണ്ട് അവൻ തന്റെ ദാസന്മാരോട് പെരുമാറും.",
            "Sahih Muslim 2752c",
            "…and Allah has reserved ninety nine parts of mercy with which He would treat His servants on the Day of Resurrection.",
        ),
        Hadith(
            "അല്ലാഹുവിന്റെ പക്കലുള്ള കാരുണ്യം മുഴുവൻ സത്യനിഷേധി അറിഞ്ഞിരുന്നെങ്കിൽ സ്വർഗ്ഗത്തെക്കുറിച്ച് അവൻ നിരാശനാകുമായിരുന്നില്ല. " +
                "അല്ലാഹുവിന്റെ പക്കലുള്ള ശിക്ഷ മുഴുവൻ സത്യവിശ്വാസി അറിഞ്ഞിരുന്നെങ്കിൽ നരകത്തിൽ നിന്ന് താൻ സുരക്ഷിതനാണെന്ന് അവൻ കരുതുമായിരുന്നില്ല.",
            "Sahih al-Bukhari 6469",
            "Had the non-believer known of all the Mercy which is in the Hands of Allah, he would not lose hope of entering Paradise, " +
                "and had the believer known of all the punishment which is present with Allah, he would not consider himself safe from the Hell-Fire.",
        ),
        Hadith(
            "ഓരോ നബിക്കും സ്വീകരിക്കപ്പെടുന്ന ഒരു പ്രാർത്ഥനയുണ്ട്; എല്ലാ നബിമാരും അത് (ഇഹലോകത്ത്) വേഗം ഉപയോഗിച്ചു. എന്നാൽ ഞാൻ എന്റെ പ്രാർത്ഥന " +
                "ഖിയാമത്ത് നാളിൽ എന്റെ ഉമ്മത്തിനുള്ള ശഫാഅത്തിനായി മാറ്റിവെച്ചിരിക്കുന്നു. അല്ലാഹു ഉദ്ദേശിച്ചാൽ, അല്ലാഹുവിനോട് ഒന്നിനെയും പങ്കുചേർക്കാതെ " +
                "മരിക്കുന്ന എന്റെ ഉമ്മത്തിലെ എല്ലാവർക്കും അത് ലഭിക്കും.",
            "Sahih Muslim 199a",
            "There is for every apostle a prayer which is granted, but every prophet showed haste in his prayer. I have, however, " +
                "reserved my prayer for the intercession of my Ummah on the Day of Resurrection, and it would be granted, if Allah so " +
                "willed, in case of everyone amongst my Ummah provided he dies without associating anything with Allah.",
        ),
    )
}

/** Tasbih presets for the counter. */
data class TasbihPreset(val id: String, val arabic: String, val latin: String, val target: Int)

object Tasbih {
    val PRESETS = listOf(
        TasbihPreset("subhanallah", "سُبْحَانَ اللَّهِ", "SubhanAllah", 33),
        TasbihPreset("alhamdulillah", "الْحَمْدُ لِلَّهِ", "Alhamdulillah", 33),
        TasbihPreset("allahuakbar", "اللَّهُ أَكْبَرُ", "Allahu Akbar", 34),
        TasbihPreset("subhan_bihamdihi", "سُبْحَانَ اللَّهِ وَبِحَمْدِهِ", "SubhanAllahi wa bihamdihi", 100),
        TasbihPreset("two_words", "سُبْحَانَ اللَّهِ وَبِحَمْدِهِ ، سُبْحَانَ اللَّهِ الْعَظِيمِ", "SubhanAllahi wa bihamdihi, SubhanAllahil-'Azim", 100),
        TasbihPreset("four", "سُبْحَانَ اللَّهِ ، وَالْحَمْدُ لِلَّهِ ، وَلَا إِلَهَ إِلَّا اللَّهُ ، وَاللَّهُ أَكْبَرُ", "SubhanAllah, Alhamdulillah, La ilaha illallah, Allahu Akbar", 100),
        TasbihPreset("tahlil", "لَا إِلَهَ إِلَّا اللَّهُ", "La ilaha illallah", 100),
        TasbihPreset("istighfar", "أَسْتَغْفِرُ اللَّهَ", "Astaghfirullah", 100),
        TasbihPreset("salawat", "اللَّهُمَّ صَلِّ عَلَى مُحَمَّدٍ", "Allahumma salli 'ala Muhammad", 10),
        TasbihPreset("hawqala", "لَا حَوْلَ وَلَا قُوَّةَ إِلَّا بِاللَّهِ", "La hawla wa la quwwata illa billah", 33),
    )
}
