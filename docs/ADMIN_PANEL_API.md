# API پنل مدیریت کاوه (برای اتصال به هاست)

پنل مدیریت داخل برنامه (`AdminPanelScreen.kt`) الان تنظیمات و آمار را روی خود دستگاه نگه
می‌دارد. وقتی پنل میزبانی آماده شد، کافی است همین نشانی‌ها را روی سرور پیاده کنید و نشانی پایه
را در برنامه تنظیم کنید. قرارداد پیشنهادی (JSON روی HTTPS، احراز هویت با توکن مدیر):

## احراز هویت

همهٔ مسیرها به‌جز `/v1/admin/login` هدر زیر را می‌خواهند:

```
Authorization: Bearer <admin_token>
```

`POST /v1/admin/login` — بدنه: `{ "email": "...", "password": "..." }`
پاسخ: `{ "token": "...", "expiresAt": 1730000000 }`

## آمار

`GET /v1/admin/stats` — پاسخ:

```json
{
  "devices": 1200,
  "activeToday": 310,
  "downloads": 5400,
  "blockedAds": 98000,
  "aiRequests": 700,
  "accounts": 420
}
```

## تبلیغات

`GET /v1/admin/ads` و `PUT /v1/admin/ads` — بدنه/پاسخ:

```json
{
  "enabled": true,
  "slots": [
    { "id": "home_top", "title": "عنوان بنر", "imageUrl": "https://...", "targetUrl": "https://...", "active": true }
  ]
}
```

نگاشت با فیلدهای برنامه: `store.adsEnabled` ← `enabled`، `store.adBannerTitle` ← `title`،
`store.adBannerUrl` ← `targetUrl`.

## هوش مصنوعی

`GET /v1/admin/ai` و `PUT /v1/admin/ai` — بدنه/پاسخ:

```json
{
  "baseUrl": "https://api.example.com",
  "instructions": "دستور سیستمی…",
  "freeForAll": false
}
```

قرارداد خود سرویس هوش (که `AiService.kt` صدا می‌زند):

`POST {baseUrl}/v1/ai/complete`
بدنه: `{ "task": "summary|ask|translate", "text": "...", "input": "...", "language": "fa|en", "instructions": "..." }`
پاسخ: `{ "result": "..." }` یا `{ "text": "..." }`

## کاربران و ورود با ایمیل

`POST /v1/account/request-code` — بدنه: `{ "email": "user@example.com" }`
پاسخ: `{ "sent": true, "expiresIn": 300 }` (سرور کد ۶ رقمی را ایمیل می‌کند)

`POST /v1/account/verify-code` — بدنه: `{ "email": "...", "code": "123456" }`
پاسخ: `{ "token": "...", "email": "..." }`

`GET /v1/account/me` — پاسخ: `{ "email": "...", "plan": "plus", "createdAt": 1730000000 }`

`POST /v1/account/sync` — بدنه: `{ "backup": "<خروجی backupJson>" }`
پاسخ: `{ "saved": true, "updatedAt": 1730000000 }`

`GET /v1/account/sync` — پاسخ: `{ "backup": "<خروجی backupJson>", "updatedAt": 1730000000 }`

## مدیریت کاربران

`GET /v1/admin/users?query=...&page=1` — پاسخ:

```json
{ "items": [ { "email": "...", "plan": "free", "verified": true, "createdAt": 1730000000 } ], "total": 420 }
```

`PATCH /v1/admin/users/{email}` — بدنه: `{ "plan": "plus", "disabled": false }`

## ترتیب اتصال پیشنهادی

1. مسیرهای بالا را روی هاست پیاده کنید و `baseUrl` را به برنامه بدهید.
2. در آینده یک فایل `AdminApi.kt` کنار `AdminPanelScreen.kt` اضافه می‌شود که همین مسیرها را
   صدا بزند؛ ساختار فرم‌ها و فیلدهای ذخیره‌ساز از قبل با همین نام‌ها آماده است.
3. تا قبل از اتصال، همه‌چیز محلی می‌ماند و هیچ داده‌ای خودکار ارسال نمی‌شود.
