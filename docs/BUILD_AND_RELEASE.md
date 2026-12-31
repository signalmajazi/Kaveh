# ساخت و انتشار

## پیش‌نیازها

- JDK 17
- Android SDK با `compileSdk = 35` و Build-Tools سازگار (AGP 8.7.3)
- Gradle 8.9 (توسط GitHub Actions نصب می‌شود؛ برای ساخت محلی می‌توانید از Android Studio یا wrapper استفاده کنید)

## ساخت خودکار (GitHub Actions)

ورک‌فلو: `.github/workflows/android.yml`

رویدادها: `push` به `main`، `pull_request` به `main`، `workflow_dispatch`.

مرحله‌ها:

1. `testDebugUnitTest`
2. `assembleDebug assembleRelease`
3. کپی خروجی‌ها به `dist/kaveh-debug.apk` و `dist/kaveh-release.apk` و آپلود به‌عنوان artifact با نام `kaveh-apks`
4. در push به `main`، انتشار `ci-latest` به‌روز می‌شود و دو فایل بالا با همان نام‌ها جایگزین می‌شوند.

لینک‌های ثابت:

- `https://github.com/signalmajazi/Kaveh/releases/download/ci-latest/kaveh-debug.apk`
- `https://github.com/signalmajazi/Kaveh/releases/download/ci-latest/kaveh-release.apk`

### APK امضاشدهٔ منتشرشده

یک فایل واحد برای همهٔ معماری‌ها (arm64-v8a، armeabi-v7a، x86، x86_64) و اندروید ۸ (API 26) به بالا:

- لینک ثابت بروزرسانی (همیشه آخرین نسخه): `https://raw.githubusercontent.com/signalmajazi/Kaveh/apk-release/Kaveh.apk`
- همین نسخه با نام نسخه‌دار: `https://raw.githubusercontent.com/signalmajazi/Kaveh/apk-release/Kaveh-1.9.0.apk` (محتوای هر دو فایل یکی است)
- شاخهٔ `apk-release` (اورفن؛ فقط APK و README)
- ساخته‌شده از کامیت `13d27dc` شاخهٔ `main` (نسخهٔ 1.9.0، versionCode 22، با فشرده‌سازی کتابخانه‌های بومی زیر ۶۰ مگابایت)
- امضا: APK Signature Scheme v2، RSA-4096، گواهی `CN=ir.kaveh.bor, O=Kaveh, C=IR`
- اثر انگشت SHA-256 گواهی: `39:CB:2D:50:7A:FE:3C:E1:75:6A:62:F5:84:BE:0E:C9:D6:E2:55:6B:08:58:4B:AC:68:C0:6C:65:54:10:A2:8D`
- SHA-256 فایل APK: `c60c9d83ad9073ca2dc03cb49788a50e5c2edf8e69f2eae0241a3730630cbdf9`

تأیید: امضای v2 این فایل با کلید و گواهی بالا (RSA-4096/SHA-256)، هش محتوای طبق الگوریتم apksig و اثر انگشت گواهی بررسی شده و درست است. ورک‌فلوی `verify-apk.yml` هم APK منتشرشده را با `apksigner`، `aapt2` و `zipalign` بررسی می‌کند.

تاریخچه: در انتشار 0.2.0 یک بار هش محتوای امضای v2 با فرمول اشتباه محاسبه شده بود و اندروید بسته را «نامعتبر» می‌شناخت؛ آن فایل با همان کلید دوباره امضا و اصلاح شد و نسخهٔ 0.3.0 از ابتدا با اسکریپت اصلاح‌شده امضا شده است.

نکته: نسخه‌ای که قبلاً با کلید دیباگ (`CN=Android Debug`) نصب شده با این نسخه هم‌امضا نیست؛ برای نصب، ابتدا نسخهٔ قبلی را حذف کنید. کلید خصوصی این امضا در مخزن عمومی قرار ندارد.

ورک‌فلوی `verify-apk.yml` پس از هر push به `main` یا با اجرای دستی (`workflow_dispatch`) فایل ثابت `Kaveh.apk` در شاخهٔ `apk-release` را دانلود و بررسی می‌کند؛ پس ابتدا APK جدید را در آن شاخه منتشر کنید و بعد push/اجرا کنید.

### انتشار نسخهٔ بعدی با لینک ثابت

لینک بروزرسانی همیشه `https://raw.githubusercontent.com/signalmajazi/Kaveh/apk-release/Kaveh.apk` است و به آخرین نسخه اشاره می‌کند. برای هر انتشار:

1. APK امضاشده را بسازید و امضا/هش آن را بررسی کنید.
2. در شاخهٔ `apk-release` فایل نسخه‌دار `Kaveh-<version>.apk` را اضافه کنید و همان فایل را بدون تغییر بایت‌ها روی `Kaveh.apk` جایگزین کنید (`cp -p Kaveh-<version>.apk Kaveh.apk`).
3. نام فایل نسخه‌دار، نسخه و SHA-256 را در README همان شاخه، `README.md` و `verify-apk.yml` هماهنگ کنید.
4. ابتدا شاخهٔ `apk-release` و سپس `main` را push کنید تا ورک‌فلوی Verify Published APK اجرا شود.

`Kaveh.apk` باید دقیقاً همان بایت‌های APK امضاشده باشد و هرگز جداگانه امضا یا تغییر داده نشود.

### امضای نسخهٔ ریلیز

شناسهٔ برنامه `ir.kaveh.bor` است (نسخهٔ دیباگ: `ir.kaveh.bor.debug`). namespace کد Kotlin همچنان `ir.kaveh.browser` است.

اگر Secretهای زیر تنظیم نشوند، `app-release.apk` با کلید دیباگ امضا می‌شود (فقط برای تست). برای اینکه ساخت‌های خودکار بعدی هم با همین امضا (`ir.kaveh.bor`) امضا شوند، همان keystore انتشار را در Secretها قرار دهید. برای ساخت کلید جدید:

```bash
keytool -genkeypair -v -keystore kaveh-release.jks -alias ir.kaveh.bor \
  -keyalg RSA -keysize 4096 -validity 10000
base64 -w0 kaveh-release.jks > kaveh-release.jks.b64
```

اگر `KAVEH_KEY_ALIAS` تنظیم نشود، برنامه alias پیش‌فرض `ir.kaveh.bor` را استفاده می‌کند.

سپس در GitHub → Settings → Secrets and variables → Actions:

- Secret `KAVEH_KEYSTORE_BASE64` = محتوای `kaveh-release.jks.b64`
- Secret `KAVEH_KEYSTORE_PASSWORD`
- Secret `KAVEH_KEY_ALIAS` (اختیاری؛ پیش‌فرض `ir.kaveh.bor`)
- Secret `KAVEH_KEY_PASSWORD`
- (اختیاری) Variable `KAVEH_BILLING_BASE_URL` = آدرس سرور اشتراک
- (اختیاری) Variable `KAVEH_AI_BASE_URL` = آدرس سرور هوش کاوه (`POST /v1/ai/complete`)
- (اختیاری) Variable `KAVEH_AD_SLOT_ID` = شناسهٔ جایگاه تبلیغات برای اتصال بعدی

فایل keystore و نسخهٔ base64 آن را هرگز در مخزن commit نکنید.

### وابستگی‌های ساخت

نسخه‌ها در `gradle/libs.versions.toml`:

- AGP 8.7.3، Kotlin 2.0.21، plugin.compose 2.0.21
- Compose BOM 2024.12.01، Material 3، material-icons-extended
- AndroidX WebKit 1.12.1 (برای `ProxyController`)، Biometric 1.1.0، Fragment 1.8.5، core-ktx 1.15.0، activity-compose 1.9.3، lifecycle 2.8.7
- Coroutines 1.9.0، JUnit 4.13.2
- Gradle 8.9 در Actions (سازگار با AGP 8.7.3 و Kotlin 2.0.21)

> در محیط‌هایی که دسترسی به `dl.google.com` / `maven.google.com` ندارند، وابستگی‌های AndroidX/AGP حل نمی‌شوند؛ به همین دلیل ساخت اصلی روی runnerهای GitHub Actions انجام می‌شود.

## ساخت محلی

```bash
# در ریشهٔ مخزن
gradle --no-daemon testDebugUnitTest
gradle --no-daemon assembleDebug assembleRelease
```

خروجی‌ها:

- `app/build/outputs/apk/debug/app-debug.apk`
- `app/build/outputs/apk/release/app-release.apk`

فایل `local.properties` با `sdk.dir=/path/to/Android/Sdk` در `.gitignore` است.

## انتشار سرور اشتراک

سرور مرجع در `server/` بدون وابستگی خارجی است:

```bash
cd server
export KAVEH_SIGNING_SECRET='یک-رمز-تصادفی-طولانی-حداقل-۱۶-نویسه'
npm test
HOST=127.0.0.1 PORT=8787 npm start
```

پشت یک reverse proxy با HTTPS (مثلاً nginx یا Caddy) قرار دهید و متغیر `KAVEH_BILLING_BASE_URL` را در GitHub Actions روی همان دامنه تنظیم کنید. برای محیط واقعی:

- Secret را در مدیر رمز/متغیر محیطی نگه دارید و در کد ننویسید.
- محدودیت نرخ درخواست (rate limit) روی `/v1/entitlement/redeem` اضافه کنید.
- اگر فروش واقعی راه افتاد، پایگاه دادهٔ سفارش/کد و اعتبارسنجی پرداخت را اضافه کنید (پیاده‌سازی فعلی کدها را بی‌حالت و امضاشده بررسی می‌کند و قابل ابطال تک‌تک نیست).
