package com.forgeprom.studio.ui.screens

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.Tune
import com.forgeprom.studio.ui.components.QuickLink
import com.forgeprom.studio.ui.components.RelatedLinksSection
import com.forgeprom.studio.ui.components.ScreenHeading
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import com.forgeprom.studio.ui.i18n.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.forgeprom.studio.core.registry.FeatureRegistry
import com.forgeprom.studio.ui.components.StatusChip

/**
 * حول التطبيق — سجل الميزات الكامل بحالته الصادقة.
 */
@Composable
fun AboutScreen(
    onCreatePrompt: () -> Unit = {},
    onOpenSettings: () -> Unit = {},
    onOpenBackup: () -> Unit = {}
) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        ScreenHeading("Forgeprom Code Studio")
        Text(
            "الإصدار 2.2.0",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            "استوديو عربي لصياغة موجزات هندسية احترافية من أفكارك — محلي أولاً، سحابي بموافقتك.",
            style = MaterialTheme.typography.bodyMedium
        )
        RelatedLinksSection(
            links = listOf(
                QuickLink(Icons.Outlined.AutoAwesome, "إنشاء موجه جديد", onCreatePrompt),
                QuickLink(Icons.Outlined.Tune, "الإعدادات", onOpenSettings),
                QuickLink(Icons.Outlined.Backup, "النسخ الاحتياطي", onOpenBackup)
            )
        )

        Text(
            "سجل الميزات (" + FeatureRegistry.readyCount() + "/" + FeatureRegistry.plannedCount() + " جاهزة)",
            style = MaterialTheme.typography.titleMedium
        )
        FeatureRegistry.features.forEach { f ->
            Card(Modifier.padding(0.dp)) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(f.name, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                        StatusChip(label = f.phase, ready = f.isReady)
                    }
                    Text(f.id, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(f.statusNote, style = MaterialTheme.typography.bodySmall)
                }
            }
        }

        Text(
            "© 2026 Forgeprom — يعمل دون إنترنت بالمحرك القاعدي المحلي.",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
