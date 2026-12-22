# إشعارات مكوّنات الطرف الثالث — Third-Party Notices

Forgeprom Code Studio مبني على مكوّنات طرف ثالث تخضع لتراخيصها الخاصة،
ولا يغيّر ترخيص التطبيق (LICENSE) حقوقك فيها. القائمة أدناه من تبعيات
`app/build.gradle.kts` و`core/common` و`cloud` وبوابة `services/ai-gateway`
كما في v1.7؛ عند تحديث أي تبعية تُحدَّث هذه القائمة في التغيير نفسه،
ويتحقق المالك من نصوص التراخيص الرسمية قبل أي توزيع تجاري واسع.

## Apache License 2.0

- AndroidX (core-ktx، lifecycle، activity، navigation، datastore، room،
  work، profileinstaller، security-crypto، compose وmaterial3 وأيقونات
  Material) — Google / Android Open Source Project.
- Kotlin وkotlinx-coroutines — JetBrains.
- OkHttp — Square, Inc.
- Haze (dev.chrisbanes.haze) — Chris Banes.
- pdfbox-android (com.tom-roush) — Tom Roush؛ مبني على Apache PDFBox.
- MediaPipe Tasks GenAI (com.google.mediapipe) — Google.

نص Apache 2.0 الكامل: https://www.apache.org/licenses/LICENSE-2.0
تتطلب الرخصة حفظ إشعارات حقوق النشر والترخيص، وتقديم أي ملف NOTICE
مرفق بالمكوّن عند إعادة التوزيع.

## MIT License

- `pg` (node-postgres) — بوابة ai-gateway الاختيارية فقط.
- Robolectric — اختبارات فقط، لا يُشحن في التطبيق.

## Eclipse Public License 1.0

- JUnit 4 — اختبارات فقط، لا يُشحن في التطبيق.

## مكوّنات ليست مفتوحة المصدر

- Google ML Kit (image-labeling وtext-recognition): مكتبات Google
  تخضع لشروط Google ML Kit وGoogle APIs Terms of Service، وليست
  مرخّصة كمصدر مفتوح. استعمالها هنا للتحليل المحلي على الجهاز فقط.

## ملاحظة تحقق

جُمعت هذه القائمة من أسماء التبعيات المعلنة في ملفات البناء، لا من
فحص آلي لملفات ترخيص كل artifact. قبل بيع واسع: شغّل تقرير تبعيات
(مثلاً مهمة Gradle لتراخيص التبعيات) وطابِق القائمة ونصوص NOTICE
المرفقة فعلياً داخل APK.
