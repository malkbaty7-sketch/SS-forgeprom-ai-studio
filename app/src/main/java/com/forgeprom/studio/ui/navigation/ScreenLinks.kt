package com.forgeprom.studio.ui.navigation

/**
 * خريطة الروابط المرئية بين الشاشات (v2.1) — منطق نقي بلا Compose حتى
 * تُختبر بقاعدة «لا شاشة يتيمة»: كل مسار له مدخل مرئي واحد على الأقل
 * (تبويب سفلي، قائمة علوية، اختصار رئيسية، رابط ذات صلة، أو تدفق عمل
 * مثل إنشاء ← تحليل ← نتيجة)، وكل شاشة تفصيلية لها طريق عودة مرئي
 * إلى تبويب أو شاشة أب. الروابط هنا تصف ما تعرضه الواجهة فعلًا؛ عند
 * إضافة رابط جديد في شاشة أضفه هنا ليبقى الاختبار صادقًا.
 */
data class ScreenLink(
    val fromRoute: String,
    val toRoute: String,
    val labelAr: String
)

object ScreenLinks {

    /** كل المسارات المسجلة في ForgePromNavGraph. */
    val allRoutes: List<String> = listOf(
        Destinations.DASHBOARD,
        Destinations.CREATE,
        Destinations.PROJECTS,
        Destinations.MODELS,
        Destinations.SETTINGS,
        Destinations.ABOUT,
        Destinations.ANALYSIS,
        Destinations.RESULT,
        Destinations.IMAGE,
        Destinations.BACKUP,
        Destinations.PROMPT_LIBRARY,
        Destinations.TEMPLATES,
        Destinations.STORY_BOOKS,
        Destinations.PROVIDERS,
        Destinations.CINEMATIC,
        Destinations.PROJECT_DETAIL,
        Destinations.PROJECT_CONVERSATIONS,
        Destinations.PROJECT_CHAT,
        Destinations.EDITOR
    )

    /** أقسام الاستوديو التي يجب أن تصلها اختصارات الرئيسية مباشرة. */
    val dashboardSections: List<String> = listOf(
        Destinations.CREATE,
        Destinations.PROJECTS,
        Destinations.CINEMATIC,
        Destinations.TEMPLATES,
        Destinations.PROMPT_LIBRARY,
        Destinations.STORY_BOOKS,
        Destinations.IMAGE,
        Destinations.BACKUP,
        Destinations.MODELS
    )

    private fun link(from: String, to: String, labelAr: String) = ScreenLink(from, to, labelAr)

    val links: List<ScreenLink> = buildList {
        // التبويبات السفلية/الجانبية مرئية من كل شاشة غير كاملة الشاشة،
        // وتُمثَّل هنا من الرئيسية حتى لا تُعدّ يتيمة.
        Destinations.bottomTabs
            .filter { it != Destinations.DASHBOARD }
            .forEach { add(link(Destinations.DASHBOARD, it, "تبويب رئيسي")) }

        // اختصارات أقسام الاستوديو في الرئيسية.
        add(link(Destinations.DASHBOARD, Destinations.CREATE, "إنشاء موجه جديد"))
        add(link(Destinations.DASHBOARD, Destinations.PROJECTS, "المشاريع"))
        add(link(Destinations.DASHBOARD, Destinations.CINEMATIC, "برومبتات فيديو سينمائي"))
        add(link(Destinations.DASHBOARD, Destinations.TEMPLATES, "القوالب الذهبية"))
        add(link(Destinations.DASHBOARD, Destinations.PROMPT_LIBRARY, "الموجهات السابقة المحفوظة"))
        add(link(Destinations.DASHBOARD, Destinations.STORY_BOOKS, "مكتبة الكتب المحلية"))
        add(link(Destinations.DASHBOARD, Destinations.IMAGE, "تحليل صورة واجهة"))
        add(link(Destinations.DASHBOARD, Destinations.BACKUP, "النسخ الاحتياطي"))
        add(link(Destinations.DASHBOARD, Destinations.MODELS, "المحركات والمزوّدون"))
        add(link(Destinations.DASHBOARD, Destinations.ABOUT, "حول التطبيق وسجل الميزات"))

        // تدفق الإنشاء: إنشاء ← تحليل ← نتيجة، وروابط ذات صلة من كل مرحلة.
        add(link(Destinations.CREATE, Destinations.ANALYSIS, "تحليل الفكرة"))
        add(link(Destinations.CREATE, Destinations.RESULT, "النتيجة"))
        add(link(Destinations.CREATE, Destinations.MODELS, "المحركات"))
        add(link(Destinations.CREATE, Destinations.TEMPLATES, "القوالب"))
        add(link(Destinations.ANALYSIS, Destinations.RESULT, "اعتماد التحليل"))
        add(link(Destinations.ANALYSIS, Destinations.CREATE, "تعديل الفكرة"))
        add(link(Destinations.ANALYSIS, Destinations.TEMPLATES, "القوالب"))
        add(link(Destinations.RESULT, Destinations.PROJECT_DETAIL, "حفظ في مشروع"))
        add(link(Destinations.RESULT, Destinations.EDITOR, "حفظ وفتح في المحرر"))
        add(link(Destinations.RESULT, Destinations.PROJECTS, "مشاريعي"))
        add(link(Destinations.RESULT, Destinations.CREATE, "إنشاء جديد"))
        add(link(Destinations.RESULT, Destinations.TEMPLATES, "القوالب"))
        add(link(Destinations.RESULT, Destinations.PROMPT_LIBRARY, "مكتبة الموجهات"))

        // الصورة: اعتماد التحليل + روابط ذات صلة.
        add(link(Destinations.IMAGE, Destinations.ANALYSIS, "اعتماد التحليل وفتح شاشة التحليل"))
        add(link(Destinations.IMAGE, Destinations.CREATE, "إنشاء موجه"))
        add(link(Destinations.IMAGE, Destinations.PROJECTS, "المشاريع"))
        add(link(Destinations.IMAGE, Destinations.TEMPLATES, "القوالب"))

        // المشاريع وتفاصيلها ومحادثاتها والمحرر.
        add(link(Destinations.PROJECTS, Destinations.PROJECT_DETAIL, "فتح المشروع"))
        add(link(Destinations.PROJECTS, Destinations.CREATE, "إنشاء موجه"))
        add(link(Destinations.PROJECTS, Destinations.IMAGE, "تحليل صورة"))
        add(link(Destinations.PROJECTS, Destinations.PROMPT_LIBRARY, "مكتبة الموجهات"))
        add(link(Destinations.PROJECTS, Destinations.TEMPLATES, "القوالب"))
        add(link(Destinations.PROJECTS, Destinations.STORY_BOOKS, "الكتب"))
        add(link(Destinations.PROJECTS, Destinations.MODELS, "المحركات"))
        add(link(Destinations.PROJECTS, Destinations.SETTINGS, "الإعدادات"))
        add(link(Destinations.PROJECT_DETAIL, Destinations.EDITOR, "فتح في المحرر"))
        add(link(Destinations.PROJECT_DETAIL, Destinations.PROJECT_CONVERSATIONS, "محادثات المشروع"))
        add(link(Destinations.PROJECT_DETAIL, Destinations.CINEMATIC, "السينمائي والمشاهد"))
        add(link(Destinations.PROJECT_DETAIL, Destinations.CREATE, "إنشاء موجه جديد"))
        add(link(Destinations.PROJECT_DETAIL, Destinations.TEMPLATES, "القوالب"))
        add(link(Destinations.PROJECT_DETAIL, Destinations.BACKUP, "النسخ الاحتياطي"))
        add(link(Destinations.PROJECT_DETAIL, Destinations.PROJECTS, "كل المشاريع"))
        add(link(Destinations.PROJECT_CONVERSATIONS, Destinations.PROJECT_CHAT, "فتح المحادثة"))
        add(link(Destinations.PROJECT_CONVERSATIONS, Destinations.PROJECT_DETAIL, "تفاصيل المشروع"))
        add(link(Destinations.PROJECT_CHAT, Destinations.MODELS, "المحركات"))
        add(link(Destinations.PROJECT_CHAT, Destinations.SETTINGS, "الإعدادات"))
        add(link(Destinations.PROJECT_CHAT, Destinations.PROJECT_CONVERSATIONS, "كل المحادثات"))
        add(link(Destinations.EDITOR, Destinations.CINEMATIC, "السينمائي"))
        add(link(Destinations.EDITOR, Destinations.PROJECTS, "المشاريع"))
        add(link(Destinations.EDITOR, Destinations.PROMPT_LIBRARY, "مكتبة الموجهات"))

        // السينمائي والقوالب والمكتبات والكتب.
        add(link(Destinations.CINEMATIC, Destinations.PROJECT_DETAIL, "حفظ كمشروع"))
        add(link(Destinations.CINEMATIC, Destinations.PROJECTS, "المشاريع"))
        add(link(Destinations.CINEMATIC, Destinations.CREATE, "إنشاء موجه"))
        add(link(Destinations.CINEMATIC, Destinations.TEMPLATES, "القوالب"))
        add(link(Destinations.CINEMATIC, Destinations.STORY_BOOKS, "مكتبة الكتب"))
        add(link(Destinations.TEMPLATES, Destinations.CREATE, "تطبيق القالب"))
        add(link(Destinations.TEMPLATES, Destinations.PROMPT_LIBRARY, "مكتبة الموجهات"))
        add(link(Destinations.TEMPLATES, Destinations.CINEMATIC, "السينمائي"))
        add(link(Destinations.PROMPT_LIBRARY, Destinations.EDITOR, "فتح في المحرر"))
        add(link(Destinations.PROMPT_LIBRARY, Destinations.CREATE, "إنشاء موجه جديد"))
        add(link(Destinations.PROMPT_LIBRARY, Destinations.TEMPLATES, "القوالب"))
        add(link(Destinations.PROMPT_LIBRARY, Destinations.PROJECTS, "المشاريع"))
        add(link(Destinations.STORY_BOOKS, Destinations.CINEMATIC, "صانع برومبتات الفيديو"))
        add(link(Destinations.STORY_BOOKS, Destinations.CREATE, "إنشاء موجه"))
        add(link(Destinations.STORY_BOOKS, Destinations.BACKUP, "النسخ الاحتياطي"))

        // المحركات وجهة واحدة للمزوّدين (قرار v1.8)؛ الإعدادات والنسخ وحول.
        add(link(Destinations.MODELS, Destinations.PROVIDERS, "إدارة مزوّدي الذكاء الاصطناعي"))
        add(link(Destinations.MODELS, Destinations.CREATE, "إنشاء موجه"))
        add(link(Destinations.MODELS, Destinations.BACKUP, "النسخ الاحتياطي"))
        add(link(Destinations.MODELS, Destinations.SETTINGS, "الإعدادات"))
        add(link(Destinations.PROVIDERS, Destinations.MODELS, "رجوع إلى المحركات"))
        add(link(Destinations.PROVIDERS, Destinations.BACKUP, "النسخ الاحتياطي"))
        add(link(Destinations.PROVIDERS, Destinations.ABOUT, "حول التطبيق"))
        add(link(Destinations.SETTINGS, Destinations.BACKUP, "النسخ الاحتياطي"))
        add(link(Destinations.SETTINGS, Destinations.ABOUT, "حول التطبيق"))
        add(link(Destinations.BACKUP, Destinations.PROJECTS, "المشاريع"))
        add(link(Destinations.BACKUP, Destinations.SETTINGS, "الإعدادات"))
        add(link(Destinations.BACKUP, Destinations.ABOUT, "حول التطبيق"))
        add(link(Destinations.ABOUT, Destinations.CREATE, "إنشاء موجه جديد"))
        add(link(Destinations.ABOUT, Destinations.SETTINGS, "الإعدادات"))
        add(link(Destinations.ABOUT, Destinations.BACKUP, "النسخ الاحتياطي"))
    }

    fun linksFrom(route: String): List<ScreenLink> = links.filter { it.fromRoute == route }

    fun inboundRoutes(route: String): List<String> =
        links.filter { it.toRoute == route }.map { it.fromRoute }.distinct()

    /**
     * مسارات بلا أي مدخل مرئي. الرئيسية مستثناة لأنها وجهة البدء،
     * والتبويبات لها مداخلها من الشريط السفلي/الجانبي.
     */
    fun orphanRoutes(): List<String> = allRoutes.filter { route ->
        route != Destinations.DASHBOARD && inboundRoutes(route).isEmpty()
    }

    /** شاشات تفصيلية لا تملك رابطًا مرئيًا يعود بها إلى تبويب أو أب. */
    fun routesWithoutReturn(): List<String> {
        val anchors = Destinations.bottomTabs.toSet() + setOf(
            Destinations.PROJECT_DETAIL,
            Destinations.PROJECT_CONVERSATIONS
        )
        return allRoutes.filter { route ->
            route !in Destinations.bottomTabs &&
                linksFrom(route).none { it.toRoute in anchors }
        }
    }
}
