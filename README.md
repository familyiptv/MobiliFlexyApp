# MobiliFlexyApp — مشروع Android Studio جديد بالكامل (Kotlin + Jetpack Compose)

تطبيق أندرويد مبني من الصفر بلغة **Kotlin** و**Jetpack Compose (Material 3)** ينفّذ جميع الوظائف ومربوط مباشرة بلوحة التفعيلات والتحكم عن بُعد (`http://localhost:8002/mobili`).

## الوظائف المدمجة بالكامل
1. **فليكسي موبيليس السريع (`FlexyScreen` + `UssdExecutor`):** تنفيذ أكواد USSD عبر واجهة Android الرسمية `TelephonyManager.sendUssdRequest` (مع بديل الاتصال المباشر)، الاستعلام عن الرصيد (`*222#`)، وقالب USSD قابل للتعديل عن بُعد.
2. **مسح الأرقام بالكاميرا (`OcrScannerDialog`):** مبني بـ **CameraX + Google ML Kit Text Recognition** لالتقاط أرقام `06XXXXXXXX` تلقائياً.
3. **العروض والباقات (`OffersScreen`):** باقات PixX و Sama و Pass مع التفعيل السريع.
4. **سجل العمليات والأرباح (`HistoryScreen`):** تخزين محلي للعمليات مع حساب الأرباح والبحث الفوري.
5. **الحماية بالبصمة (`BiometricHelper`):** قفل التطبيق عبر `androidx.biometric.BiometricPrompt`.
6. **التفعيل والتحكم عن بُعد (`MobiliLicenseManager`):** مربوط مباشرة بـ `/mobili/api/activate` و`/mobili/api/check-license` و`/mobili/api/config` (إدارة الأكواد، ربط `Device ID`، الحظر، وضع الصيانة، وتفعيل/تعطيل الميزات).

## طريقة التجميع والتشغيل
1. افتح مجلد `MobiliFlexyApp` في **Android Studio** وانتظر اكتمال Gradle Sync.
2. شغّل خادم لوحة التحكم المحلية (`server.py` من حزمة `mobili_admin_local_8002.zip`) على المنفذ `8002`.
3. شغّل التطبيق على المحاكي (الرابط الافتراضي `http://10.0.2.2:8002/mobili/api` جاهز) أو على هاتفك الحقيقي (غيّر الرابط في شاشة التفعيل إلى `http://<IP_حاسوبك>:8002/mobili/api`).
4. أدخل أحد أكواد التفعيل المولّدة من اللوحة (مثل `MOBI-7Q2V-6H9K`) واستمتع بالتحكم الكامل.
5. لبناء ملف APK: من القائمة اختر `Build > Build Bundle(s) / APK(s) > Build APK(s)`.
