# سياسة الخصوصية — Forgeprom Code Studio

> آخر تحديث: v1.7 (2026-12-23). هذه السياسة تصف سلوك التطبيق كما هو
> مبني فعلاً، لا وعوداً تسويقية. إن اختلف سلوك إصدار ما عنها فالكود
> والاختبارات هما المرجع، وتُحدَّث السياسة مع الإصدار نفسه.

## المبدأ: محلي أولاً

- يعمل التطبيق دون إنترنت بالمحرك المحلي القاعدي: تحليل الفكرة، توليد
  الموجّه، فحص الجودة، المشاريع والمحادثات والكتب والقوالب وصانع
  البرومبتات السينمائي كلها على جهازك.
- **موافقة السحابة مرفوضة افتراضياً.** لا يغادر أي محتوى جهازك إلى أي
  خدمة سحابية إلا بعد تفعيلك الموافقة صراحة من الإعدادات، وسحبها
  يوقف الإرسال المستقبلي فوراً ويلغي مهام المشهد المعلّقة.
- لا حسابات سحابية، ولا مزامنة، ولا تتبع تحليلي، ولا إعلانات.
  «الحساب المحلي» ملف تعريف اختياري على الجهاز فقط: بريده وكلمة مروره
  (مجزّأة) لا يُرسلان إلى أي خادم، ولا يستعيد بياناتك إن فقدت الجهاز.
- الأذونات: الإنترنت وحالة الشبكة (للميزات السحابية الاختيارية فقط)
  والإشعارات (اختيارية لاكتمال مهام المشهد). لا إذن تخزين؛ الملفات عبر
  منتقي ملفات النظام.

## ما يغادر الجهاز، ومتى، وبموافقة من

كل ما يلي مشروط بموافقة سحابة مفعّلة وبمفتاح/عنوان مزود أدخلته أنت؛
التطبيق لا يحمل مفاتيح مدمجة ولا يرسل إلى خادم يملكه المطوّر.

| الإجراء | ما يُرسل | إلى من |
|---|---|---|
| توليد/محادثة سحابية | نص الطلب وسياق المشروع المحدود الذي يستعمله الرد | المزود الذي هيّأته (Gemini / متوافق OpenAI / Anthropic / بوابتك) |
| اختبار اتصال/توليد قصير | مفتاحك وطلب اختبار صغير قد يستهلك رصيداً | المزود المهيّأ |
| تحليل صورة سحابي | نسخة معاد ترميزها من الصورة بعد تنقيتها من EXIF (موقع/جهاز/وقت) وتصغيرها لسقف 2048px؛ الأصل لا يغادر الجهاز | مزود الرؤية المختار |
| مهمة مشهد بالطابور | نص المهمة ثم استعلامات حالة برقم المهمة ومفتاحك، للعنوان الأصلي نفسه فقط؛ سحب الموافقة أو تغيير العنوان يوقف المتابعة دون أي طلب | بوابتك المهيّأة |
| فهرسة كتاب/بحث ويب/استهلاك/فواتير | أجزاء الكتاب أو عبارة البحث أو طلب قراءة، عند ضغطك الإجراء صراحة | بوابتك المهيّأة |
| مشاركة/تصدير | ما تختاره أنت في ملف أو مشاركة نظام | وجهة تختارها أنت |

- التحليل المحلي للصور (ML Kit على الجهاز) لا يرسل الصورة إطلاقاً.
- مفاتيح API تُحفظ مشفّرة على الجهاز (EncryptedSharedPreferences) ولا
  تدخل النسخ الاحتياطية ولا تُعرض مجدداً في الواجهة. إن تعذّر التشفير
  على جهازك يسقط الحفظ إلى ذاكرة مؤقتة ويُعلن التطبيق ذلك.
- قاعدة البيانات والمفاتيح والمسودات وذاكرة المحادثة ونتائج المهام
  والإعدادات (بما فيها موافقة السحابة) مستثناة من نسخ Android
  الاحتياطي للنظام والانتقال بين الأجهزة، فلا تُورث الموافقة لجهاز جديد.
- HTTPS إلزامي للمزودين (عدا تطوير محلي على localhost)، ولا تُتبع
  إعادة التوجيه في طلبات المزودين.

## النسخ الاحتياطية والتصدير

- ملف النسخة الاحتياطية (JSON) **غير مشفر**: من يصل إلى الملف يستطيع
  قراءة نصوص مشاريعك ومحادثاتك وكتبك المحلية. لا يحتوي مفاتيح API ولا
  إعدادات الجهاز ولا المسودات غير المحفوظة. احفظه في مكان تثق به.
- الاستعادة دمجية: لا تحذف بياناتك الحالية ولا تستبدلها.

## بوابة ai-gateway الاختيارية

البوابة خدمة Node اختيارية تستضيفها أنت على خادمك إن شئت؛ ليست خدمة
يستضيفها المطوّر ولا شرطاً لعمل التطبيق المحلي. بياناتها وسياستها
مسؤولية مشغّلها.

## حدود صادقة

- لم يُختبر بث المزودين السحابيين بمفاتيح حقيقية في إنتاج فعلي حتى
  v1.7؛ سلوك المزود نفسه (حفظه لبياناتك واستعماله لها) تحكمه سياسته هو.
- حذف التطبيق يحذف بياناته المحلية؛ لا نسخة عند المطوّر لاسترجاعها.

---

# Privacy Policy — Forgeprom Code Studio (English)

> Last updated: v1.7 (2026-12-23). This policy describes the app as
> actually built, not marketing promises.

## Local first

- The app works offline with its local rules engine: idea analysis,
  prompt generation, quality checks, projects, chats, books, templates,
  and the cinematic prompt maker all run on your device.
- **Cloud consent is off by default.** Nothing leaves your device to any
  cloud service until you explicitly enable consent in Settings.
  Revoking it stops future sending immediately and cancels pending
  scene jobs.
- No cloud accounts, no sync, no analytics tracking, no ads. The
  "local account" is an optional on-device profile only: its email and
  hashed password are never sent to any server, and it cannot recover
  your data if you lose the device.
- Permissions: Internet and network state (only for optional cloud
  features) and notifications (optional, for scene-job completion).
  No storage permission; files go through the system file picker.

## What leaves the device, when, and with whose consent

Everything below requires cloud consent enabled plus a provider key /
address you entered yourself. The app ships no embedded keys and sends
nothing to a developer-operated server.

| Action | What is sent | To whom |
|---|---|---|
| Cloud generation / chat | Your request text and the bounded project context used for the reply | The provider you configured (Gemini / OpenAI-compatible / Anthropic / your gateway) |
| Connection test / short test generation | Your key and a small test request that may consume credit | The configured provider |
| Cloud image analysis | A re-encoded copy of the image, stripped of EXIF (location/device/time) and capped at 2048px; the original never leaves the device | The selected vision provider |
| Queued scene job | The job text, then status polls with the job id and your key, only to the original gateway address; revoking consent or changing the address stops polling with zero further requests | Your configured gateway |
| Book indexing / web search / usage / invoices | Book chunks, the search phrase, or a read request, only when you explicitly tap the action | Your configured gateway |
| Share / export | What you choose, in a file or system share | A destination you choose |

- Local image analysis (on-device ML Kit) never sends the image.
- API keys are stored encrypted on device (EncryptedSharedPreferences),
  are excluded from backups, and are never shown again in the UI. If
  encryption is unavailable on your device, storage falls back to
  temporary memory and the app says so.
- The database, keys, drafts, chat memory, job results, and settings
  (including cloud consent) are excluded from Android system backup and
  device transfer, so consent is not inherited by a new device.
- HTTPS is required for providers (except local development on
  localhost), and provider redirects are not followed.

## Backups and exports

- The backup file (JSON) is **not encrypted**: anyone who gets the file
  can read your project, chat, and local-book text. It contains no API
  keys, device settings, or unsaved drafts. Keep it somewhere you trust.
- Restore is merge-only: it never deletes or replaces current data.

## Optional ai-gateway

The gateway is an optional Node service you host on your own server if
you choose; it is not operated by the developer and is not required for
local use. Its data and policy are its operator's responsibility.

## Honest limits

- Cloud provider streaming has not been tested with real keys in
  production as of v1.7; each provider's own handling of your data is
  governed by that provider's policy.
- Deleting the app deletes its local data; the developer holds no copy
  to recover.
