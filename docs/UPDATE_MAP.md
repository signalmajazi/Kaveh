# نقشهٔ بروزرسانی کاوه (Update Map)

این نقشه برای این است که در هر بروزرسانی فقط بخش‌های مربوط به تغییر را مرور و بازبینی کنیم و
لازم نباشد همهٔ پروژه دوباره مرور شود (و کش/سابقه بی‌جهت پر نشود).

## قاعدهٔ کار

1. هر درخواست تغییر را به یکی از «حوزه‌ها»ی جدول زیر وصل کنید.
2. فقط فایل‌های ستون «فایل‌های اصلی» آن حوزه را بخوانید/ویرایش کنید مگر تغییری در لایهٔ
   مشترک (`data/`, `browser/TabManager.kt`, `ui/KavehRoot.kt`) لازم باشد.
3. در انتهای کار یک خط به «دفترچهٔ نسخه‌ها» اضافه کنید: نسخه، حوزه‌ها، فایل‌های تغییرکرده.
4. اگر تغییری در هیچ حوزه‌ای جا نشد، حوزهٔ تازه‌ای به جدول اضافه کنید.

## حوزه‌ها و فایل‌ها

| حوزه | فایل‌های اصلی | نکته |
|---|---|---|
| قفل و امنیت | `security/AppLock.kt`, `security/PinHasher.kt`, `ui/screens/LockScreen.kt`, `security/BiometricAuth.kt` | رمز ۴ تا ۶۴ کاراکتری؛ PIN عددی با صفحه‌کلید عددی، بقیه با صفحه‌کلید متنی |
| شروع و جست‌وجو | `ui/screens/ChromeStartPage.kt`, `browser/TabManager.kt` (`navigate`), `data/Models.kt` (`SEARCH_ENGINES`) | جست‌وجوی صوتی مستقیم می‌رود؛ جست‌وجوی تصویری Bing/Yandex؛ موتورها: گوگل، پارس‌گد، داک‌داک‌گو، بینگ، یاندکس |
| صفحهٔ اول و منو | `ui/screens/HomeScreen.kt`, `ui/screens/BrowserScreen.kt`, `ui/components/Common.kt` | میان‌برهای کشویی؛ منو با دکمهٔ برگشت بسته می‌شود |
| تب‌ها و گروه‌ها | `ui/screens/TabsScreen.kt`, `ui/screens/TabGroupDialogs.kt`, `browser/TabManager.kt` | نوار گروه‌ها پایین مرورگر؛ هایلایت استوری بالای تب‌ها |
| دانلود و پخش | `ui/screens/LibraryScreens.kt` (`DownloadsScreen`), `browser/TabManager.kt` (`downloadUrl`), `data/Models.kt` (`DownloadItem`) | فیلتر نوع فایل، اندازه/وضعیت، باز کردن، اشتراک، پخش صدا/ویدیو |
| بوکمارک/تاریخچه/خواندن | `ui/screens/LibraryScreens.kt`, `data/BrowserStore.kt` | — |
| ستاره و هایلایت سایت | `data/BrowserStore.kt` (`siteRatings`, `highlightUrl`), `ui/screens/BrowserScreen.kt`, `ui/screens/TabsScreen.kt` | امتیاز ۱ تا ۵ در حافظهٔ مرورگر می‌ماند |
| تنظیمات | `ui/screens/SettingsScreen.kt` | زبان، قفل، تبلیغات، موتور جست‌وجو، پشتیبانی (ایمیل پشت دکمه) |
| ظاهر و تم | `ui/theme/KavehTheme.kt`, `ui/theme/ThemeConfig.kt`, `ui/theme/KavehBackdrop.kt`, `ui/screens/ThemeStudioScreen.kt` | رنگ‌ها از پالت زندهٔ تم می‌آیند؛ صحنه‌های ترسیمی و سه عکس زمستانی داخلی (`bg_winter_*`) |
| وب‌سایت‌های پربازدید | `ui/screens/PopularSitesScreen.kt`, `ui/KavehRoot.kt`, `ui/screens/ChromeStartPage.kt`, `ui/screens/HomeScreen.kt` | گرید چهارستونی سایت‌های ایرانی؛ `KavehScreen.POPULAR_SITES` |
| زبان | `ui/i18n/Strings.kt`, `ui/KavehRoot.kt` (`key(language)`), `ui/theme/KavehTheme.kt` (`LayoutDirection`) | `tr("fa","en")` یک تابع معمولی است؛ با تغییر زبان کل درخت صفحه‌ها بازسازی می‌شود |
| حساب، ایمیل و همگام‌سازی | `ui/screens/SyncScreen.kt`, `data/BrowserStore.kt` (`accountEmail`, `accountVerified`), `data/BackupCodec.kt` | ورود با ایمیل ← کد ۶ رقمی ← همگام‌سازی |
| هوش مصنوعی | `ui/screens/AiScreen.kt`, `ai/AiService.kt` | نشانی سرور از `AI_BASE_URL` ساخت |
| پشتیبان | `data/BrowserStore.kt` (`backupJson`, `restoreBackupJson`), `ui/screens/SyncScreen.kt` | — |
| تور | `ui/screens/TorScreens.kt`, `tor/*` | — |
| کنترل والدین | `ui/screens/ParentalScreen.kt`, `parental/*` | — |
| اشتراک | `ui/screens/SubscriptionScreen.kt`, `billing/*` | — |
| پشتیبانی | `util/Support.kt`, `ui/screens/SettingsScreen.kt` | نشانی ایمیل فقط بعد از زدن دکمه نمایش داده می‌شود |
| ساخت و انتشار | `.github/workflows/android.yml`, `.github/workflows/verify-apk.yml`, `app/build.gradle.kts`, `docs/BUILD_AND_RELEASE.md` | امضا با کلید کاوه و انتشار در شاخهٔ `apk-release` |

## دفترچهٔ نسخه‌ها

| نسخه | حوزه‌ها | خلاصه |
|---|---|---|
| 0.7.0 | ظاهر و تم، تب‌ها، مستندات | وردمارک تک‌رنگ، دربارهٔ کاوه، PDF و تب‌های تودرتو |
| 1.1.0 | ظاهر و تم، وب‌سایت‌های پربازدید، صفحهٔ اول و منو، تنظیمات، زبان، ساخت و انتشار | سه پس‌زمینهٔ عکسی زمستانی، استودیوی تم کامل، صفحهٔ وب‌سایت‌های پربازدید، حذف پنل مدیریت و کلید تبلیغات، غیرفعال‌سازی تور، تکمیل انگلیسی، نسخه 1.1.0 |
| 1.3.0 | ظاهر و تم، صفحهٔ اول و جست‌وجو، تب‌ها و گروه‌ها، ساخت و انتشار | عنوان‌های سفید خودکار روی پس‌زمینهٔ عکسی، صفحهٔ جست‌وجو و مرورگر تمام‌صفحه، صفحهٔ اختصاصی گروه تب‌ها، گروه‌بندی شبیه کروم با پیش‌نمایش و ساخت گروه داخل همان صفحه، باز شدن تب‌های جدید داخل گروه فعال، پیش‌فرض شدن پارس‌گرد |
| 1.2.0 | خوانایی نوار پایین روی پس‌زمینهٔ عکسی، پس‌زمینهٔ پیش‌فرض «درخت برفی»، تغییر پیش‌فرض جست‌وجو به بینگ و سخت‌سازی حریم خصوصی WebView | نوار شیشه‌ای ثابت برای نوار پایین و دکمه‌های بالای صفحهٔ اصلی، مهاجرت تم به نسخهٔ ۴ برای پس‌زمینهٔ عکسی، حذف گوگل از پیش‌فرض‌ها و میان‌بر قدیمی، غیرفعال‌سازی Safe Browsing/دسترسی فایل/موقعیت مکانی/ذخیرهٔ فرم/دیباگ WebView |
| 1.0.0 | قفل و امنیت، شروع و جست‌وجو، صفحهٔ اول و منو، تب‌ها و گروه‌ها، دانلود و پخش، ستاره و هایلایت، تنظیمات، ظاهر و تم، زبان، حساب و همگام‌سازی، پنل مدیریت، مستندات | رمز با هر کاراکتر، صفحهٔ دانلود کامل با پخش، زبان انگلیسی، پارس‌گد، منوی برگشت‌پذیر، ستاره و اشتراک‌گذاری سایت، میان‌بر کشویی، هایلایت استوری، نوار گروه‌ها، ورود با ایمیل، پنل مدیریت، نقشهٔ بروزرسانی |

## چک‌لیست سریع هر بروزرسانی

- [ ] حوزه(ها) و فایل‌ها را از جدول انتخاب کردم (نه کل پروژه).
- [ ] `./gradlew` محلی اجرا نشد؛ ساخت روی GitHub Actions است.
- [ ] پس از سبز شدن ساخت، APK با کلید کاوه امضا و در `apk-release` منتشر شد.
- [ ] نسخه در `app/build.gradle.kts` و `verify-apk.yml` هماهنگ است.
- [ ] یک خط به دفترچهٔ نسخه‌ها اضافه شد.
