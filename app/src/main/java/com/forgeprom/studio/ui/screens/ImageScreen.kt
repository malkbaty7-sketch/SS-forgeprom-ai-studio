package com.forgeprom.studio.ui.screens

import com.forgeprom.studio.ui.components.ActionGroup
import com.forgeprom.studio.ui.components.PrimaryActionButton
import com.forgeprom.studio.ui.components.ScreenHeading
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import com.forgeprom.studio.ui.i18n.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.forgeprom.studio.core.AppContainer
import com.forgeprom.studio.core.ai.ImageAnalysisResult
import com.forgeprom.studio.core.ai.LocalImageAnalyzer
import com.forgeprom.studio.core.ai.generationContext
import com.forgeprom.studio.core.registry.FeatureRegistry
import com.forgeprom.studio.core.settings.AppSettings
import com.forgeprom.studio.core.util.Connectivity
import com.forgeprom.studio.ui.components.PhaseNote
import com.forgeprom.studio.ui.state.GenerationViewModel
import com.forgeprom.studio.ui.components.SectionCard
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import java.io.ByteArrayOutputStream
import java.io.InputStream
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
// R26 — واجهة نتائج غنية: معاينة وصناديق عناصر وهيكل كود
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material3.OutlinedTextField
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import com.forgeprom.studio.core.ai.AnalysisSource
import com.forgeprom.studio.core.ai.ImagePalette
import com.forgeprom.studio.core.ai.UiAnalysisMerger
import com.forgeprom.studio.core.ai.UiAnalysisResult
import com.forgeprom.studio.core.ai.UiAnalysisSerializer
import com.forgeprom.studio.core.ai.UiCodeSkeleton
import com.forgeprom.studio.core.ai.UiElementType
import com.forgeprom.studio.core.ai.toImageAnalysisResult
import com.forgeprom.studio.core.ai.toUiAnalysis
import com.forgeprom.studio.core.backup.SimpleJson
import com.forgeprom.studio.core.data.ImageAnalysisEntity
import androidx.compose.material3.IconButton
import androidx.compose.material3.TextButton

/**
 * R8 — تحليل بصري محلي أو تحليل Gemini اختياري بموافقة صريحة.
 */
@Composable
fun ImageScreen(container: AppContainer, generationViewModel: GenerationViewModel, onUseAnalysis: () -> Unit) {
    val settings by container.settings.settings.collectAsState(initial = AppSettings())
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()

    var cloudMode by remember { mutableStateOf(false) }
    var imageUri by remember { mutableStateOf<Uri?>(null) }
    var legalOnly by remember { mutableStateOf(false) }
    var note by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var result by remember { mutableStateOf<ImageAnalysisResult?>(null) }
    // R26 — حالة التحليل المنظم والواجهة الغنية
    var uiState by remember { mutableStateOf<UiAnalysisResult?>(null) }
    var selectedElementId by remember { mutableStateOf<String?>(null) }
    var showCode by remember { mutableStateOf(false) }
    var previewBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var selectedConnectionId by remember { mutableStateOf<String?>(null) }
    val hubState by container.providerConnections.state.collectAsState()
    val cloudConnections = hubState.connections.filter { it.enabled }

    LaunchedEffect(imageUri) {
        val uri = imageUri
        previewBitmap = if (uri == null) null else withContext(Dispatchers.IO) {
            runCatching {
                val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) }
                var s = 1
                while (maxOf(opts.outWidth, opts.outHeight) / s > 1024) s *= 2
                context.contentResolver.openInputStream(uri)?.use {
                    BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = s })
                }
            }.getOrNull()
        }
    }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        imageUri = uri
        result = null
        uiState = null
        selectedElementId = null
        showCode = false
        error = null
    }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        ScreenHeading("تحليل صورة واجهة", icon = Icons.Outlined.Image)
        Text(
            "استخرج وصفًا بصريًا أوليًا للاستلهام من صورة التصميم.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        ActionGroup {
            FilterChip(selected = !cloudMode, enabled = !busy, onClick = {
                cloudMode = false; result = null; uiState = null; error = null
            }, label = { Text("محلي دون اتصال") })
            FilterChip(selected = cloudMode, enabled = !busy, onClick = {
                cloudMode = true; result = null; uiState = null; error = null
            }, label = { Text("سحابي + محلي (مدمج)") })
        }
        if (cloudMode) {
            // R24/R26 — اختيار مزود سحابي: Gemini المدمج افتراضياً أو اتصال مضبوط في مركز المزودين
            Row(
                Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = selectedConnectionId == null, enabled = !busy,
                    onClick = { selectedConnectionId = null },
                    label = { Text("Gemini (مدمج)") }
                )
                cloudConnections.forEach { conn ->
                    FilterChip(
                        selected = selectedConnectionId == conn.id, enabled = !busy,
                        onClick = { selectedConnectionId = conn.id },
                        label = { Text(conn.name) }
                    )
                }
            }
            if (cloudConnections.isEmpty()) {
                Text(
                    "لا اتصالات مهيأة في مركز المزودين — يمكنك استخدام Gemini المدمج، أو إضافتها من شاشة المزودين.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        OutlinedButton(enabled = !busy, onClick = { picker.launch("image/*") }) {
            Text(if (imageUri == null) "اختيار صورة" else "تغيير الصورة")
        }
        if (imageUri != null) Text("تم اختيار صورة ✓", style = MaterialTheme.typography.bodySmall)

        // R26 — معاينة الصورة مع صناديق العناصر المكتشفة فوقها
        previewBitmap?.let { bmp ->
            val aspect = bmp.width.toFloat() / bmp.height.toFloat().coerceAtLeast(1f)
            BoxWithConstraints(
                Modifier.fillMaxWidth().aspectRatio(aspect.coerceIn(0.3f, 3f))
            ) {
                Image(
                    bitmap = bmp.asImageBitmap(),
                    contentDescription = "الصورة المرفوعة",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.FillBounds
                )
                uiState?.elements?.forEachIndexed { index, el ->
                    val isSelected = selectedElementId == el.id
                    Box(
                        Modifier
                            .offset(
                                x = (el.bounds.x1 / 1000f * maxWidth.value).dp,
                                y = (el.bounds.y1 / 1000f * maxHeight.value).dp
                            )
                            .size(
                                width = (el.bounds.width / 1000f * maxWidth.value).dp.coerceAtLeast(2.dp),
                                height = (el.bounds.height / 1000f * maxHeight.value).dp.coerceAtLeast(2.dp)
                            )
                            .background(
                                if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)
                                else Color.Transparent
                            )
                            .border(
                                if (isSelected) 2.dp else 1.dp,
                                if (isSelected) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.tertiary
                            )
                            .clickable { selectedElementId = el.id }
                    ) {
                        Text(
                            "${index + 1}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(2.dp)
                        )
                    }
                }
            }
        }

        Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
            Checkbox(checked = legalOnly, onCheckedChange = { legalOnly = it })
            Text("ألتزم أن الاستخدام استلهام فقط ولا أنسخ تصميباً محمياً", style = MaterialTheme.typography.bodySmall)
        }

        // R26 — حقل ملاحظة فعلي للمحلل (كان معرّفاً في الحالة دون واجهة)
        OutlinedTextField(
            value = note,
            onValueChange = { note = it },
            enabled = !busy,
            label = { Text("ملاحظة للمحلل (اختياري)") },
            placeholder = { Text("مثال: ركّز على شريط التنقل السفلي والأزرار") },
            modifier = Modifier.fillMaxWidth()
        )

        PrimaryActionButton(
            onClick = {
                error = null
                result = null
                uiState = null
                selectedElementId = null
                val uri = imageUri
                if (uri == null) { error = "اختر صورة أولاً"; return@PrimaryActionButton }
                if (!legalOnly) { error = "يجب الإقرار بأن الاستخدام استلهام فقط"; return@PrimaryActionButton }
                val activeConn = cloudConnections.firstOrNull { it.id == selectedConnectionId }
                if (cloudMode && !settings.cloudConsent) {
                    error = "موافقة السحابة غير ممنوحة — فعّلها من الإعدادات أولاً (لا يُرسل شيء دون موافقة)"
                    return@PrimaryActionButton
                }
                if (cloudMode && !Connectivity.isOnline(context)) { error = "لا اتصال بالإنترنت — التحليل سحابي"; return@PrimaryActionButton }
                if (cloudMode && activeConn == null && container.apiKeys.geminiKey().isBlank()) {
                    error = "أدخل مفتاح Gemini من الإعدادات أو اختر اتصال مزود مفعّل"
                    return@PrimaryActionButton
                }
                if (cloudMode && activeConn != null && activeConn.requiresKey &&
                    container.apiKeys.connectionKey(activeConn.id).isBlank()
                ) {
                    error = "مفتاح الاتصال (${activeConn.name}) غير مضبوط في مركز المزودين"
                    return@PrimaryActionButton
                }

                val useCloud = cloudMode
                busy = true
                scope.launch {
                    try {
                        val bytes = withContext(Dispatchers.IO) {
                            context.contentResolver.openInputStream(uri)?.use { readBoundedImage(it) }
                                ?: throw IllegalArgumentException("تعذّر قراءة الصورة")
                        }
                        val localRes = LocalImageAnalyzer.analyze(bytes)
                        val analysis = if (useCloud) {
                            container.engines.cloudGate().getOrThrow()
                            val mime = context.contentResolver.getType(uri) ?: "image/jpeg"
                            val cloudRes = if (activeConn != null) {
                                val key = container.apiKeys.connectionKey(activeConn.id)
                                container.providerConnector.analyzeImageWithConnection(
                                    activeConn, key, activeConn.defaultModel, bytes, mime, note
                                ).getOrThrow()
                            } else {
                                container.engines.engineById("cloud.gemini").analyzeImage(bytes, mime, note).getOrThrow()
                            }
                            val localUi = localRes.ui ?: localRes.toUiAnalysis(AnalysisSource.LOCAL, "محلي")
                            val cloudUi = cloudRes.ui ?: cloudRes.toUiAnalysis(
                                AnalysisSource.CLOUD, activeConn?.name ?: "Gemini"
                            )
                            UiAnalysisMerger.merge(localUi, cloudUi).toImageAnalysisResult()
                        } else localRes
                        result = analysis
                        uiState = analysis.ui ?: analysis.toUiAnalysis(
                            if (useCloud) AnalysisSource.CLOUD else AnalysisSource.LOCAL,
                            if (useCloud) (activeConn?.name ?: "Gemini") else "محلي"
                        )
                        val providerLabel = activeConn?.name ?: "Gemini"
                        container.logActivity("image", if (useCloud) "تحليل صورة عبر $providerLabel" else "تحليل صورة محلي")
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        error = if (e is IllegalArgumentException || e is SecurityException) e.message ?: "تعذّر تحليل الصورة."
                            else "تعذّر تحليل الصورة. تحقّق من الملف وإعدادات المحرك."
                    } finally {
                        busy = false
                    }
                }
            },
            enabled = !busy,
            modifier = Modifier.fillMaxWidth()
        ) {
            val activeConnName = cloudConnections.firstOrNull { it.id == selectedConnectionId }?.name ?: "Gemini"
            Icon(Icons.Outlined.Image, contentDescription = null)
            Text(
                if (busy) "جارٍ التحليل…"
                else if (cloudMode) "تحليل الصورة عبر $activeConnName + دمج محلي"
                else "تحليل الصورة محليًا",
                modifier = Modifier.padding(start = 8.dp)
            )
        }

        if (busy) CircularProgressIndicator()
        error?.let {
            Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
        }

        result?.let { r ->
            val currentUi = uiState ?: r.ui
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("نوع الشاشة: " + (currentUi?.screenType ?: r.screenType), style = MaterialTheme.typography.titleSmall)
                    currentUi?.let { u ->
                        Text(
                            "المصدر: ${u.sourceLabel} · الاتجاه: ${u.direction.name}" +
                                (u.isDark?.let { if (it) " · نمط داكن" else " · نمط فاتح" } ?: ""),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text((if (cloudMode) "المكونات: " else "التسميات البصرية: ") + r.components.joinToString("، "))
                    Text("التخطيط: " + r.layout)
                    if (r.states.isNotEmpty()) Text("الحالات: " + r.states.joinToString("، "))
                    if (r.assumptions.isNotEmpty())
                        Text("افتراضات: " + r.assumptions.joinToString("، "))
                    Text(
                        "الثقة التقديرية: " + ((currentUi?.confidence ?: r.confidence) * 100).toInt() + "%",
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            // R26 — لوحة الألوان بالأدوار والنسب وعائلات الألوان
            currentUi?.palette?.takeIf { it.isNotEmpty() }?.let { palette ->
                SectionCard("لوحة الألوان المكتشفة") {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        palette.forEach { swatch ->
                            val rgb = ImagePalette.hexToRgb(swatch.hex)
                            Row(
                                verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    Modifier
                                        .size(20.dp)
                                        .background(
                                            if (rgb != null) Color(rgb.first, rgb.second, rgb.third)
                                            else MaterialTheme.colorScheme.surfaceVariant
                                        )
                                        .border(1.dp, MaterialTheme.colorScheme.outline)
                                )
                                Text(
                                    "${swatch.role.labelAr}: ${swatch.hex} (${swatch.coveragePercent.toInt()}%" +
                                        (if (swatch.familyAr.isNotBlank()) " · ${swatch.familyAr}" else "") + ")",
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(onClick = { clipboard.setText(AnnotatedString(swatch.hex)) }) {
                                    Icon(Icons.Outlined.ContentCopy, contentDescription = "نسخ قيمة اللون")
                                }
                            }
                        }
                    }
                }
            }

            // R26 — شجرة/قائمة العناصر القابلة للمراجعة والحذف وتعديل النص
            currentUi?.elements?.takeIf { it.isNotEmpty() }?.let { elements ->
                SectionCard("العناصر المكتشفة (${elements.size}) — اضغط للتمييز أو احذف الخاطئ") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        elements.forEachIndexed { idx, el ->
                            val isSelected = selectedElementId == el.id
                            Card(
                                Modifier
                                    .fillMaxWidth()
                                    .border(
                                        if (isSelected) 2.dp else 0.dp,
                                        if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent
                                    )
                                    .clickable { selectedElementId = el.id }
                            ) {
                                Column(Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(
                                        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            "#${idx + 1} ${el.type.labelAr} (${el.type.technicalLabel})",
                                            style = MaterialTheme.typography.labelLarge,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Text(
                                            "${(el.confidence * 100).toInt()}%",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        IconButton(onClick = {
                                            val updated = currentUi.copy(
                                                elements = currentUi.elements.filterNot { it.id == el.id }
                                            )
                                            uiState = updated
                                            result = updated.toImageAnalysisResult()
                                            if (selectedElementId == el.id) selectedElementId = null
                                        }) {
                                            Icon(Icons.Outlined.Delete, contentDescription = "حذف العنصر")
                                        }
                                    }
                                    Text(
                                        "الموضع النسبي: [${el.bounds.x1},${el.bounds.y1}..${el.bounds.x2},${el.bounds.y2}]" +
                                            (el.icon?.let { " · أيقونة: $it" } ?: ""),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    if (isSelected) {
                                        OutlinedTextField(
                                            value = el.text.orEmpty(),
                                            onValueChange = { newText ->
                                                val updated = currentUi.copy(
                                                    elements = currentUi.elements.map { item ->
                                                        if (item.id == el.id) item.copy(text = newText) else item
                                                    }
                                                )
                                                uiState = updated
                                                result = updated.toImageAnalysisResult()
                                            },
                                            label = { Text("نص العنصر") },
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    } else if (!el.text.isNullOrBlank()) {
                                        Text("النص: ${el.text}", style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // R26 — النصوص المقروءة (OCR) قابلة للتحديد والنسخ
            currentUi?.ocrBlocks?.takeIf { it.isNotEmpty() }?.let { blocks ->
                SectionCard("النصوص المقروءة (${blocks.size})") {
                    SelectionContainer {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            blocks.take(30).forEach { b ->
                                Text(
                                    "• [${b.script.name}] ${b.text}",
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                    }
                }
            }

            // R27 — عرض ونسخ هيكل كود Compose الاختياري
            currentUi?.let { u ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { showCode = !showCode }) {
                        Text(if (showCode) "إخفاء هيكل Compose" else "معاينة هيكل Compose المقترح")
                    }
                    if (showCode) {
                        TextButton(onClick = {
                            clipboard.setText(AnnotatedString(UiCodeSkeleton.generate(u)))
                        }) {
                            Icon(Icons.Outlined.ContentCopy, contentDescription = null)
                            Text("نسخ الهيكل", modifier = Modifier.padding(start = 4.dp))
                        }
                    }
                }
                if (showCode) {
                    Card(Modifier.fillMaxWidth()) {
                        SelectionContainer {
                            Text(
                                UiCodeSkeleton.generate(u),
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }
                }
            }

            Text("عند اعتماد التحليل، قد يُرسل الوصف إلى محرك التوليد السحابي إذا اخترته وفعّلت الموافقة. لا تُرفق الصورة الأصلية بطلب التوليد.")
            PrimaryActionButton(
                onClick = {
                    val effective = (uiState?.toImageAnalysisResult()) ?: r
                    val s = container.session
                    s.clear()
                    s.isImageInspired = true
                    s.sourceInstruction = note.ifBlank { "واجهة مستوحاة من صورة: " + effective.screenType }
                    s.goal = "بناء واجهة مستوحاة من صورة (استلهام فقط)"
                    s.tech = ""
                    s.imageAnalysis = effective
                    s.draft = com.forgeprom.studio.domain.IdeaAnalyzer.analyze(
                        s.sourceInstruction + "\n" + effective.generationContext(), s.goal, s.tech
                    )
                    generationViewModel.loadFromSession()
                    onUseAnalysis()
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Outlined.CheckCircle, contentDescription = null)
                Text("اعتماد التحليل وفتح شاشة التحليل", modifier = Modifier.padding(start = 8.dp))
            }
        }

        val f = FeatureRegistry.byId("IMAGE.ANALYZE")
        SectionCard("حالة الميزة (مبدأ الصدق)") {
            Text(f?.name ?: "تحليل الصور")
            Text(
                f?.statusNote ?: "",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        PhaseNote("التحليل السحابي يرسل الصورة إلى Google Gemini فقط بعد موافقتك الصريحة. التحليل المحلي لا يرسل الصورة، ويقدّم ألوانًا وتسميات عامة وتوزيع النص اللاتيني، لا تفسيرًا كاملًا للواجهة.")
    }
}

private fun readBoundedImage(input: InputStream): ByteArray {
    val result = ByteArrayOutputStream()
    val buffer = ByteArray(8192)
    while (true) {
        val count = input.read(buffer)
        if (count < 0) break
        require(result.size() + count <= 5 * 1024 * 1024) { "حجم الصورة يتجاوز 5 ميبيبايت." }
        result.write(buffer, 0, count)
    }
    return result.toByteArray()
}
