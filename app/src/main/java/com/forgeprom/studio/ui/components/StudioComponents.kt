package com.forgeprom.studio.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.forgeprom.studio.ui.i18n.Text
import com.forgeprom.studio.ui.i18n.translate

/**
 * نظام تصميم موحّد (v2.1): رموز مسافة/لمس واحدة ومكوّنات روابط مشتركة
 * حتى لا تعيد كل شاشة اختراع أزرارها. الألوان من MaterialTheme القائم
 * (تباين النص الأساسي/الثانوي على الأسطح ≥ 4.5:1 في الوضعين)،
 * وكل عنصر قابل للمس بارتفاع لا يقل عن 48dp وتسمية نصية دائمًا
 * بجانب الأيقونة — لا أيقونة وحدها بلا معنى.
 */
object StudioSpacing {
    val screenPadding: Dp = 16.dp
    val sectionSpacing: Dp = 16.dp
    val cardPadding: Dp = 16.dp
    val itemSpacing: Dp = 10.dp
    val touchTarget: Dp = 48.dp
}

/** رابط تنقل مرئي: أيقونة دلالية + تسمية عربية واضحة دائمًا. */
data class QuickLink(
    val icon: ImageVector,
    val labelAr: String,
    val onClick: () -> Unit
)

/** عنوان قسم مع أيقونة وإجراء اختياري في الطرف المقابل. */
@Composable
fun SectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(StudioSpacing.itemSpacing)
    ) {
        if (icon != null) IconBadge(icon, size = 32.dp)
        Text(
            title,
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier
                .weight(1f)
                .semantics { heading() }
        )
        if (actionLabel != null && onAction != null) {
            TextButton(
                onClick = onAction,
                modifier = Modifier.heightIn(min = StudioSpacing.touchTarget)
            ) { Text(actionLabel) }
        }
    }
}

/** زر فعل سريع/رابط: لمس 48dp على الأقل ووصف عربي لقارئ الشاشة. */
@Composable
fun QuickLinkButton(link: QuickLink, modifier: Modifier = Modifier) {
    val description = translate(link.labelAr)
    OutlinedButton(
        onClick = link.onClick,
        modifier = modifier
            .heightIn(min = StudioSpacing.touchTarget)
            .semantics { contentDescription = description }
    ) {
        Icon(link.icon, contentDescription = null, modifier = Modifier.size(19.dp))
        Spacer(Modifier.size(8.dp))
        Text(link.labelAr, style = MaterialTheme.typography.labelLarge)
    }
}

/**
 * قسم «روابط ذات صلة» الموحّد أسفل/أعلى الشاشات التفصيلية: يمنع
 * الشاشات اليتيمة ويجعل العودة والانتقال الجانبي واضحين بتسميات.
 * لا يُرسم شيء عند غياب الروابط.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RelatedLinksSection(
    links: List<QuickLink>,
    modifier: Modifier = Modifier,
    title: String = "روابط ذات صلة"
) {
    if (links.isEmpty()) return
    SectionCard(title = title, modifier = modifier, icon = Icons.Outlined.Link) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            links.forEach { link -> QuickLinkButton(link) }
        }
    }
}

/** حالة تحميل عربية موحّدة مع إعلان لقارئ الشاشة. */
@Composable
fun LoadingState(
    message: String = "جارٍ التحميل…",
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(StudioSpacing.itemSpacing),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        CircularProgressIndicator(modifier = Modifier.size(28.dp))
        Text(
            message,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
        )
    }
}
