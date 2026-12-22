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

### امضای نسخهٔ ریلیز

شناسهٔ برنامه `ir.kaveh.bor` است (نسخهٔ دیباگ: `ir.kaveh.bor.debug`). namespace کد Kotlin همچنان `ir.kaveh.browser` است.

اگر Secretهای زیر تنظیم نشوند، `app-release.apk` با کلید دیباگ امضا می‌شود (فقط برای تست). برای امضای واقعی:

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
- AndroidX WebKit 1.12.1 (برای `ProxyController`)، core-ktx 1.15.0، activity-compose 1.9.3، lifecycle 2.8.7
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
