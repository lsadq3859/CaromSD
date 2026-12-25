# Ultimate Carrom & Billiards — Handoff Package

هذه حزمة المصدر الكاملة والجاهزة للتسليم إلى أي منصة بناء أو وكيل ذكاء اصطناعي أو مستودع GitHub.

## 1. بيانات المشروع
- **Application ID:** `com.aistudio.carrombilliards.kqvrmt`
- **Namespace:** `com.example`
- **Compile / Target SDK:** `37` (`minSdk = 24`)
- **Gradle / AGP / Kotlin:** Gradle `9.3.1` / AGP `9.1.1` / Kotlin `2.4.21`
- **Java:** JDK `21` (`sourceCompatibility` / `targetCompatibility = 11`)
- **الإصدار الحالي:** `versionCode = 1`, `versionName = "1.0"`

## 2. المحتويات المهمة
- `app/src/` — كود Kotlin وJetpack Compose والموارد والاختبارات (43 اختباراً ناجحاً تشمل `CeramicCarromEngineTest` و`CarromPoolEngineTest` و`DatabaseMigrationTest` و`AdGuardTest`).
- النمط الجديد المنفصل: `com.example.game.ceramic.*` و`com.example.ui.screens.ceramic.*` (**الكيرم السيراميك** بمضرب الحلقة الكبيرة المفرغة).
- `firestore.rules`, `firebase.json`, `firebase-blueprint.json`, `firestore.test.js` — قواعد ومخطط واختبارات Firestore.
- `.github/workflows/android-build.yml` — سير عمل جاهز لـ GitHub Actions لتشغيل الاختبارات وبناء `app-debug.apk` على الفروع `main`, `master`, `phase-1-foundation`, `ceramic-carrom`.
- `.env.example` — خانات معرّفات Google AdMob الحقيقية (معلّقة حالياً؛ التطبيق يعمل بمعرّفات الاختبار الرسمية فقط).
- `metadata.json` — بيانات التطبيق الخاصة بـ AI Studio.

> **ملاحظة أمنية:** لم يُضمَّن `app/google-services.json` أو `debug.keystore` أو `debug.keystore.base64` أو `.env` أو `local.properties` أو مجلدات البناء أو مرفقات `public/assets/aistudio/` داخل الحزمة. البناء على GitHub Actions يعمل بدون `google-services.json` لأن `app/build.gradle.kts` يفعّل `MissingGoogleServicesStrategy.WARN`.

## 3. متطلبات التشغيل والبناء على منصة أخرى / GitHub
1. **JDK 21** + **Android SDK 37** (مع متغير البيئة `ANDROID_SDK_ROOT`، دون الحاجة لملف `local.properties`).
2. **إنشاء مفتاح Debug مؤقت** (لأن `app/build.gradle.kts` يشير إلى `${rootDir}/debug.keystore` غير المتضمّن في Git):
   ```bash
   if [ ! -f debug.keystore ]; then
     keytool -genkeypair -v \
       -keystore debug.keystore \
       -storepass android \
       -alias androiddebugkey \
       -keypass android \
       -keyalg RSA -keysize 2048 -validity 10000 \
       -dname "CN=Android Debug,O=Android,C=US"
   fi
   ```
3. **تشغيل اختبارات الوحدة:**
   ```bash
   ./gradlew :app:testDebugUnitTest
   ```
4. **بناء Debug APK:**
   ```bash
   ./gradlew :app:assembleDebug
   # الناتج: app/build/outputs/apk/debug/app-debug.apk
   ```
5. **بناء Release AAB للنشر على Google Play:**
   يتطلب توفير متغيرات البيئة التالية لمفتاح التوقيع الخاص بك (أو وضع الملف في `my-upload-key.jks`):
   - `KEYSTORE_PATH`
   - `STORE_PASSWORD`
   - `KEY_PASSWORD`
   - اسم الـ alias في الإعدادات: `upload`
   ```bash
   ./gradlew :app:bundleRelease
   # الناتج: app/build/outputs/bundle/release/app-release.aab
   ```

## 4. حالة Google AdMob (مهم قبل الإطلاق)
- التطبيق يدمج **Google AdMob (`25.6.0`)** و **UMP Consent (`4.0.0`)**.
- جميع المعرّفات الحالية في `AdConfig.kt` و`AndroidManifest.xml` هي **معرّفات اختبار Google الرسمية فقط** (`ca-app-pub-3940256099942544...`).
- **الأرباح الحقيقية الحالية = $0.00** (وضع اختبار فقط).
- قبل النشر التجاري على Google Play:
  1. أنشئ وفعّل حساب Google AdMob واعتمد التطبيق.
  2. استبدل معرّفات الاختبار بمعرّفاتك الحقيقية في `AndroidManifest.xml` و`AdConfig.kt` (واجعل `IS_TEST_MODE = false` و`IS_LIVE_ACCOUNT_LINKED = true`).
  3. اربط `AdMob Reporting API` من جهة الخادم لعرض الأرباح الفعلية.
  4. اختبر عرض الإعلانات على هاتف Android حقيقي.

## 5. حالة قواعد البيانات والأمان
- تسجيل الدخول عبر **Google Sign-In (Credential Manager)** فقط.
- لا يوجد `signInAnonymously()` أو `signInWithEmailAndPassword()`.
- لا تُمنح عملات عند النقر على الإعلانات؛ المكافآت محمية بـ `AdGuard` (تذاكر أحادية الاستخدام وسقف يومي وفترة تهدئة).
- الإعلانات محظورة أثناء اللعب والتصويب واللعب الجماعي الأونلاين ووضع المشاهدة.
