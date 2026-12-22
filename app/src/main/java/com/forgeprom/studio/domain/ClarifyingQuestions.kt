package com.forgeprom.studio.domain

/**
 * v1.8 — أسئلة توضيحية مؤثرة: كل سؤال مرتبط بقسم محدد في المسودة،
 * وإجابته تغيّر ذلك القسم فعلًا (لا أسئلة زخرفية)، والتخطي يعلن افتراضًا
 * صريحًا بدل التخمين الصامت. منطق محلي نقي قابل للاختبار على JVM.
 */
enum class DraftSection(val labelAr: String) {
    REQUIREMENTS("المتطلبات الوظيفية"),
    CONSTRAINTS("القيود")
}

data class QuestionOption(
    val labelAr: String,
    /** سطر يُضاف إلى قسم السؤال المستهدف عند اختيار هذا الخيار. */
    val effectAr: String
)

data class ClarifyingQuestion(
    val id: String,
    val textAr: String,
    val section: DraftSection,
    val options: List<QuestionOption>,
    /** خيار التخطي: افتراضه يُعلن في الافتراضات ولا يُطبق بصمت. */
    val skipAssumptionAr: String
)

object ClarifyingQuestions {

    /**
     * أسئلة مشتقة من الفكرة والمسودة، بحد أقصى 3، مرتبة بالأثر.
     * لا سؤال إن كان الوصف حسم الأمر سلفًا.
     */
    fun forIdea(idea: String, draft: AnalysisDraft): List<ClarifyingQuestion> {
        val text = ArabicSearch.normalize(idea)
        fun has(vararg keys: String) = keys.any { text.contains(ArabicSearch.normalize(it)) }
        val questions = mutableListOf<ClarifyingQuestion>()

        if (has("متجر", "بيع", "سوق") && !has("دفع", "فيزا", "بطاقة", "كاش", "عند الاستلام")) {
            questions += ClarifyingQuestion(
                id = "payment",
                textAr = "كيف يدفع العميل في هذه النسخة؟",
                section = DraftSection.REQUIREMENTS,
                options = listOf(
                    QuestionOption(
                        "بوابة دفع إلكترونية",
                        "دفع إلكتروني عبر بوابة معتمدة مع حالات نجاح وفشل وإلغاء، ودون تخزين بيانات البطاقات"
                    ),
                    QuestionOption(
                        "الدفع عند الاستلام",
                        "الدفع عند الاستلام نقدًا مع تأكيد الطلب وحالة انتظار الدفع في تتبع الطلب"
                    ),
                    QuestionOption(
                        "عرض وسلة فقط",
                        "عرض المنتجات وسلة طلب دون دفع فعلي في هذه النسخة، مع زر طلب واضح"
                    )
                ),
                skipAssumptionAr = "تُخطي سؤال الدفع — الافتراض المعلن: عرض وسلة فقط دون دفع فعلي حتى يُحسم لاحقًا"
            )
        }

        if (draft.intent == "تطبيق كامل" && draft.features.none { it.contains("بيانات") } &&
            !has("قاعدة بيانات", "تخزين محلي", "حفظ محلي", "محليًا", "محليا", "مزامنة سحابية", "تخزين سحابي")
        ) {
            questions += ClarifyingQuestion(
                id = "storage",
                textAr = "أين تُحفظ بيانات المستخدم؟",
                section = DraftSection.CONSTRAINTS,
                options = listOf(
                    QuestionOption(
                        "محليًا على الجهاز",
                        "تخزين محلي على الجهاز فقط؛ لا حسابات ولا إرسال بيانات إلى أي خادم"
                    ),
                    QuestionOption(
                        "سحابيًا بحساب",
                        "مزامنة سحابية اختيارية بحساب وموافقة صريحة، مع عمل محلي عند غياب الاتصال"
                    )
                ),
                skipAssumptionAr = "تُخطي سؤال التخزين — الافتراض المعلن: حفظ محلي على الجهاز دون مزامنة"
            )
        }

        if (draft.features.any { it.contains("غير متصل") }) {
            questions += ClarifyingQuestion(
                id = "offline",
                textAr = "ماذا يعمل بالضبط عند غياب الاتصال؟",
                section = DraftSection.REQUIREMENTS,
                options = listOf(
                    QuestionOption(
                        "عرض المحفوظ فقط",
                        "عرض آخر بيانات محفوظة دون اتصال مع شارة واضحة أنها قديمة، ومنع العمليات التي تحتاج خادمًا"
                    ),
                    QuestionOption(
                        "عمل محلي كامل",
                        "عمل محلي كامل دون اتصال مع مزامنة لاحقة عند عودة الشبكة وسياسة تعارض معلنة"
                    )
                ),
                skipAssumptionAr = "تُخطي سؤال غياب الاتصال — الافتراض المعلن: عرض البيانات المحفوظة فقط"
            )
        }

        if (has("حساب", "تسجيل دخول") && !has("جوجل", "اجتماعي", "توثيق")) {
            questions += ClarifyingQuestion(
                id = "auth",
                textAr = "ما طريقة تسجيل الدخول؟",
                section = DraftSection.REQUIREMENTS,
                options = listOf(
                    QuestionOption(
                        "بريد وكلمة مرور",
                        "مصادقة بريد وكلمة مرور مع تحقق من المدخلات واستعادة كلمة المرور وانتهاء جلسة"
                    ),
                    QuestionOption(
                        "دخول اجتماعي",
                        "تسجيل دخول اجتماعي عبر مزود معتمد مع بديل بريد لمن لا يملك حسابًا اجتماعيًا"
                    ),
                    QuestionOption(
                        "وضع ضيف أولًا",
                        "استخدام فوري كضيف مع ترقية اختيارية لحساب دون فقد البيانات المحلية"
                    )
                ),
                skipAssumptionAr = "تُخطي سؤال الدخول — الافتراض المعلن: بريد وكلمة مرور"
            )
        }

        if (!has("لغة", "لغتين", "english", "ترجمة", "عربية", "عربي", "إنجليزية", "انجليزية")) {
            questions += ClarifyingQuestion(
                id = "language",
                textAr = "ما لغة واجهة التطبيق؟",
                section = DraftSection.REQUIREMENTS,
                options = listOf(
                    QuestionOption(
                        "العربية فقط",
                        "واجهة عربية RTL كاملة مع نصوص قابلة للترجمة لاحقًا دون إعادة بناء الشاشات"
                    ),
                    QuestionOption(
                        "العربية والإنجليزية",
                        "واجهة عربية RTL وإنجليزية LTR بتبديل فوري واتجاه صحيح لكل لغة"
                    )
                ),
                skipAssumptionAr = "تُخطي سؤال اللغة — الافتراض المعلن: العربية RTL فقط"
            )
        }

        return questions.distinctBy { it.id }.take(3)
    }

    /**
     * يطبق إجابة: يضيف أثرها إلى القسم المستهدف فقط، ويوثق الاختيار في
     * الافتراضات، ويزيل نص السؤال من قائمة أسئلة المسودة إن وُجد.
     */
    fun apply(draft: AnalysisDraft, question: ClarifyingQuestion, option: QuestionOption): AnalysisDraft {
        require(option in question.options) { "خيار لا ينتمي إلى هذا السؤال" }
        val note = "إجابة سؤال «${question.textAr}»: ${option.labelAr}"
        return when (question.section) {
            DraftSection.REQUIREMENTS -> draft.copy(
                requirements = (draft.requirements + option.effectAr).distinct(),
                assumptions = (draft.assumptions + note).distinct(),
                questions = draft.questions.filterNot { it.contains(question.textAr) }
            )
            DraftSection.CONSTRAINTS -> draft.copy(
                constraints = (draft.constraints + option.effectAr).distinct(),
                assumptions = (draft.assumptions + note).distinct(),
                questions = draft.questions.filterNot { it.contains(question.textAr) }
            )
        }
    }

    /** التخطي لا يخمن بصمت: افتراض معلن يظهر في قسم الافتراضات. */
    fun skip(draft: AnalysisDraft, question: ClarifyingQuestion): AnalysisDraft =
        draft.copy(
            assumptions = (draft.assumptions + question.skipAssumptionAr).distinct(),
            questions = draft.questions.filterNot { it.contains(question.textAr) }
        )

    /**
     * تناقضات صريحة في الوصف تُعرض للمستخدم قبل التوليد؛ لا تُحل تلقائيًا.
     */
    fun contradictions(idea: String): List<String> {
        val text = ArabicSearch.normalize(idea)
        fun has(vararg keys: String) = keys.any { text.contains(ArabicSearch.normalize(it)) }
        val warnings = mutableListOf<String>()
        if (has("بدون إنترنت", "دون إنترنت", "أوفلاين") &&
            has("مزامنة سحابية", "سحابي فقط", "لا يعمل دون اتصال")
        ) {
            warnings += "تناقض محتمل: طلبت العمل دون إنترنت ومزامنة سحابية إلزامية معًا؛ حدّد أيهما الأساس."
        }
        if (has("واجهة فقط") && has("قاعدة بيانات", "تسجيل الدخول", "دفع")) {
            warnings += "تناقض محتمل: «واجهة فقط» مع حسابات أو دفع أو قاعدة بيانات يعني منطقًا خلفيًا؛ راجع نوع الطلب."
        }
        if (has("بدون إنترنت", "دون إنترنت") && has("بوابة دفع", "دفع إلكتروني")) {
            warnings += "تناقض محتمل: الدفع الإلكتروني يحتاج اتصالًا لحظة الدفع؛ حدّد ما يعمل دون اتصال بالضبط."
        }
        return warnings
    }
}
