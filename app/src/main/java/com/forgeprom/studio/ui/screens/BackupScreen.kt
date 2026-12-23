package com.forgeprom.studio.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.UploadFile
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.forgeprom.studio.core.AppContainer
import com.forgeprom.studio.core.backup.BackupDocument
import com.forgeprom.studio.core.backup.BackupPreview
import com.forgeprom.studio.core.backup.BackupRules
import com.forgeprom.studio.core.backup.EncryptedBackupCodec
import com.forgeprom.studio.core.backup.JsonSizeLimitException
import com.forgeprom.studio.core.backup.WrongBackupPasswordException
import com.forgeprom.studio.core.util.UriText
import com.forgeprom.studio.ui.components.LiquidDialog
import com.forgeprom.studio.ui.components.PhaseNote
import com.forgeprom.studio.ui.components.PrimaryActionButton
import com.forgeprom.studio.ui.components.QuickLink
import com.forgeprom.studio.ui.components.RelatedLinksSection
import com.forgeprom.studio.ui.components.ScreenHeading
import com.forgeprom.studio.ui.components.ScreenNotice
import com.forgeprom.studio.ui.components.SectionCard
import com.forgeprom.studio.ui.i18n.Text
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate

/**
 * نسخ احتياطي محلي: تصدير JSON غير مشفر مسمّى بصدق، أو مشفر اختياريًا
 * بكلمة سر المستخدم (AES-GCM، لا تُخزَّن كلمة السر)، واستعادة دمجية
 * بعد معاينة محتوى الملف وخطة الدمج. التصدير والاستيراد عبر SAF.
 */
@Composable
fun BackupScreen(
    container: AppContainer,
    onOpenProjects: () -> Unit = {},
    onOpenSettings: () -> Unit = {},
    onOpenAbout: () -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val repository = container.backups

    var busy by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var exportPassword by remember { mutableStateOf("") }
    var exportPasswordConfirm by remember { mutableStateOf("") }
    var pendingDocument by remember { mutableStateOf<BackupDocument?>(null) }
    var pendingPreview by remember { mutableStateOf<BackupPreview?>(null) }
    var encryptedEnvelope by remember { mutableStateOf<String?>(null) }
    var importPassword by remember { mutableStateOf("") }

    fun fail(text: String) {
        error = text
        message = null
    }

    fun exportTo(uri: Uri, encrypted: Boolean) {
        busy = true
        error = null
        message = null
        scope.launch {
            try {
                val content = if (encrypted) {
                    repository.exportEncrypted(exportPassword.toCharArray())
                } else {
                    repository.exportJson()
                }
                val written = withContext(Dispatchers.IO) { UriText.write(context, uri, content) }
                if (written) {
                    message = if (encrypted) {
                        "تم إنشاء النسخة الاحتياطية المشفرة. احفظ كلمة السر؛ فقدانها يعني فقدان النسخة."
                    } else {
                        "تم إنشاء النسخة الاحتياطية غير المشفرة. احفظ الملف في مكان آمن."
                    }
                    exportPassword = ""
                    exportPasswordConfirm = ""
                } else {
                    fail("تعذّر الكتابة إلى الملف المختار. جرّب موقعاً آخر.")
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: JsonSizeLimitException) {
                fail(
                    "حجم بياناتك يتجاوز حد ملف النسخة الاحتياطية (٨ ميغابايت). " +
                        "احذف بعض الكتب أو المشاريع ثم أعد المحاولة؛ لم يُكتب أي ملف."
                )
            } catch (_: Exception) {
                fail("تعذّر إنشاء النسخة الاحتياطية. أعد المحاولة.")
            } finally {
                busy = false
            }
        }
    }

    val exportPlainLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri: Uri? -> if (uri != null) exportTo(uri, encrypted = false) }

    val exportEncryptedLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri: Uri? -> if (uri != null) exportTo(uri, encrypted = true) }

    fun showPreview(document: BackupDocument, encrypted: Boolean) {
        scope.launch {
            try {
                pendingPreview = repository.previewRestore(document, encrypted)
                pendingDocument = document
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                fail("تعذّرت معاينة الملف. تحقّق من صلاحيته ثم أعد المحاولة.")
            } finally {
                busy = false
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        busy = true
        error = null
        message = null
        scope.launch {
            try {
                val text = withContext(Dispatchers.IO) {
                    UriText.readLimitedBytes(context, uri, EncryptedBackupCodec.MAX_ENCRYPTED_BYTES)
                }
                when {
                    text == null ->
                        fail("تعذّر قراءة الملف، أو أنه يتجاوز الحد الأقصى (٨ ميغابايت).")
                    EncryptedBackupCodec.isEncrypted(text) -> {
                        encryptedEnvelope = text
                        busy = false
                    }
                    else -> showPreview(BackupDocument.fromJson(text), encrypted = false)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: IllegalArgumentException) {
                fail("الملف ليس نسخة احتياطية صالحة من Forgeprom، أو أن إصداره غير مدعوم.")
                busy = false
            } catch (_: Exception) {
                fail("تعذّر قراءة الملف. تحقّق من صلاحيته ثم أعد المحاولة.")
                busy = false
            }
        }
    }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        ScreenHeading("النسخ الاحتياطي والاستعادة", icon = Icons.Outlined.Backup)
        RelatedLinksSection(
            links = listOf(
                QuickLink(Icons.Outlined.Folder, "المشاريع", onOpenProjects),
                QuickLink(Icons.Outlined.Tune, "الإعدادات", onOpenSettings),
                QuickLink(Icons.Outlined.Info, "حول التطبيق", onOpenAbout)
            )
        )

        if (busy) ScreenNotice("جارٍ تنفيذ العملية…", loading = true)
        message?.let { ScreenNotice(it) }
        error?.let { ScreenNotice(it) }

        SectionCard("تصدير نسخة احتياطية", icon = Icons.Outlined.UploadFile) {
            Text(
                "ملف واحد يحتوي المشاريع وموجّهاتها ومحادثاتها ورسائلها وتحليلاتها " +
                    "وملفات المحرر والكتب المحلية وبطاقات الشخصيات وحلقات السينمائي. " +
                    "لا يحتوي مفاتيح API ولا إعدادات الجهاز ولا المسودات غير المحفوظة.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                "تنبيه: ملف النسخة الاحتياطية غير مشفر — أي شخص يصل إلى الملف يستطيع قراءة نصوص مشاريعك. احفظه في مكان آمن تثق به.",
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.error
            )
            PrimaryActionButton(
                enabled = !busy,
                onClick = {
                    exportPlainLauncher.launch("forgeprom-backup-" + LocalDate.now() + ".json")
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Outlined.UploadFile, contentDescription = null)
                Text("تصدير نسخة غير مشفرة", modifier = Modifier.padding(start = 8.dp))
            }
        }

        SectionCard("تصدير مشفر بكلمة سر", icon = Icons.Outlined.Lock) {
            Text(
                "تشفير AES-GCM بمفتاح مشتق من كلمة سرك؛ لا تُخزَّن كلمة السر في التطبيق " +
                    "ولا تُرسل لأي مكان، ولا توجد طريقة لاستعادتها إن نسيتها.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            OutlinedTextField(
                value = exportPassword,
                onValueChange = { exportPassword = it },
                label = { Text("كلمة سر النسخة المشفرة (٨ أحرف على الأقل)") },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = exportPasswordConfirm,
                onValueChange = { exportPasswordConfirm = it },
                label = { Text("تأكيد كلمة السر") },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                modifier = Modifier.fillMaxWidth()
            )
            PrimaryActionButton(
                enabled = !busy &&
                    exportPassword.length >= EncryptedBackupCodec.MIN_PASSWORD_CHARS &&
                    exportPassword == exportPasswordConfirm,
                onClick = {
                    exportEncryptedLauncher.launch(
                        "forgeprom-backup-encrypted-" + LocalDate.now() + ".json"
                    )
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Outlined.Lock, contentDescription = null)
                Text("تصدير نسخة مشفرة", modifier = Modifier.padding(start = 8.dp))
            }
            if (exportPassword.isNotEmpty() && exportPassword != exportPasswordConfirm) {
                Text(
                    "كلمتا السر غير متطابقتين",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }
        }

        SectionCard("استعادة من ملف", icon = Icons.Outlined.Download) {
            Text(
                "الاستعادة دمج فقط بعد معاينة: تُضاف المشاريع غير الموجودة، ولا يُحذف أو يُستبدل أي شيء. " +
                    "المشروع الموجود مسبقاً (بالاسم وتاريخ الإنشاء نفسيهما) يُتجاهل مع ملحقاته وكتبه المرتبطة. " +
                    "الكتب المستقلة الموجودة تُتجاهل مع أجزائها، وتُضاف الكتب المستقلة الجديدة. " +
                    "النسخ القديمة غير المشفرة والجديدة المشفرة مقروءة كلها.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            OutlinedButton(
                enabled = !busy,
                onClick = {
                    importLauncher.launch(
                        arrayOf("application/json", "text/plain", "application/octet-stream")
                    )
                },
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
            ) { Text("اختيار ملف استعادة") }
        }

        PhaseNote(
            "الملف يُقرأ ويُكتب عبر منتقي ملفات النظام، فلا يحتاج التطبيق إذن تخزين. " +
                "احتفظ بالنسخة في مكان تثق به؛ فهي تحتوي نصوص مشاريعك."
        )
    }

    if (encryptedEnvelope != null) {
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(
            Modifier.fillMaxSize().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SectionCard("نسخة مشفرة — أدخل كلمة السر", icon = Icons.Outlined.Lock) {
                OutlinedTextField(
                    value = importPassword,
                    onValueChange = { importPassword = it },
                    label = { Text("كلمة سر النسخة المشفرة") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    modifier = Modifier.fillMaxWidth()
                )
                PrimaryActionButton(
                    enabled = !busy && importPassword.isNotEmpty(),
                    onClick = {
                        val envelope = encryptedEnvelope ?: return@PrimaryActionButton
                        busy = true
                        error = null
                        scope.launch {
                            try {
                                val plain = withContext(Dispatchers.IO) {
                                    EncryptedBackupCodec.decrypt(
                                        envelope, importPassword.toCharArray()
                                    )
                                }
                                importPassword = ""
                                encryptedEnvelope = null
                                showPreview(BackupDocument.fromJson(plain), encrypted = true)
                            } catch (e: CancellationException) {
                                throw e
                            } catch (_: WrongBackupPasswordException) {
                                fail("كلمة السر خاطئة أو الملف معدّل؛ لم يُكشف أي محتوى.")
                                busy = false
                            } catch (_: Exception) {
                                fail("تعذّر فك تشفير الملف. تحقّق من صلاحيته ثم أعد المحاولة.")
                                busy = false
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("فك التشفير ومعاينة المحتوى") }
                OutlinedButton(
                    enabled = !busy,
                    onClick = { encryptedEnvelope = null; importPassword = "" },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                ) { Text("إلغاء") }
            }
        }
        }
    }

    val preview = pendingPreview
    val document = pendingDocument
    if (preview != null && document != null) {
        LiquidDialog(
            title = "معاينة الاستعادة قبل التطبيق",
            text = previewText(preview),
            confirmLabel = "استعادة",
            confirmEnabled = !busy,
            onDismiss = {
                if (!busy) {
                    pendingPreview = null
                    pendingDocument = null
                }
            },
            onConfirm = {
                busy = true
                error = null
                message = null
                scope.launch {
                    try {
                        val report = repository.restoreDocument(document)
                        message = "اكتملت الاستعادة: " + report.projectsRestored + " مشروعاً، " +
                            report.promptsRestored + " موجّهاً، " +
                            report.attachmentsRestored + " عنصراً ملحقاً، " +
                            report.booksRestored + " كتاباً، " +
                            report.cinematicRestored + " عنصرًا سينمائيًا." +
                            if (report.projectsSkipped > 0) {
                                " تُجوهل " + report.projectsSkipped + " مشروعاً موجوداً مسبقاً."
                            } else {
                                ""
                            }
                        pendingPreview = null
                        pendingDocument = null
                    } catch (e: CancellationException) {
                        throw e
                    } catch (_: Exception) {
                        fail("تعذّرت الاستعادة. لم تُحفظ أي تغييرات؛ أعد المحاولة أو جرّب ملفاً آخر.")
                    } finally {
                        busy = false
                    }
                }
            }
        )
    }
}

private fun previewText(preview: BackupPreview): String {
    val kind = if (preview.encrypted) "نسخة مشفرة فُكّت بكلمة سرك" else "نسخة غير مشفرة"
    return kind + " · تاريخ التصدير: " + preview.exportedAt.ifBlank { "غير مذكور" } + "\n" +
        "المحتوى: " + preview.projects + " مشروعاً، " + preview.prompts + " موجّهاً، " +
        preview.conversations + " محادثة، " + preview.books + " كتاباً، " +
        preview.cinematicCharacters + " بطاقة شخصية، " + preview.cinematicEpisodes +
        " حلقة سينمائية (" + preview.cinematicShots + " لقطة).\n" +
        "سيُضاف " + preview.projectsToInsert + " مشروعاً جديدًا، ويُتخطى " +
        preview.projectsSkipped + " مشروعاً موجوداً و" + preview.booksSkipped +
        " كتاباً موجوداً و" + preview.cinematicSkipped + " عنصرًا سينمائيًا موجوداً.\n" +
        preview.planSummaryAr + "\n" +
        "الاستعادة دمج فقط ولن تُحذف بياناتك الحالية. هل تريد المتابعة؟"
}
