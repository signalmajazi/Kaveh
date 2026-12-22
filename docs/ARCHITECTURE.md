# معماری کاوه

## نمای کلی

کاوه یک اپلیکیشن اندروید تک‌ماژولی (`:app`) با Kotlin، Jetpack Compose و Material 3 است. کل منطق مرور روی موتور سیستم (Android System WebView) اجرا می‌شود و هیچ سروری برای کارهای عادی لازم نیست.

```text
MainActivity (enableEdgeToEdge)
  └─ KavehRoot
       ├─ KavehTheme (RTL، قلم وزیرمتن، مقیاس قلم، پالت بر پایهٔ ThemeConfig)
       ├─ KavehBackground (گرادیان + عکس پس‌زمینه + تیرگی)
       ├─ NavState (پشتهٔ صفحه‌ها: HOME, BROWSER, TABS, BOOKMARKS, HISTORY,
       │            DOWNLOADS, SETTINGS, APPEARANCE, SUBSCRIPTION, TOR_GATE, TOR_SPACE,
       │            AI, PARENTAL, SYNC, PROFILES)
       └─ صفحه‌ها
```

- **بدون کتابخانه‌های سنگین**: ناوبری دست‌ساز (`NavState` + `BackHandler`)، ذخیره‌سازی با `SharedPreferences` + `org.json`، بدون Hilt/Coil/navigation-compose.
- **قرار دادن سرویس‌ها**: `App` در `App.kt` یک service locator سبک است: `store`، `theme`، `tor`، `entitlement`، `parental`.
- **رابط راست‌به‌چپ** با `LocalLayoutDirection provides LayoutDirection.Rtl` و در کل برنامه اعمال می‌شود.

## بخش‌ها

### `browser/TabManager.kt`
- مالک `BrowserTab`ها (هر تب یک `WebView` مستقل) است تا با جابه‌جایی بین صفحه‌های Compose زنده بمانند.
- `WebViewClient`:
  - `shouldInterceptRequest`: مسدودسازی دامنه‌ها با `AdBlocker` (بدون وابستگی به شبکه).
  - `shouldOverrideUrlLoading`: مدیریت `http/https`؛ ارجاع شِمه‌های بیرونی به اندروید؛ جلوگیری از `.onion` وقتی فضای تور متصل نیست؛ توقف کامل بارگذاری وقتی فضا در حالت CONNECTING/ERROR است (fail-closed).
  - `onReceivedSslError`: لغو همیشگی گواهی نامعتبر.
  - `onPageFinished`: ثبت تاریخچه فقط برای تب عادی و وقتی فضای تور خاموش است.
- `DownloadListener`: دانلود با `DownloadManager` در پوشهٔ اختصاصی برنامه؛ در فضای تور دانلود غیرفعال است.
- سیاست صفحه (`applyPagePolicy`): حالت دسکتاپ، کاهش مصرف داده و سطح امنیت فضای تور (استاندارد / امن‌تر / امن‌ترین) را روی WebView اعمال می‌کند.
- `clearWebViewData`: پاک‌کردن کوکی‌ها، کوکی‌های نشست و `WebStorage` هنگام خروج از فضای تور یا پاک‌سازی داده‌ها.
- `extractArticle`: استخراج متن اصلی صفحه با جاوااسکریپت برای حالت مطالعه و هوش کاوه؛ در سطح امن‌ترین تور که جاوااسکریپت خاموش است، متن خالی برمی‌گردد.
- فیلتر والدین: `newTab`، `navigate` و `shouldOverrideUrlLoading` پیش از هر بارگذاری `App.parental.isBlocked(url)` را بررسی می‌کنند.

### `ai/`
- `AiService`: کلاینت `POST {AI_BASE_URL}/v1/ai/complete` برای خلاصه/پرسش/ترجمه؛ اگر آدرس تنظیم نشده باشد هیچ درخواستی ارسال نمی‌شود و خطای صریح برمی‌گرداند.

### `parental/`
- `SiteFilter`: تطبیق خالص دامنه/کلیدواژه (تست‌شده).
- `ParentalRepository`: فهرست قوانین، فعال‌سازی و PIN هش‌شده (SHA-256)؛ فعال بودن فیلتر به اعتبار پلن خانواده گره خورده است.

### `data/`
- `BrowserStore`: بوکمارک، تاریخچه (حداکثر ۳۰۰)، میان‌برهای خانه، دانلودها (حداکثر ۱۰۰) و کلیدهای تنظیمات؛ همه با JSON در `SharedPreferences`. هر پروفایل `SharedPreferences` مستقل دارد (`kaveh_data_<id>`).
- `BackupCodec`: رمزنگاری/رمزگشایی AES-GCM با کلید PBKDF2-HMAC-SHA256 برای فایل پشتیبان محلی (تست‌شده).
- `SearchSuggestions`: ساخت پیشنهادهای جست‌وجو از نشانی/جست‌وجوی مستقیم، تاریخچه، بوکمارک و میان‌برها (تست‌شده).
- `AdBlocker`: فهرست ۳۰ هزار دامنه (`assets/blocklist.txt`) را یک بار در حافظه بارگذاری می‌کند و زیر‌دامنه‌ها را هم با تطبیق دامنهٔ والد مسدود می‌کند. بارگذاری thread-safe است چون از نخ WebView صدا زده می‌شود.
- `Models.kt`: مدل‌های داده (از جمله `Profile`) و فهرست موتورهای جست‌وجو.

### `tor/TorController.kt`
- وضعیت‌های `OFF / CONNECTING / CONNECTED / ERROR` و قفل اختیاری `unlocked` (تا فعال‌سازی از تنظیمات، هیچ صفحه یا اشاره‌ای به تور وجود ندارد).
- روشن‌کردن:
  1. بررسی پشتیبانی WebView از `PROXY_OVERRIDE` (androidx.webkit).
  2. `ProxyController.setProxyOverride` با قانون `socks://host:port` **بدون** `.addDirect()`؛ بنابراین اگر پروکسی در دسترس نباشد ترافیک هرگز مستقیم نمی‌رود.
  3. `onTurnedOn` در `MainActivity` همهٔ تب‌ها و داده‌ها را پاک می‌کند.
  4. آزمون سوکت TCP به پروکسی محلی (چند تلاش با فاصله)؛ در صورت موفقیت `CONNECTED` و در غیر این صورت `ERROR` با پیام راهنما.
- خاموش‌کردن: `clearProxyOverride` و پاک‌سازی داده‌ها از طریق `onTurnedOff`.
- `openModuleApp`: باز کردن Orbot اگر نصب باشد (`<queries>` در مانیفست اعلام شده).
- سطح امنیت: استاندارد (همه فعال)، امن‌تر (جاوااسکریپت فقط روی HTTPS)، امن‌ترین (بدون جاوااسکریپت و تصویر).

### `billing/`
- `PlanCatalog`: پلن‌ها و قابلیت‌ها با مدل «هسته رایگان، سرورها اشتراکی».
- `EntitlementRepository`: پلن فعلی، انقضا و آخرین کد را نگه می‌دارد؛ `redeem(code)` درخواست `POST {BILLING_BASE_URL}/v1/entitlement/redeem` را با `HttpURLConnection` می‌فرستد. اگر `BILLING_BASE_URL` خالی باشد، درخواست ارسال نمی‌شود و برنامه صادقانه در پلن رایگان می‌ماند.

### `ui/`
- `theme/ThemeConfig.kt`: مدل تم، پنج پیش‌تنظیم، رنگ‌های آماده و `ThemeRepository`.
- `theme/KavehTheme.kt`: ساخت پالت روشن/تیره از روی `ThemeConfig`، قلم وزیرمتن و پس‌زمینه.
- `components/`: `GlassCard`, `ScreenTopBar`, `IconCircleButton`, `PillButton`, `SwitchRow`, `ActionRow`, `OptionChip`, `InfoNote`, `AdSlot`, `EmptyState`, `KavehLogo`, `KavehTextField`.
- `screens/`: خانه، مرورگر (با حالت مطالعه)، تب‌ها، بوکمارک‌ها، تاریخچه، دانلودها، تنظیمات، ظاهر و تم، اشتراک، دروازهٔ تور، فضای تور، هوش کاوه، کنترل والدین، پشتیبان و همگام‌سازی، پروفایل‌ها.
- `util/JalaliDate.kt`: تبدیل و قالب‌بندی تاریخ جلالی بدون وابستگی به `android.icu` (تست‌شده).

## جریان داده و حریم خصوصی

| داده | محل ذخیره | ارسال به سرور |
| --- | --- | --- |
| بوکمارک، تاریخچه، میان‌برها، دانلودها | `SharedPreferences` محلی | خیر |
| تم و تنظیمات | `SharedPreferences` محلی | خیر |
| پلن اشتراک و کد | `SharedPreferences` محلی | فقط هنگام فعال‌سازی کد |
| کوکی‌ها و حافظهٔ سایت | WebView دستگاه | مطابق رفتار عادی مرور |
| فایل‌های دانلود و اسکرین‌شات | پوشهٔ اختصاصی برنامه | خیر |

## تست‌ها

- `UrlUtilsTest`: نرمال‌سازی نشانی/جست‌وجو، تشخیص دامنه و `.onion`.
- `JalaliDateTest`: نوروز ۱۴۰۳ و ۱۴۰۴، اول دی ۱۴۰۳ و ۳۰ اسفند ۱۴۰۳ (سال کبیسه).
- `PlanCatalogTest`: رایگان بودن هسته/تم/تور و انحصار قابلیت‌های سرورمحور به پلن‌های بالاتر.
- `SearchSuggestionsTest`: ترتیب و ادغام پیشنهادهای جست‌وجو و حذف تکراری‌ها.
- `BackupCodecTest`: رمزنگاری/رمزگشایی پشتیبان، رد گذرواژهٔ نادرست و کوتاه.
- `SiteFilterTest`: تطبیق دامنه، زیر‌دامنه و کلیدواژه در فیلتر والدین.
- `server/test.mjs`: امضا و بررسی کد، دستکاری، انقضا و endpoint HTTP.

## تصمیم‌های طراحی

- **بدون مرورگر قابل‌برنامه‌ریزی یا WebView جایگزین**: وابستگی به WebView سیستم یعنی به‌روزرسانی امنیتی از طریق Google Play/سیستم انجام می‌شود و حجم APK پایین می‌ماند.
- **بدون کتابخانهٔ ناوبری**: پشتهٔ صفحه‌ها کوچک و قابل‌پیش‌بینی است؛ `BackHandler` در `BrowserScreen` اولویت دارد تا ابتدا داخل صفحه عقب برود و بعد صفحه عوض شود.
- **فضای تور fail-closed**: هیچ مسیر «اگر پروکسی نبود مستقیم برو» وجود ندارد.
