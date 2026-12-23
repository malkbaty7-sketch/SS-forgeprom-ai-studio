import com.android.build.api.variant.FilterConfiguration.FilterType.ABI
import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    id("com.google.devtools.ksp")
}

android {
    namespace = "com.forgeprom.studio"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.forgeprom.studio"
        minSdk = 26
        targetSdk = 35
        versionCode = 12
        versionName = "2.0.0"
        // واجهة التطبيق عربية/إنجليزية فقط؛ إسقاط ترجمات المكتبات لبقية اللغات
        // يقلّص الموارد دون حذف أي نص يراه المستخدم.
        resourceConfigurations += setOf("ar", "en")
        vectorDrawables {
            useSupportLibrary = true
        }
    }

    // توقيع الإصدار: keystore.properties محلي أو متغيرات بيئة في CI. غيابهما يعني APK غير موقّع.
    val keystoreFile = rootProject.file("keystore.properties")
    val keystore = Properties().apply {
        if (keystoreFile.exists()) keystoreFile.inputStream().use { load(it) }
    }
    fun secret(key: String, env: String): String? =
        keystore.getProperty(key) ?: System.getenv(env)

    signingConfigs {
        create("release") {
            val path = secret("storeFile", "FORGEPROM_KEYSTORE")
            if (path != null) {
                storeFile = rootProject.file(path)
                storePassword = secret("storePassword", "FORGEPROM_STORE_PASSWORD")
                keyAlias = secret("keyAlias", "FORGEPROM_KEY_ALIAS")
                keyPassword = secret("keyPassword", "FORGEPROM_KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            signingConfig = signingConfigs.getByName("release").takeIf {
                secret("storeFile", "FORGEPROM_KEYSTORE") != null
            }
        }
    }
    testOptions {
        unitTests.isIncludeAndroidResources = true
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }
    buildFeatures {
        compose = true
    }
    // R30 — تقليص حجم APK: المكتبات الأصلية (MediaPipe/ML Kit) لكل ABI هي
    // معظم الحجم، لذا APK منفصل لكل معمارية + نسخة universal احتياطية.
    // أسماء النواتج: app-arm64-v8a-release.apk إلخ، وCI يرفع *.apk كلها.
    splits {
        abi {
            isEnable = true
            reset()
            include("arm64-v8a", "armeabi-v7a", "x86_64")
            isUniversalApk = true
        }
    }
    packaging {
        jniLibs {
            // ضغط المكتبات الأصلية داخل APK (extractNativeLibs=true):
            // ملف تنزيل أصغر بكثير للمشاركة المباشرة، مقابل استخراج نسخة
            // عند التثبيت (مساحة تثبيت أكبر وتثبيت أبطأ قليلاً).
            // عند النشر عبر Google Play بـ AAB يُفضَّل إعادته false.
            useLegacyPackaging = true
        }
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

// R30 — versionCode مميز لكل ABI وفق ممارسة AGP الرسمية:
// abiCode * 1000 + versionCode الأساسي، وuniversal يبقى بالأدنى (الأساسي).
// arm64 أعلى من armeabi-v7a حتى تفضّله الأجهزة الداعمة للاثنين عند الترقية.
val abiCodes = mapOf("armeabi-v7a" to 1, "arm64-v8a" to 2, "x86_64" to 3)
androidComponents {
    onVariants { variant ->
        variant.outputs.forEach { output ->
            val abi = output.filters.find { it.filterType == ABI }?.identifier
            val abiCode = abiCodes[abi]
            if (abiCode != null) {
                output.versionCode.set(abiCode * 1000 + (output.versionCode.get() ?: 0))
            }
        }
    }
}

// Robolectric تنزّل جرّة android-all وقت تشغيل الاختبارات من Maven Central
// مباشرة (خارج كاش Gradle وآلية إعادة المحاولة فيه)، ما كان يجعل اختبارات
// الوحدة في CI تفشل أحياناً برسالة:
//   "Failed to fetch maven artifact org.robolectric:android-all-instrumented:..."
// الحل: حلّ نفس الـartifact عبر Gradle (فيُخزَّن في كاش setup-gradle بين
// التشغيلات) وتشغيل Robolectric بوضع offline من نسخة محلية.
// ملاحظة: رقم الإصدار أدناه يجب أن يطابق ما يتوقعه Robolectric 4.13 لاختبارات
// SDK 34 ‏(@Config(sdk = [34]))؛ عند ترقية Robolectric حدّثه معه.
val robolectricAndroidAll = configurations.detachedConfiguration(
    dependencies.create("org.robolectric:android-all-instrumented:14-robolectric-10818077-i6")
)
val copyRobolectricDeps = tasks.register<org.gradle.api.tasks.Copy>("copyRobolectricDeps") {
    from(robolectricAndroidAll)
    into(layout.buildDirectory.dir("robolectric-deps"))
}
tasks.withType<org.gradle.api.tasks.testing.Test> {
    dependsOn(copyRobolectricDeps)
    systemProperty("robolectric.offline", "true")
    systemProperty(
        "robolectric.dependency.dir",
        layout.buildDirectory.dir("robolectric-deps").get().asFile.absolutePath
    )
}

dependencies {
    implementation("androidx.core:core-ktx:1.13.1")
    implementation(project(":core:common"))
    implementation(project(":cloud"))
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.9.0")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.6")
    implementation("androidx.lifecycle:lifecycle-viewmodel-ktx:2.8.6")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.6")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.6")
    implementation("androidx.activity:activity-compose:1.9.2")
    implementation(platform("androidx.compose:compose-bom:2024.09.03"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    // تمويه خلفي حقيقي (GPU RenderEffect على Android 12+ وتراجع زجاجي آمن للأقدم) —
    // الإصدار 1.5.4 أحدث إصدار 1.5.x متوافق مع Compose 1.7 وKotlin 2.0.20 (مع إصلاحات R8 وNavigation فوق 1.5.1).
    implementation("dev.chrisbanes.haze:haze:1.5.4")
    implementation("androidx.navigation:navigation-compose:2.8.0")
    implementation("androidx.datastore:datastore-preferences:1.1.1")

    // R16 — متابعة مهام الطابور في الخلفية بعد إغلاق التطبيق
    implementation("androidx.work:work-runtime-ktx:2.9.1")

    // R17 — تحسين بدء التشغيل (install-time profiles) دون ملف baseline مولّد على جهاز
    implementation("androidx.profileinstaller:profileinstaller:1.4.0")

    // R2 — قاعدة البيانات المحلية
    implementation("androidx.room:room-runtime:2.6.1")
    implementation("androidx.room:room-ktx:2.6.1")
    ksp("androidx.room:room-compiler:2.6.1")

    // R11 — حماية مفاتيح API
    implementation("androidx.security:security-crypto:1.1.0-alpha06")

    // R4/R8 — عملاء الشبكة للمزودين السحابيين (اختياري، بموافقة)
    implementation("com.squareup.okhttp3:okhttp:4.12.0")
    implementation("com.tom-roush:pdfbox-android:2.0.27.0")
    implementation("com.google.mediapipe:tasks-genai:0.10.24")
    implementation("com.google.mlkit:image-labeling:17.0.9")
    implementation("com.google.mlkit:text-recognition:16.0.1")

    // R12 — اختبارات وحدة لطبقة المجال
    testImplementation("junit:junit:4.13.2")
    // v2.0 — محاكاة مزودين محلية في الاختبارات فقط، بنفس إصدار OkHttp.
    testImplementation("com.squareup.okhttp3:mockwebserver:4.12.0")
    testImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.9.0")
    debugImplementation("androidx.compose.ui:ui-tooling")

    // R17 — اختبارات Compose تعمل على JVM عبر Robolectric (CI بلا محاكي)
    testImplementation(platform("androidx.compose:compose-bom:2024.09.03"))
    testImplementation("org.robolectric:robolectric:4.13")
    testImplementation("androidx.test:core-ktx:1.6.1")
    testImplementation("androidx.test.ext:junit-ktx:1.2.1")
    testImplementation("androidx.compose.ui:ui-test-junit4")
    testImplementation("androidx.compose.ui:ui-test-manifest")
}
