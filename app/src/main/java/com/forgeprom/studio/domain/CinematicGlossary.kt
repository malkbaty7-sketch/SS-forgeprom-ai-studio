package com.forgeprom.studio.domain

/**
 * R29 — قاموس مصطلحات تاريخية وبصرية يقترح وصفًا إنجليزيًا للمشهد.
 *
 * هذا اقتراح مصطلحات لا ترجمة جمل: يكشف الكلمات المعروفة في الفكرة العربية
 * (بتطبيع [ArabicSearch]) ويجمع مقابلها الإنجليزي بترتيب ظهورها دون تكرار،
 * والمستخدم يراجع الناتج ويحرّره ويكمله قبل النسخ.
 */
object CinematicGlossary {

    private val terms: Map<String, String> = linkedMapOf(
        // أماكن ومعالم
        "سد مأرب" to "the great Marib Dam",
        "سد" to "a great ancient dam",
        "مأرب" to "Marib",
        "قصر" to "a lavish ancient royal palace",
        "عرش" to "an ornate royal throne",
        "معبد" to "a carved stone temple",
        "سوق" to "a bustling ancient market",
        "ميناء" to "an ancient Red Sea port",
        "قرية" to "a stone mountain village",
        "مدينة" to "an ancient stone city",
        "قلعة" to "a mighty stone fortress",
        "حصن" to "a mountain fortress",
        "برج" to "a tall stone tower",
        "بوابة" to "a monumental carved gate",
        "مجلس" to "a royal council hall",
        "شورى" to "a council of elders in consultation",
        "ميدان" to "a wide ceremonial square",
        "واحة" to "a green oasis",
        "واد" to "a fertile valley",
        "جبل" to "towering mountains",
        "صحراء" to "a vast desert",
        "بحر" to "the sea",
        "نهر" to "a flowing river",
        "قناة" to "ancient irrigation canals",
        "مدرجات" to "terraced fields",
        "مزارع" to "green irrigated farms",
        "بستان" to "lush gardens",
        "نخيل" to "palm groves",
        "كثبان" to "golden sand dunes",
        "كهف" to "a mysterious cave",
        "نقش" to "carved stone inscriptions",
        "مسند" to "Musnad inscriptions",
        "أعمدة" to "carved stone pillars",
        "نوافذ" to "alabaster windows",
        "خيمة" to "a royal desert tent",
        // أشخاص وأدوار
        "ملكة" to "a dignified ancient queen",
        "ملك" to "a majestic ancient king",
        "أمير" to "a noble prince",
        "أميرة" to "a noble princess",
        "وزير" to "a royal minister",
        "قائد" to "an army commander",
        "جيش" to "a vast ancient army",
        "فرسان" to "cavalry riders",
        "جنود" to "soldiers in period armor",
        "محارب" to "a brave warrior",
        "تجار" to "merchants",
        "تاجر" to "a merchant",
        "فلاح" to "a farmer",
        "راعي" to "a shepherd",
        "كاهن" to "a temple priest",
        "شاعر" to "a court poet",
        "حكيم" to "a wise elder",
        "أطفال" to "children",
        "نساء" to "women in modest traditional dress",
        "رجال" to "men in traditional dress",
        "حشود" to "great crowds",
        "وفد" to "a royal delegation",
        "رسول" to "a royal messenger",
        // أشياء ورموز
        "تاج" to "a golden crown",
        "عباءة" to "a flowing royal cloak",
        "ثوب" to "an elegant traditional robe",
        "جنبية" to "a curved janbiya dagger at the belt",
        "خنجر" to "a curved dagger",
        "سيف" to "a gleaming sword",
        "رمح" to "long spears",
        "درع" to "a bronze shield",
        "راية" to "fluttering war banners",
        "علم" to "a raised banner",
        "بخور" to "frankincense smoke",
        "عطور" to "precious perfumes",
        "ذهب" to "gold",
        "فضة" to "silver",
        "جواهر" to "jewels",
        "كنز" to "a hidden treasure",
        "هدايا" to "royal gifts",
        "سفينة" to "a wooden sailing ship",
        "سفن" to "wooden sailing ships",
        "قافلة" to "a camel caravan",
        "جمل" to "camels",
        "حصان" to "horses",
        "خيول" to "horses",
        "طيور" to "birds crossing the sky",
        "مشاعل" to "flickering torches",
        "مصابيح" to "oil lamps",
        "نار" to "firelight",
        "دخان" to "rising smoke",
        "مطر" to "falling rain",
        "برق" to "lightning",
        "غيوم" to "dramatic clouds",
        "ضباب" to "thin morning mist",
        "شمس" to "bright sunlight",
        "قمر" to "moonlight",
        "نجوم" to "a starry sky",
        "فجر" to "dawn light",
        "غروب" to "sunset",
        "ليل" to "night",
        // أفعال ومشاهد
        "زحف" to "marching forward in formation",
        "معركة" to "an epic battle",
        "حصار" to "a siege",
        "احتفال" to "a grand celebration",
        "عرس" to "a wedding celebration",
        "رقص" to "traditional celebratory dancing",
        "سفر" to "a long journey",
        "وصول" to "a grand arrival",
        "وداع" to "an emotional farewell",
        "لقاء" to "a fateful meeting",
        "خطاب" to "delivering a powerful speech",
        "صلاة" to "in quiet prayer",
        "حصاد" to "harvesting the fields",
        "بناء" to "building with great stone blocks",
        "فيضان" to "flood waters",
        "انهيار" to "collapsing in ruin",
        "هجرة" to "a great migration",
        "عودة" to "a triumphant return"
    )

    /** عدد المصطلحات المعروفة؛ للاختبار والتوثيق. */
    val size: Int get() = terms.size

    /**
     * يقترح وصفًا إنجليزيًا من المصطلحات المكتشفة في [ideaAr]،
     * بترتيب ظهورها ودون تكرار أو تداخل (الأطول يفوز عند التداخل).
     * يعيد نصًا فارغًا إن لم يُعرف أي مصطلح.
     */
    fun suggest(ideaAr: String): String {
        if (ideaAr.isBlank()) return ""
        val normalized = ArabicSearch.normalize(ideaAr)
        data class Match(val start: Int, val end: Int, val english: String)

        val matches = mutableListOf<Match>()
        for ((arabic, english) in terms) {
            val needle = ArabicSearch.normalize(arabic)
            var from = 0
            while (true) {
                val index = normalized.indexOf(needle, from)
                if (index < 0) break
                matches += Match(index, index + needle.length, english)
                from = index + needle.length
            }
        }
        if (matches.isEmpty()) return ""

        // عند التداخل يفوز المصطلح الأطول (سد مأرب قبل سد، ملكة قبل ملك).
        val accepted = mutableListOf<Match>()
        for (match in matches.sortedWith(compareBy<Match> { it.start }.thenByDescending { it.end })) {
            if (accepted.none { match.start < it.end && it.start < match.end }) {
                accepted += match
            }
        }
        return accepted
            .sortedBy { it.start }
            .map { it.english }
            .distinct()
            .joinToString(", ")
    }
}
