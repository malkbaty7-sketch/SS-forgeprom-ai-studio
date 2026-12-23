# جولة التعميق الشاملة الثانية — v2.2.0

فرع `deepening-round2` من `ux-link-polish` (v2.1). تنفيذ محلي فقط،
بلا دفع GitHub في هذه الجولة. الشرط الحاكم كما هو: التطبيق يعمل
محليًا دون إنترنت ودون إنفاق، والسحابة للمهمات الكبيرة فقط
وبموافقة صريحة. لا تبعيات جديدة، لا نصوص واجهة جديدة، لا ترحيل
قاعدة بيانات، لا حسابات/إعلانات/أسرار.

## ما نُفّذ لكل خدمة

| الخدمة | التحسين | الاختبار |
|---|---|---|
| المحرك المحلي | كشف ميزات واعٍ بالنفي في `IdeaAnalyzer.hasPositive` | `DeepeningRound2Test.negatedFeatureIsNotDetected` + موجب لاحق |
| السحابي | `RetryAfter` (ثوانٍ/تاريخ HTTP، سقف ساعة) يُحمل في الاستثناء ويُعرض، بلا إعادة إرسال تلقائية | `DeepeningRound2AiTest.retryAfterSecondsAndHttpDate` |
| بوابة ai-gateway | تنقية روابط البحث (تتبع/fragment) وتجريد HTML وإزالة تكرار بعد التنقية | Node فعليًا: 43/43 |
| مشاريع/محادثات | بحث موحّد مرتّب بالصلة + مقتطف حول المطابقة + إزالة أقسام سياق مكررة | `unifiedSearchRanksTitleAboveContent` |
| محرر | `TextDiff.summarize` ملخص عددي معروض فوق فروقات الإصدار | `diffSummaryCountsAndSimilarity` |
| قوالب | `TemplatePackCodec` حزمة JSON بحدود/تكرار/متغيرات ناقصة + `exportPack/importPack` في المخزن | `templatePackRoundTripSkipsBadAndDuplicates` |
| كتب | اكتمال المصطلحات يتقدم على التكرار، والتكرار مسقوف في الدرجة | `bookSearchAllTermsBeatRepetition` |
| صور | إصلاح تصادم `manual-N` بعد حذف + رموز تصميم ترفض Hex فاسدًا/دورًا مكررًا | `manualElementIdsNeverCollideAfterDelete` + `designTokensSkipInvalidAndDuplicateColors` |
| عصبي | `NeuralPromptBudget` يقصّ السياق بعلامة صريحة بدل رفض الطلب | `neuralBudgetTrimsContextNotInstruction` |
| مشاهد/قصة | سياق قصة يزيل المقاطع شبه المكررة (نفس مجموعة الكلمات) | `storyContextDropsNearDuplicates` |
| سينمائي | `CinematicContinuity` تحذيرات زمن/تعليق/بطاقة/تكرار/انتقالات | `cinematicContinuityWarnsHonestly` |
| بحث عام | `ArabicSearch.score/snippetAround` + تنقية بحث البوابة | `searchScoreAndSnippetCenterOnMatch` + Node |
| نسخ احتياطي | إجماليات خطة الاستعادة وملخصها في معاينة الشاشة | `BackupImportPlanSummaryTest` |
| تصدير | `ExportSafety` أسماء/امتدادات منقّاة + هروب عناوين Markdown + إصدار JSON 2.2.0 | `exportSafetyNamesAndMarkdown` |
| ترجمة/وصولية | `Contrast` WCAG مختبر على أزواج الثيم؛ لا نصوص جديدة فالكتالوج ثابت | `contrastMeetsWcagMath` |
| أمان | حظر مضيفي بيانات وصفية (169.254.169.254 وmetadata.*) في سياسة العنوان | `endpointPolicyBlocksMetadataHosts` |
| أداء/حجم | سقوف حساب بحث/سياق وإزالة تكرار؛ صفر تبعيات جديدة | الاختبارات أعلاه |

## ما تعذّر أو لم يُبنَ بصدق

- **لا بناء Android محليًا**: لا JDK على جهاز التطوير؛ اختبارات
  JVM وبناء APK على CI بعد دفع يوافق عليه المالك. التحقق المحلي
  ثابت (استيرادات/أقواس/XML/كتالوج) + اختبارات Node مشغّلة فعلًا.
- **بلا زر واجهة بعد**: حزمة القوالب (منطق + مخزن)، فحص استمرارية
  اللوحة، وحاسبة التباين. لا تُدّعى ميزة واجهة لها.
- **لا تحقق بمفاتيح حقيقية** ولا اختبار هاتف ولا توقيع إصدار.
- كشف النفي قاعدي بنافذة قصيرة قبل الكلمة؛ صياغات نفي بعيدة أو
  ساخرة قد تفوته، والظهور الموجب الواحد يكفي لاعتبار الميزة.
- تقدير رموز الميزانية العصبية تقريبي محليًا؛ عدّاد النموذج
  الحقيقي في المحرك يبقى الحكم الأخير قبل الاستدلال.
