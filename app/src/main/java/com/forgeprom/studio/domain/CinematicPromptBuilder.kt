package com.forgeprom.studio.domain

/**
 * R29 — مولّد حزمة البرومبت السينمائي: تجميع نصوص نقي وحتمي،
 * بلا Android وبلا شبكة وبلا مفاتيح، قابل للاختبار على JVM.
 */
object CinematicPromptBuilder {

    private const val MODEST_CLAUSE = "modest dignified clothing, long sleeves, high neckline"
    private const val NO_TEXT_CLAUSE = "no text, no captions, no watermark"
    private const val LIVING_CLAUSE =
        "living scene: people, animals, water, cloth and smoke move naturally and " +
            "continuously; not a still image with camera movement"

    fun build(request: CinematicRequest): CinematicPack {
        val subject = subjectClause(request)
        val character = characterClause(request)

        val imagePrompt = joinClauses(
            request.shot.prompt,
            subject,
            character,
            request.era.prompt,
            request.light.prompt,
            request.mood.prompt,
            request.aspect.prompt,
            "photorealistic cinematic film still",
            "historically accurate costumes and architecture",
            "rich fine detail, expressive faces",
            if (request.modestDress) MODEST_CLAUSE else "",
            if (request.noOnScreenText) NO_TEXT_CLAUSE else ""
        )

        val motionPrompt = joinClauses(
            "${request.duration.seconds}-second cinematic video clip",
            request.camera.prompt,
            subject,
            character,
            if (request.liveMotion) LIVING_CLAUSE else "",
            request.light.prompt,
            request.mood.prompt,
            request.aspect.prompt,
            "smooth natural motion, consistent character identity, no morphing, no flicker"
        )

        val negativePrompt = joinClauses(
            "blurry, low quality, distorted faces, extra fingers, deformed hands, morphing, " +
                "flickering, watermark, logo, modern clothing, modern buildings, cars, phones, " +
                "anachronisms, cartoon, CGI look, oversaturated",
            if (request.noOnScreenText) "text, subtitles, captions, letters" else "",
            if (request.modestDress) "revealing clothing" else ""
        )

        val arabicReview = arabicReview(request)
        return CinematicPack(
            imagePrompt = imagePrompt,
            motionPrompt = motionPrompt,
            negativePrompt = negativePrompt,
            arabicReview = arabicReview,
            markdown = markdown(request, imagePrompt, motionPrompt, negativePrompt, arabicReview)
        )
    }

    /** اقتراح الوصف الإنجليزي من قاموس المصطلحات؛ اقتراح قابل للتحرير لا ترجمة. */
    fun suggestSubjectEn(ideaAr: String): String = CinematicGlossary.suggest(ideaAr)

    private fun subjectClause(request: CinematicRequest): String {
        val subject = request.subjectEn.trim()
        if (subject.isNotEmpty()) return subject
        // لا فشل صامت: سياق عربي مقتبس، والمراجعة العربية تنبّه أن الوصف فارغ.
        val idea = request.ideaAr.trim().replace("\n", " ")
        return "scene context (Arabic): \"$idea\""
    }

    private fun characterClause(request: CinematicRequest): String {
        val character = request.characterEn.trim()
        if (character.isEmpty()) return ""
        return "the same character in every shot: $character, " +
            "identical face, hairstyle and costume throughout"
    }

    private fun joinClauses(vararg clauses: String): String =
        clauses.map { it.trim() }.filter { it.isNotEmpty() }.joinToString(", ")

    private fun arabicReview(request: CinematicRequest): String {
        val lines = mutableListOf<String>()
        lines += "الفكرة: " + request.ideaAr.trim()
        if (request.characterNameAr.isNotBlank() || request.characterEn.isNotBlank()) {
            lines += "الشخصية الثابتة: " + request.characterNameAr.trim() +
                if (request.characterEn.isNotBlank()) " — " + request.characterEn.trim() else ""
        }
        lines += "النسبة والمدة: ${request.aspect.label} (${request.aspect.sizeHint}) · ${request.duration.label}"
        lines += "اللقطة والكاميرا: ${request.shot.label} · ${request.camera.label}"
        lines += "الإضاءة والبيئة والمزاج: ${request.light.label} · ${request.era.label} · ${request.mood.label}"
        val options = mutableListOf<String>()
        if (request.liveMotion) options += "مشهد حي متحرك"
        if (request.modestDress) options += "حشمة تاريخية"
        if (request.noOnScreenText) options += "بلا نص على الشاشة"
        if (options.isNotEmpty()) lines += "خيارات: " + options.joinToString("، ")
        if (request.voiceoverAr.isNotBlank()) {
            lines += "سطر التعليق الصوتي: " + request.voiceoverAr.trim()
        }
        lines += "تنبيهات صادقة:"
        if (request.subjectEn.isBlank()) {
            lines += "- الوصف الإنجليزي فارغ؛ أُدرجت الفكرة العربية كسياق مقتبس. " +
                "راجع الوصف الإنجليزي واكتبه قبل النسخ، فالتوليد المحلي لا يترجم الجمل الحرة."
        } else {
            lines += "- راجع الوصف الإنجليزي قبل النسخ؛ التوليد المحلي يقترح مصطلحات ولا يترجم الجمل الحرة."
        }
        lines += "- المدة في برومبت الحركة وصفية؛ المدة الفعلية يضبطها تطبيق توليد الفيديو الخارجي."
        lines += "- بعض مولدات الفيديو لا تقبل برومبتًا سلبيًا منفصلًا؛ عندها الصقه في نهاية " +
            "برومبت الحركة بعد كلمة Avoid:"
        if (request.characterEn.isNotBlank()) {
            lines += "- عبارة ثبات الشخصية ترفع احتمال الاستمرارية ولا تضمنها؛ " +
                "الضمان الأقوى صورة مرجعية في تطبيق التوليد."
        }
        lines += "- القوالب والشذرات توجيه فني للاستمرارية، لا حقائق تاريخية موثقة؛ " +
            "مواضع الخلاف التاريخي مسؤولية مراجعتك."
        return lines.joinToString("\n")
    }

    private fun markdown(
        request: CinematicRequest,
        imagePrompt: String,
        motionPrompt: String,
        negativePrompt: String,
        arabicReview: String
    ): String {
        val title = request.ideaAr.trim().replace("\n", " ").take(40)
        val builder = StringBuilder()
        builder.appendLine("# حزمة برومبت سينمائي — $title")
        builder.appendLine(
            "- النسبة: ${request.aspect.ratio} (${request.aspect.sizeHint}) · " +
                "المدة: ${request.duration.label} · اللقطة: ${request.shot.label} · " +
                "الكاميرا: ${request.camera.label}"
        )
        builder.appendLine()
        builder.appendLine("## برومبت الصورة (EN)")
        builder.appendLine(imagePrompt)
        builder.appendLine()
        builder.appendLine("## برومبت حركة الفيديو (EN)")
        builder.appendLine(motionPrompt)
        builder.appendLine()
        builder.appendLine("## البرومبت السلبي (EN)")
        builder.appendLine(negativePrompt)
        builder.appendLine()
        builder.appendLine("## المراجعة العربية")
        builder.appendLine(arabicReview)
        if (request.voiceoverAr.isNotBlank()) {
            builder.appendLine()
            builder.appendLine("## سطر التعليق الصوتي")
            builder.appendLine(request.voiceoverAr.trim())
        }
        return builder.toString().trimEnd()
    }
}
