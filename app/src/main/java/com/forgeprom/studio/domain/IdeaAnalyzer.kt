package com.forgeprom.studio.domain

/**
 * R6 — محلل الأفكار العربي (قاعدي، يعمل دون إنترنت).
 * مبني على قواعد لغوية عربية حقيقية: كلمات مفتاحية، أنماط طلب، استخراج ميزات.
 * المخرجات: نية، ملخص، أهداف، ميزات، متطلبات، قيود، افتراضات معلنة، أسئلة ≤3.
 *
 * R21: تطبيع عربي مشترك مع البحث، وزن للنية بدل أول تطابق، وربط كل ميزة
 * بمتطلبات قابلة للتنفيذ حتى يبقى التوليد المحلي مفيداً دون نموذج.
 */
data class AnalysisDraft(
    val intent: String,
    val summary: String,
    val goals: List<String>,
    val features: List<String>,
    val requirements: List<String>,
    val constraints: List<String>,
    val assumptions: List<String>,
    val questions: List<String>
)

object IdeaAnalyzer {

    private data class IntentRule(val intent: String, val keywords: List<String>, val weight: Int = 1)

    private val intentRules = listOf(
        IntentRule("واجهة فقط", listOf("واجهة فقط", "شاشة", "صفحة", "تصميم واجهة", "landing", "ui", "ux"), 2),
        IntentRule("إصلاح خطأ", listOf("خطأ", "لا يعمل", "يتعطل", "فشل", "عطل", "bug", "crash", "استثناء", "يتوقف", "لا يستجيب"), 3),
        IntentRule("تحسين واجهة", listOf("تحسين", "أعد تصميم", "تطوير", "أحسن", "اجعله أسرع", "أسرع", "تحسين الأداء", "تبسيط"), 2),
        IntentRule("إعادة هيكلة", listOf("أعد هيكلة", "نظف الكود", "refactor", "هيكلة", "افصل الطبقات", "نظّف"), 3),
        IntentRule("ميزة لتطبيق موجود", listOf("أضف", "إضافة", "أرفق", "ألحق", "أكمل", "أدرج", "أريد إضافة", "اربط"), 1)
    )

    /** keywords are matched after [ArabicSearch.normalize]; labels remain stable for UI. */
    private val featureRules = listOf(
        "تسجيل الدخول والمصادقة" to listOf("تسجيل الدخول", "دخول", "حساب", "مصادقة", "ايميل", "بريد", "كلمة المرور", "أوتنتيك", "login", "auth"),
        "التسجيل وإنشاء الحساب" to listOf("تسجيل جديد", "إنشاء حساب", "سجل", "حساب جديد", "signup", "register"),
        "إدارة المهام" to listOf("مهام", "task", "todo", "قائمة مهام", "مهمة"),
        "المتجر والمنتجات" to listOf("متجر", "منتجات", "تجارة", "بيع", "سوق", "منتج", "كتالوج"),
        "السلة والدفع" to listOf("سلة", "شراء", "دفع", "فيزا", "بطاقة", "paypal", "checkout", "stripe", "فاتورة", "فواتير", "عند الاستلام"),
        "المفضلة" to listOf("مفضلة", "مفضّل", "favorite", "wishlist", "حفظ لاحقا"),
        "البحث والفلترة" to listOf("بحث", "فلترة", "تصفية", "فلتر", "search", "filter"),
        "الإشعارات" to listOf("إشعار", "اشعارات", "تنبيه", "notifications", "push", "تذكير"),
        "الخرائط والموقع" to listOf("خريطة", "موقع", "gps", "خرائط", "تتبع الموقع", "geolocation"),
        "الدردشة والرسائل" to listOf("دردشة", "رسائل", "محادثة", "شات", "chat", "message", "تعليقات"),
        "لوحة تحكم / إحصائيات" to listOf("لوحة تحكم", "إحصائيات", "تقارير", "dashboard", "analytics", "رسم بياني", "مؤشرات"),
        "قاعدة بيانات" to listOf("قاعدة بيانات", "بيانات", "تخزين", "database", "sqlite", "room", "حفظ محلي", "مزامنة"),
        "الملف الشخصي" to listOf("ملف شخصي", "بروفايل", "صفحتي", "profile", "avatar"),
        "المشاركة" to listOf("مشاركة", "شارك", "share", "تصدير", "دعوة"),
        "غير متصل" to listOf("بدون إنترنت", "دون إنترنت", "أوفلاين", "offline", "دون اتصال", "بلا اتصال"),
        "الكاميرا والوسائط" to listOf("كاميرا", "صورة", "صور", "فيديو", "معرض", "فيلم", "مقطع", "بودكاست", "camera", "media"),
        "التدويل واللغة" to listOf("عربي", "عربية", "rtl", "ترجمة", "لغتين", "localization", "english"),
        "الصلاحيات والأدوار" to listOf("صلاحيات", "أدوار", "مدير", "مشرف", "roles", "admin", "permissions")
    )

    /** التقنيات المذكورة صريحة في النص */
    private val techRules = listOf(
        "React" to listOf("react"),
        "Next.js" to listOf("next.js", "nextjs"),
        "Flutter" to listOf("flutter"),
        "React Native" to listOf("react native"),
        "SwiftUI" to listOf("swift", "ios", "آيفون", "ايفون"),
        "Kotlin Compose" to listOf("kotlin", "أندرويد", "اندرويد", "android", "compose"),
        "HTML/CSS/Tailwind" to listOf("html", "css", "tailwind", "ويب", "موقع")
    )

    /**
     * تحليل فكرة عربية حرة إلى مسودة متطلبات.
     * كل مسودة تحمل افتراضاتها معلنةً — لا تخمين بصمت.
     */
    fun analyze(idea: String, goal: String, tech: String): AnalysisDraft {
        val normalized = ArabicSearch.normalize(idea)
        val intent = detectIntent(normalized, goal)
        val matched = featureRules.filter { (_, keys) -> keys.any { hasPositive(normalized, it) } }
        val features = matched.map { it.first }
            .ifEmpty { listOf("ميزة أساسية وفق وصف المستخدم") }

        val goalsList = buildGoals(intent, idea)
        val requirements = buildRequirements(intent, features, normalized)
        val constraints = buildConstraints(normalized, tech)
        val assumptions = mutableListOf<String>()
        val questions = mutableListOf<String>()

        if (tech.isBlank() || tech == "اقترح لي") {
            assumptions.add("التقنية المستهدفة غير محددة من المستخدم — ستُقترح الأنسب للمشروع")
        }
        if (intent == "تطبيق كامل" && features.size <= 2) {
            assumptions.add("الوصف موجز — ستفهم الميزات الأساسية فقط وتُبنى عليها الميزات المشتقة")
        }
        if (normalized.contains("مستخدم") || features.any { it.contains("تسجيل") }) {
            // ذُكر المستخدمون أو الحسابات
        } else {
            assumptions.add("لم تُذكر جمهور المستخدمين — سيفترض مستخدماً عادياً غير تقني")
        }
        if (!normalized.contains("لغة")) {
            assumptions.add("لغة الواجهة: العربية RTL ما لم يذكر المستخدم خلاف ذلك")
        }
        if (features.any { it.contains("غير متصل") }) {
            assumptions.add("سيُحدد مصدر الحقيقة المحلي وسلوك المزامنة عند عودة الاتصال صراحة")
        }
        if (features.any { it.contains("دفع") }) {
            assumptions.add("الدفع عبر بوابة خارجية معتمدة؛ لا تُجمع أو تُخزّن بيانات البطاقات داخل التطبيق")
        }

        if (normalized.contains("متجر") && !normalized.contains("دفع")) {
            questions.add("هل تحتاج بوابة دفع فعلية (مثل Stripe) أم عرض سلة فقط في هذه النسخة؟")
        }
        if (normalized.contains("حساب") && !normalized.contains("توثيق")) {
            questions.add("هل تكفي مصادقة بريد/كلمة مرور أم تريد تسجيل دخول اجتماعي (جوجل مثلاً)؟")
        }
        if (intent == "تطبيق كامل" && features.none { it.contains("بيانات") }) {
            questions.add("أين تحفظ بيانات المستخدم — خدمة سحابية أم تخزين محلي على الجهاز؟")
        }
        if (normalized.contains("بدون انترنت") || normalized.contains("دون انترنت")) {
            questions.add("ماذا يفعل التطبيق بالضبط عند غياب الاتصال — عرض بيانات محفوظة أم إخفاء أقسام كاملة؟")
        }
        if (questions.isEmpty() && intent == "تطبيق كامل") {
            questions.add("ما أهم ثلاث شاشات يجب أن تعمل في الإصدار الأول؟")
        }

        return AnalysisDraft(
            intent = intent,
            summary = buildSummary(intent, features, idea),
            goals = goalsList,
            features = features,
            requirements = requirements,
            constraints = constraints,
            assumptions = assumptions,
            questions = questions.distinct().take(3)
        )
    }

    /**
     * v2.2 — مطابقة واعية بالنفي: «بدون دفع» أو «لا أريد حسابات» لا
     * تُكتشف ميزةً. يكفي ظهور واحد غير منفي لاعتبار الميزة مطلوبة.
     */
    internal fun hasPositive(normalized: String, keyword: String): Boolean {
        val key = ArabicSearch.normalize(keyword)
        if (key.isEmpty()) return false
        var from = 0
        while (true) {
            val at = normalized.indexOf(key, from)
            if (at < 0) return false
            val before = normalized.substring((at - 18).coerceAtLeast(0), at)
            val negated = NEGATIONS.any { neg ->
                val n = ArabicSearch.normalize(neg)
                before.endsWith(n) || before.contains("$n ") &&
                    before.substringAfterLast("$n ").length <= 8
            }
            if (!negated) return true
            from = at + key.length
        }
    }

    private val NEGATIONS = listOf(
        "بدون", "دون", "بلا", "لا أريد", "لا اريد", "لا يحتاج", "لا حاجة",
        "ليس", "من غير", "غير مطلوب", "استبعد", "without", "no "
    )

    private fun detectIntent(normalized: String, goal: String): String {
        if (goal != "غير متأكد") return goal
        val scores = intentRules.map { rule ->
            rule.intent to rule.keywords.count { normalized.contains(ArabicSearch.normalize(it)) } * rule.weight
        }
        val best = scores.maxByOrNull { it.second }
        return if (best != null && best.second > 0) best.first else "تطبيق كامل"
    }

    private fun buildGoals(intent: String, idea: String): List<String> {
        val base = when (intent) {
            "واجهة فقط" -> "بناء واجهة مستخدم مطابقة للوصف دون منطق خلفي"
            "إصلاح خطأ" -> "تشخيص الخطأ المذكور وإصلاحه دون كسر الوظائف القائمة"
            "تحسين واجهة" -> "تحسين ما وُصف مع الحفاظ على الوظائف الحالية"
            "إعادة هيكلة" -> "تحسين بنية الكود دون تغيير سلوكه"
            "ميزة لتطبيق موجود" -> "إضافة الميزة المطلوبة إلى التطبيق القائم بسلاسة"
            else -> "بناء تطبيق كامل يعمل بالميزات الموصوفة"
        }
        val focus = idea.trim().lineSequence().firstOrNull().orEmpty().take(140)
        return buildList {
            add(base)
            if (focus.isNotBlank()) add("الالتزام بنطاق الطلب كما وصفه المستخدم: «$focus»")
        }
    }

    private fun buildRequirements(intent: String, features: List<String>, normalized: String): List<String> {
        val req = mutableListOf(
            "حالات واجهة كاملة: تحميل، خطأ، فراغ، نجاح — لا شاشة بلا معالجة"
        )
        fun has(part: String) = features.any { it.contains(part) }
        if (has("دفع")) {
            req.add("سلة وطلب واضحان قبل الدفع مع حالات فشل/إلغاء/نجاح")
            req.add("دفع آمن عبر بوابة معتمدة (لا تخزين بيانات بطاقات)")
        }
        if (has("مصادقة")) {
            req.add("حماية بيانات الاعتماد وتجزئة كلمات المرور")
            req.add("التحقق من المدخلات وإدارة الجلسة وانتهاء الصلاحية")
        }
        if (has("بحث")) req.add("بحث متسامح مع اختلافات الألف والتشكيل مع حالة لا نتائج")
        if (has("غير متصل")) {
            req.add("تخزين محلي يعمل دون اتصال مع ترحيلات تحافظ على البيانات وسياسة مزامنة معلنة ومنع فقدان البيانات")
        }
        if (has("إشعارات")) req.add("طلب الإذن في وقت مناسب واحترام رفض المستخدم للإشعارات")
        if (has("خرائط")) req.add("طلب إذن الموقع عند الحاجة فقط مع بديل عند الرفض")
        if (has("كاميرا")) req.add("طلب أذونات الوسائط حسب الحاجة وعدم رفع الصور دون موافقة")
        if (has("قاعدة بيانات")) req.add("نموذج بيانات بكيانات وعلاقات واضحة وترحيلات تحافظ على البيانات")
        if (has("لوحة تحكم")) req.add("بطاقات مؤشرات وحالات فارغة/خطأ للبيانات والتقارير")
        if (has("صلاحيات")) req.add("فصل الصلاحيات على الواجهة والخادم وعدم الاعتماد على إخفاء الأزرار فقط")
        if (intent == "تطبيق كامل" || intent == "ميزة لتطبيق موجود") {
            req.add("تنقل واضح بين الشاشات مع رجوع متسق")
        }
        if (normalized.contains("اصلاح") || intent == "إصلاح خطأ") {
            req.add("إعادة إنتاج الخطأ وكتابة اختبار يمنع عودته قبل الإصلاح")
        }
        return req.distinct()
    }

    private fun buildConstraints(normalized: String, tech: String): List<String> {
        val c = mutableListOf(
            "لا كود متضخم: توليد الملفات المطلوبة للميزة فقط، دون مكتبات غير مستخدمة",
            "الحفاظ على أي وظائف قائمة عند التعديل — لا كسر لما يعمل"
        )
        if (normalized.contains("عربي") || normalized.contains("عربيه") || !normalized.contains("english")) {
            c.add("واجهة عربية RTL مع دعم النص المختلط")
        }
        if (tech.isNotBlank() && tech != "اقترح لي") {
            c.add("الالتزام بالتقنية المختارة دون استبدالها أو إضافة أطر غير مطلوبة")
        }
        c.add("الاختبارات للحالات الأساسية ومسارات الخطأ")
        return c
    }

    private fun buildSummary(intent: String, features: List<String>, idea: String): String {
        val base = "طلب من نوع «" + intent + "» يشمل: " + features.joinToString("، ")
        val firstLine = idea.trim().lineSequence().firstOrNull()?.take(120).orEmpty()
        return if (firstLine.isBlank()) base else "$base. الوصف: $firstLine"
    }
}
