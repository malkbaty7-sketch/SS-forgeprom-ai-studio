package com.forgeprom.studio.core.ai

/**
 * R27 — توليد هيكل كود Compose من شجرة عناصر التحليل المنظم.
 * مسودة تقريبية قابلة للتحرير للاستلهام: أسماء مكونات حقيقية، نصوص OCR
 * الحقيقية، وألوان اللوحة كقيم لونية — بلا أي ادعاء بمطابقة الأصل.
 */
object UiCodeSkeleton {

    fun generate(ui: UiAnalysisResult): String {
        val bg = ui.palette.firstOrNull { it.role == ColorRole.BACKGROUND }?.hex
        val primary = ui.palette.firstOrNull { it.role == ColorRole.PRIMARY }?.hex
        val sb = StringBuilder()
        sb.appendLine("// هيكل Compose مولّد من تحليل صورة — مسودة استلهام تقريبية، راجع المواضع والألوان قبل الاعتماد.")
        sb.appendLine("import androidx.compose.foundation.background")
        sb.appendLine("import androidx.compose.foundation.layout.*")
        sb.appendLine("import androidx.compose.material3.*")
        sb.appendLine("import androidx.compose.runtime.Composable")
        sb.appendLine("import androidx.compose.ui.Modifier")
        sb.appendLine("import androidx.compose.ui.graphics.Color")
        sb.appendLine("import androidx.compose.ui.unit.dp")
        sb.appendLine()
        sb.appendLine("@Composable")
        sb.appendLine("fun InspiredScreen() {")
        if (bg != null) sb.appendLine("    val screenBackground = ${colorLiteral(bg)}")
        if (primary != null) sb.appendLine("    val primaryColor = ${colorLiteral(primary)}")
        sb.appendLine("    Column(")
        sb.appendLine("        modifier = Modifier.fillMaxSize()")
        if (bg != null) sb.appendLine("            .background(screenBackground)")
        sb.appendLine("            .padding(16.dp)")
        sb.appendLine("    ) {")
        val elements = ui.elementsInReadingOrder()
        if (elements.isEmpty()) {
            sb.appendLine("        // لم تُكتشف عناصر — أضف محتوى الشاشة هنا يدوياً")
        } else {
            elements.forEach { el -> appendElement(sb, el, "        ") }
        }
        sb.appendLine("    }")
        sb.appendLine("}")
        return sb.toString()
    }

    private fun appendElement(sb: StringBuilder, el: UiElement, indent: String) {
        val text = el.text?.trim().orEmpty()
        when (el.type) {
            UiElementType.TOP_APP_BAR -> {
                sb.appendLine("${indent}// شريط علوي (TopAppBar) — الموضع التقريبي: ${boundsText(el)}")
                sb.appendLine("${indent}TopAppBar(title = { Text(${quoted(text.ifBlank { "\"عنوان الشاشة\"" })}) })")
            }
            UiElementType.BOTTOM_NAVIGATION, UiElementType.TAB_BAR ->
                sb.appendLine("${indent}// تنقل سفلي/تبويبات (NavigationBar) — ${boundsText(el)}")
            UiElementType.FILLED_BUTTON, UiElementType.BUTTON ->
                sb.appendLine("${indent}Button(onClick = { /* TODO */ }) { Text(${quoted(text.ifBlank { "\"زر\"" })}) }")
            UiElementType.TEXT_BUTTON ->
                sb.appendLine("${indent}TextButton(onClick = { /* TODO */ }) { Text(${quoted(text.ifBlank { "\"زر نصي\"" })}) }")
            UiElementType.ICON_BUTTON ->
                sb.appendLine("${indent}IconButton(onClick = { /* TODO */ }) { /* أيقونة: ${el.icon ?: "غير مصنفة"} */ }")
            UiElementType.FAB ->
                sb.appendLine("${indent}FloatingActionButton(onClick = { /* TODO */ }) { /* أيقونة: ${el.icon ?: "+"} */ }")
            UiElementType.TEXT_FIELD, UiElementType.SEARCH_FIELD ->
                sb.appendLine("${indent}OutlinedTextField(value = \"\", onValueChange = {}, label = { Text(${quoted(text.ifBlank { "\"تسمية الحقل\"" })}) })")
            UiElementType.HEADING ->
                sb.appendLine("${indent}Text(${quoted(text.ifBlank { "\"عنوان\"" })}, style = MaterialTheme.typography.titleLarge)")
            UiElementType.TEXT ->
                sb.appendLine("${indent}Text(${quoted(text.ifBlank { "\"نص\"" })}, style = MaterialTheme.typography.bodyMedium)")
            UiElementType.CARD, UiElementType.LIST_ITEM -> {
                sb.appendLine("${indent}Card {")
                sb.appendLine("${indent}    Text(${quoted(text.ifBlank { "\"محتوى البطاقة\"" })}, modifier = Modifier.padding(16.dp))")
                sb.appendLine("${indent}}")
            }
            UiElementType.RECYCLER_LIST ->
                sb.appendLine("${indent}// قائمة متكررة (LazyColumn) — عناصرها:")
            UiElementType.IMAGE, UiElementType.AVATAR ->
                sb.appendLine("${indent}// صورة: ضع AsyncImage/Coil هنا — ${boundsText(el)}")
            UiElementType.ICON ->
                sb.appendLine("${indent}// أيقونة: ${el.icon ?: "غير مصنفة"} — ${boundsText(el)}")
            UiElementType.DIVIDER ->
                sb.appendLine("${indent}HorizontalDivider()")
            UiElementType.SWITCH ->
                sb.appendLine("${indent}Switch(checked = ${el.state == ElementState.CHECKED}, onCheckedChange = {})")
            UiElementType.CHECKBOX ->
                sb.appendLine("${indent}Checkbox(checked = ${el.state == ElementState.CHECKED}, onCheckedChange = {})")
            UiElementType.CHIP ->
                sb.appendLine("${indent}AssistChip(onClick = {}, label = { Text(${quoted(text.ifBlank { "\"شريحة\"" })}) })")
            UiElementType.PROGRESS_BAR ->
                sb.appendLine("${indent}CircularProgressIndicator()")
            UiElementType.DIALOG ->
                sb.appendLine("${indent}// حوار (AlertDialog): ${quoted(text)}")
            UiElementType.BOTTOM_SHEET ->
                sb.appendLine("${indent}// لوح سفلي (ModalBottomSheet): ${quoted(text)}")
            else ->
                sb.appendLine("${indent}// ${el.type.technicalLabel} — ${boundsText(el)}${if (text.isNotBlank()) ": $text" else ""}")
        }
    }

    private fun boundsText(el: UiElement): String =
        "x=${el.bounds.x1}..${el.bounds.x2}, y=${el.bounds.y1}..${el.bounds.y2} (نسبي 0..1000)"

    private fun quoted(text: String): String =
        "\"" + text.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", " ") + "\""

    private fun colorLiteral(hex: String): String {
        val clean = hex.removePrefix("#")
        return if (clean.length == 6) "Color(0xFF$clean)" else "Color.Unspecified"
    }
}
