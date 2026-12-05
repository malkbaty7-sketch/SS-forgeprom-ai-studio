package com.forgeprom.studio.core.ai

/**
 * R22 — نموذج تحليل واجهة منظّم (UI Spec) بديلاً تدريجياً للنموذج المسطح
 * [ImageAnalysisResult]. كل المواضع نسبية 0..1000 من أعلى اليسار (كما في نماذج
 * الرؤية الحديثة) وتُحوَّل عند العرض/التخزين لأبعاد الصورة الفعلية ثم لـdp.
 */

data class NormalizedBox(val x1: Int = 0, val y1: Int = 0, val x2: Int = 0, val y2: Int = 0) {
    val width: Int get() = (x2 - x1).coerceAtLeast(0)
    val height: Int get() = (y2 - y1).coerceAtLeast(0)
    val centerX: Float get() = (x1 + x2) / 2f
    val centerY: Float get() = (y1 + y2) / 2f
    val isDegenerate: Boolean get() = width <= 0 || height <= 0

    fun coerced(): NormalizedBox {
        val a = x1.coerceIn(0, 1000); val b = x2.coerceIn(0, 1000)
        val c = y1.coerceIn(0, 1000); val d = y2.coerceIn(0, 1000)
        return NormalizedBox(minOf(a, b), minOf(c, d), maxOf(a, b), maxOf(c, d))
    }

    fun iou(other: NormalizedBox): Float {
        val ix1 = maxOf(x1, other.x1); val iy1 = maxOf(y1, other.y1)
        val ix2 = minOf(x2, other.x2); val iy2 = minOf(y2, other.y2)
        val inter = (ix2 - ix1).coerceAtLeast(0) * (iy2 - iy1).coerceAtLeast(0)
        val union = width * height + other.width * other.height - inter
        return if (union <= 0) 0f else inter.toFloat() / union.toFloat()
    }

    fun containsPoint(x: Int, y: Int): Boolean = x in x1..x2 && y in y1..y2
}

/** أنواع عناصر الواجهة المغلقة — لكل نوع اسمه التقني في Compose وViews. */
enum class UiElementType(val technicalLabel: String, val viewsLabel: String, val labelAr: String) {
    TOP_APP_BAR("TopAppBar (Material3)", "Toolbar / AppBarLayout", "شريط علوي"),
    BOTTOM_NAVIGATION("NavigationBar (Material3)", "BottomNavigationView", "تنقل سفلي"),
    TAB_BAR("TabRow (Material3)", "TabLayout", "شريط تبويبات"),
    BUTTON("Button (Material3)", "MaterialButton", "زر"),
    FILLED_BUTTON("Button (Material3)", "MaterialButton", "زر مميز"),
    TEXT_BUTTON("TextButton (Material3)", "MaterialButton (Text)", "زر نصي"),
    ICON_BUTTON("IconButton (Material3)", "ImageButton / IconButton", "زر أيقونة"),
    FAB("FloatingActionButton (Material3)", "FloatingActionButton", "زر عائم"),
    TEXT_FIELD("OutlinedTextField (Material3)", "TextInputLayout / EditText", "حقل نص"),
    SEARCH_FIELD("SearchBar (Material3)", "SearchView", "حقل بحث"),
    CARD("Card (Material3)", "CardView / MaterialCardView", "بطاقة"),
    LIST_ITEM("ListItem (Material3)", "RecyclerView item", "عنصر قائمة"),
    RECYCLER_LIST("LazyColumn / RecyclerView", "RecyclerView", "قائمة متكررة"),
    GRID_ITEM("LazyVerticalGrid item", "RecyclerView GridLayout", "عنصر شبكة"),
    IMAGE("Image (Compose)", "ImageView", "صورة"),
    ICON("Icon (Material)", "ImageView (vector)", "أيقونة"),
    TEXT("Text (Material3)", "TextView", "نص"),
    HEADING("Text (titleLarge)", "TextView (title)", "عنوان"),
    CHIP("AssistChip / FilterChip", "Chip / ChipGroup", "شريحة"),
    SWITCH("Switch (Material3)", "Switch / SwitchMaterial", "مفتاح تشغيل"),
    CHECKBOX("Checkbox (Material3)", "CheckBox / MaterialCheckBox", "خانة اختيار"),
    RADIO("RadioButton (Material3)", "RadioButton", "زر اختيار"),
    SLIDER("Slider (Material3)", "Slider (Material)", "منزلق"),
    PROGRESS_BAR("CircularProgressIndicator", "ProgressBar", "مؤشر تقدم"),
    DIALOG("AlertDialog (Material3)", "AlertDialog / Dialog", "حوار"),
    BOTTOM_SHEET("ModalBottomSheet", "BottomSheetDialog", "لوح سفلي"),
    DIVIDER("HorizontalDivider", "Divider / View", "فاصل"),
    AVATAR("Avatar / Image", "CircleImageView", "صورة رمزية"),
    BADGE("Badge (Material3)", "BadgeDrawable", "شارة"),
    CAROUSEL("HorizontalPager", "ViewPager2", "عارض أفقي"),
    UNKNOWN("View (غير مصنف)", "View", "عنصر غير مصنف");

    companion object {
        fun fromName(name: String?): UiElementType =
            entries.firstOrNull { it.name.equals(name?.trim(), ignoreCase = true) } ?: UNKNOWN
    }
}

enum class ElementState(val labelAr: String) {
    NONE("—"), SELECTED("محدد"), DISABLED("معطّل"), FILLED("ممتلئ"),
    EMPTY_HINT("تلميح فارغ"), ACTIVE_TAB("تبويب نشط"), CHECKED("مُعلَّم"),
    UNCHECKED("غير مُعلَّم"), LOADING("تحميل"), BADGE("يحمل شارة");

    companion object {
        fun fromName(name: String?): ElementState =
            entries.firstOrNull { it.name.equals(name?.trim(), ignoreCase = true) } ?: NONE
    }
}

enum class ColorRole(val labelAr: String) {
    BACKGROUND("الخلفية"), SURFACE("السطح"), TEXT("النص"),
    PRIMARY("الأساسي"), ACCENT("التمييز"), BORDER("الحدود");

    companion object {
        fun fromName(name: String?): ColorRole =
            entries.firstOrNull { it.name.equals(name?.trim(), ignoreCase = true) } ?: SURFACE
    }
}

enum class TextScript { ARABIC, LATIN, MIXED }

enum class LayoutDirection { RTL, LTR, MIXED }

enum class AnalysisSource { LOCAL, CLOUD, MERGED }

data class UiElement(
    val id: String = "",
    val type: UiElementType = UiElementType.UNKNOWN,
    val bounds: NormalizedBox = NormalizedBox(),
    val text: String? = null,
    val icon: String? = null,
    val backgroundHex: String? = null,
    val contentHex: String? = null,
    val state: ElementState = ElementState.NONE,
    val confidence: Float = 0f,
    val children: List<UiElement> = emptyList()
)

data class OcrBlock(
    val text: String,
    val bounds: NormalizedBox,
    val script: TextScript = TextScript.LATIN,
    val confidence: Float = 0f,
    val elementId: String? = null
)

data class PaletteColor(
    val hex: String,
    val role: ColorRole,
    val coveragePercent: Float = 0f,
    val familyAr: String = "",
    val familyEn: String = ""
)

data class UiGeometry(
    val hasStatusBar: Boolean = false,
    val hasBottomNav: Boolean = false,
    val cornerRadiusCategory: String = "",
    val bodyTextSp: Int? = null,
    val headingTextSp: Int? = null
)

data class UiAnalysisResult(
    val screenType: String = "غير محدد",
    val direction: LayoutDirection = LayoutDirection.LTR,
    val isDark: Boolean? = null,
    val elements: List<UiElement> = emptyList(),
    val ocrBlocks: List<OcrBlock> = emptyList(),
    val palette: List<PaletteColor> = emptyList(),
    val geometry: UiGeometry = UiGeometry(),
    val assumptions: List<String> = emptyList(),
    val confidence: Float = 0f,
    val source: AnalysisSource = AnalysisSource.LOCAL,
    val sourceLabel: String = ""
) {
    /** ترتيب العناصر بترتيب قراءة الاتجاه (يمين→يسار للعربية). */
    fun elementsInReadingOrder(): List<UiElement> = elements.sortedWith(
        compareBy<UiElement> { (it.bounds.centerY / 60f).toInt() }
            .thenBy { if (direction == LayoutDirection.RTL) -it.bounds.centerX else it.bounds.centerX }
    )
}

fun detectTextScript(text: String): TextScript {
    var arabic = false; var latin = false
    for (ch in text) {
        when {
            ch in '\u0600'..'\u06FF' || ch in '\u0750'..'\u077F' ||
                ch in '\uFB50'..'\uFDFF' || ch in '\uFE70'..'\uFEFF' -> arabic = true
            ch in 'A'..'Z' || ch in 'a'..'z' -> latin = true
        }
    }
    return when {
        arabic && latin -> TextScript.MIXED
        arabic -> TextScript.ARABIC
        else -> TextScript.LATIN
    }
}

/** تحويل النتيجة المنظمة إلى النموذج المسطح القديم (توافق خلفي كامل). */
fun UiAnalysisResult.toImageAnalysisResult(): ImageAnalysisResult {
    val ordered = elementsInReadingOrder()
    val components = ordered.map { el ->
        buildString {
            append(el.type.labelAr)
            el.text?.takeIf { it.isNotBlank() }?.let { append(": ").append(it.take(60)) }
            el.icon?.takeIf { it.isNotBlank() }?.let { append(" [").append(it).append("]") }
        }
    }
    val colors = LinkedHashMap<String, String>()
    palette.forEach { colors[it.role.name.lowercase()] = it.hex }
    val states = ordered.mapNotNull {
        if (it.state == ElementState.NONE) null else "${it.type.labelAr}: ${it.state.labelAr}"
    }.distinct()
    val layout = buildString {
        append("نوع الشاشة: ").append(screenType)
        append("؛ الاتجاه: ").append(direction.name)
        if (isDark != null) append("؛ ").append(if (isDark == true) "داكن" else "فاتح")
        append("؛ عناصر: ").append(elements.size).append("؛ نصوص OCR: ").append(ocrBlocks.size)
        if (geometry.hasStatusBar) append("؛ شريط حالة")
        if (geometry.hasBottomNav) append("؛ تنقل سفلي")
    }
    return ImageAnalysisResult(
        screenType = screenType,
        components = components,
        colors = colors,
        layout = layout,
        states = states,
        assumptions = assumptions,
        confidence = confidence.coerceIn(0f, 1f),
        rawText = ocrBlocks.joinToString("\n") { it.text },
        ui = this
    )
}

/** تغليف نتيجة قديمة (بلا بنية) في النموذج الجديد دون اختلاق مواضع. */
fun ImageAnalysisResult.toUiAnalysis(source: AnalysisSource, sourceLabel: String): UiAnalysisResult {
    if (ui != null) return ui
    val palette = colors.entries.mapNotNull { (k, v) ->
        val role = ColorRole.fromName(k.uppercase())
        if (v.startsWith("#")) PaletteColor(v.uppercase(), role) else null
    }
    val dirText = ocrBlocksDirectionHint(rawText)
    return UiAnalysisResult(
        screenType = screenType,
        direction = dirText,
        elements = components.mapIndexed { i, c ->
            UiElement(id = "legacy-$i", type = UiElementType.UNKNOWN, text = c.takeIf { it.isNotBlank() })
        },
        palette = palette,
        assumptions = assumptions,
        confidence = confidence.coerceIn(0f, 1f),
        source = source,
        sourceLabel = sourceLabel
    )
}

private fun ocrBlocksDirectionHint(text: String): LayoutDirection = when (detectTextScript(text)) {
    TextScript.ARABIC -> LayoutDirection.RTL
    TextScript.MIXED -> LayoutDirection.MIXED
    TextScript.LATIN -> LayoutDirection.LTR
}
