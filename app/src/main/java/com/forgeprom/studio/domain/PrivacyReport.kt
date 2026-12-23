package com.forgeprom.studio.domain

/**
 * v2.0 — شاشة خصوصية حية: تُبنى من حالة الموافقة والاتصالات الفعلية،
 * لا من نص تسويقي ثابت. كل سطر يصف ما يغادر الجهاز فعلًا ومتى، أو
 * يؤكد أنه لا يغادر. إن تغيرت الحالة تغير التقرير معها.
 */
object PrivacyReport {

    data class Line(
        val titleAr: String,
        val detailAr: String,
        /** true يعني أن محتوى قد يغادر الجهاز في الحالة الحالية. */
        val leavesDevice: Boolean
    )

    data class ConnectionSummary(
        val name: String,
        val isLocal: Boolean,
        val enabled: Boolean
    )

    fun build(
        cloudConsent: Boolean,
        connections: List<ConnectionSummary>,
        hasGateway: Boolean
    ): List<Line> {
        val cloudConnections = connections.filter { !it.isLocal && it.enabled }
        val localConnections = connections.filter { it.isLocal && it.enabled }
        val lines = mutableListOf<Line>()

        lines += if (cloudConsent) {
            Line(
                "موافقة السحابة: ممنوحة",
                "المهام السحابية التي تطلبها صراحةً قد ترسل محتواها إلى المزوّد الذي اخترته. " +
                    "سحب الموافقة يوقف الإرسال المستقبلي فورًا ويلغي مهام المشهد المعلّقة.",
                leavesDevice = true
            )
        } else {
            Line(
                "موافقة السحابة: مرفوضة (الوضع المحلي)",
                "لا يغادر أي محتوى جهازك إلى خدمة سحابية. المحرك المحلي والسينمائي " +
                    "والكتب والصور المحلية تعمل كاملة دون إنترنت.",
                leavesDevice = false
            )
        }

        lines += Line(
            "المحرك المحلي وصانع البرومبتات السينمائي",
            "يعملان على الجهاز فقط؛ لا شبكة ولا مفتاح ولا تتبع.",
            leavesDevice = false
        )

        if (localConnections.isNotEmpty()) {
            lines += Line(
                "اتصالات محلية على جهازك: " + localConnections.joinToString("، ") { it.name },
                "طلباتها تذهب إلى عنوان على الجهاز نفسه (مثل Ollama) ولا تحتاج موافقة سحابة " +
                    "لأن المحتوى لا يغادر الجهاز.",
                leavesDevice = false
            )
        }

        lines += if (cloudConnections.isEmpty()) {
            Line(
                "اتصالات مزوّدين سحابية مفعّلة: لا شيء",
                "حتى مع منح الموافقة، لا وجهة سحابية مهيأة الآن.",
                leavesDevice = false
            )
        } else {
            Line(
                "اتصالات سحابية مفعّلة: " + cloudConnections.joinToString("، ") { it.name },
                if (cloudConsent) {
                    "عند طلب توليد أو تحليل صورة أو اختبار اتصال، يذهب نص المهمة وسياقها " +
                        "ومفتاح الاتصال إلى مضيف ذلك المزوّد فقط، بلا إعادة توجيه لمضيف آخر. " +
                        "الصور تُعاد ترميزها وتُنقّى من EXIF قبل الإرسال."
                } else {
                    "مهيأة لكن محجوبة: الموافقة مرفوضة، فلا يُرسل إليها شيء — ولا حتى اختبار اتصال."
                },
                leavesDevice = cloudConsent
            )
        }

        lines += Line(
            "مكتبة الكتب وفهرسة القصة",
            if (cloudConsent && hasGateway) {
                "نص الكتب يبقى على الجهاز، ولا يذهب إلى بوابتك إلا عند فهرسة صريحة منك؛ " +
                    "عندها تُرسل المقتطفات لحساب التضمينات وتُخزن في قاعدة بوابتك."
            } else {
                "نص الكتب والإشارات والملاحظات على الجهاز فقط؛ الفهرسة السحابية إجراء صريح منفصل لا يحدث تلقائيًا."
            },
            leavesDevice = cloudConsent && hasGateway
        )

        lines += Line(
            "المفاتيح والنسخ الاحتياطي",
            "مفاتيح API مشفرة على الجهاز ولا تدخل النسخ الاحتياطي أبدًا. النسخة غير المشفرة " +
                "JSON واضح مسمّى كذلك، والمشفرة بكلمة سر لا تُحفظ؛ أين تضع الملف قرارك وحدك.",
            leavesDevice = false
        )

        lines += Line(
            "إيصال الطلبات",
            "كل توليد عبر مركز المزوّدين يعرض إيصالًا بالمزوّد والمحاولات وتقدير الرموز؛ " +
                "الإيصال في ذاكرة المحادثة فقط ولا يُحفظ على القرص.",
            leavesDevice = false
        )

        lines += Line(
            "لا إعلانات ولا تتبع",
            "لا مكتبات إعلانات أو تحليلات تتبع في التطبيق؛ القياس من اختبارات وقوائم قبول فقط.",
            leavesDevice = false
        )

        return lines
    }
}
