package ir.kaveh.browser.billing

import ir.kaveh.browser.ui.i18n.tr

/**
 * The commercial model of Kaveh.
 *
 * Core browsing, privacy (ad-block, private tabs), full theme customization and the
 * optional Tor space are always FREE. Subscriptions exist only for features that carry a
 * real server cost: AI, encrypted sync, cloud storage, automation and family controls.
 */
enum class Plan(val titleFa: String, val taglineFa: String) {
    FREE("رایگان", "همهٔ چیزهای اصلی برای همیشه"),
    PLUS("کاوه پلاس", "هوش مصنوعی و همگام‌سازی"),
    PRO("کاوه پرو", "اتوماسیون و ابزار حرفه‌ای"),
    FAMILY("کاوه خانواده", "تا ۵ عضو، همراه با کنترل والدین");

    val title: String
        get() = tr(titleFa, when (this) {
            FREE -> "Free"
            PLUS -> "Kaveh Plus"
            PRO -> "Kaveh Pro"
            FAMILY -> "Kaveh Family"
        })

    val tagline: String
        get() = tr(taglineFa, when (this) {
            FREE -> "All the essentials, forever"
            PLUS -> "AI and sync"
            PRO -> "Automation and professional tools"
            FAMILY -> "Up to 5 members, with parental controls"
        })
}

enum class Feature(
    val titleFa: String,
    val descriptionFa: String,
    val requiredPlan: Plan,
) {
    CORE(
        "مرور و حریم خصوصی پایه",
        "تب‌ها، مسدودساز، حالت ناشناس، دانلودر، بوکمارک، تاریخچه",
        Plan.FREE,
    ),
    THEMES(
        "شخصی‌سازی کامل ظاهر",
        "تم‌ها، رنگ‌ها، پس‌زمینه، شیشه، فونت و گوشه‌ها",
        Plan.FREE,
    ),
    TOR_SPACE(
        "فضای تور (اختیاری)",
        "دکمهٔ جداگانه و پنهان؛ پس از فعال‌سازی با ماژول تور محلی کار می‌کند",
        Plan.FREE,
    ),
    AI_SUMMARY(
        "خلاصهٔ هوشمند صفحه و فایل",
        "خلاصهٔ مقاله، ترجمه و پرسش از محتوای صفحه",
        Plan.PLUS,
    ),
    AI_SEARCH(
        "جست‌وجوی هوشمند",
        "پاسخ مستقیم با ذکر منبع و جست‌وجوی معنایی",
        Plan.PLUS,
    ),
    SYNC(
        "همگام‌سازی رمزنگاری‌شده",
        "بوکمارک، تاریخچه و تنظیمات روی همهٔ دستگاه‌ها",
        Plan.PLUS,
    ),
    CLOUD_BACKUP(
        "پشتیبان ابری",
        "نسخهٔ پشتیبان رمزنگاری‌شده و بازیابی",
        Plan.PLUS,
    ),
    AUTOMATION(
        "اتوماسیون و عامل وب",
        "انجام کارهای تکراری و مقایسهٔ چند تب",
        Plan.PRO,
    ),
    MULTI_PROFILE(
        "پروفایل‌های جداگانه",
        "فضای کاری، شخصی و خرید با دادهٔ مستقل",
        Plan.PRO,
    ),
    DEVTOOLS(
        "ابزار توسعه‌دهنده",
        "یوزراسکریپت، ابزارهای پیشرفته و اتوماسیون",
        Plan.PRO,
    ),
    PARENTAL(
        "کنترل والدین",
        "فیلتر محتوا، محدودیت زمان و گزارش فعالیت",
        Plan.FAMILY,
    ),
    FAMILY_SHARING(
        "اشتراک خانوادگی",
        "استفادهٔ هم‌زمان تا ۵ عضو خانواده",
        Plan.FAMILY,
    );

    val title: String
        get() = tr(titleFa, TITLE_EN[this] ?: titleFa)

    val description: String
        get() = tr(descriptionFa, DESCRIPTION_EN[this] ?: descriptionFa)

    private companion object {
        val TITLE_EN: Map<Feature, String> = mapOf(
            CORE to "Basic browsing and privacy",
            THEMES to "Full appearance customization",
            TOR_SPACE to "Tor space (optional)",
            AI_SUMMARY to "Smart summaries of pages and files",
            AI_SEARCH to "Smart search",
            SYNC to "Encrypted sync",
            CLOUD_BACKUP to "Cloud backup",
            AUTOMATION to "Automation and web agent",
            MULTI_PROFILE to "Separate profiles",
            DEVTOOLS to "Developer tools",
            PARENTAL to "Parental controls",
            FAMILY_SHARING to "Family sharing",
        )

        val DESCRIPTION_EN: Map<Feature, String> = mapOf(
            CORE to "Tabs, blocker, private mode, downloads, bookmarks, history",
            THEMES to "Themes, colors, backgrounds, glass, font and corners",
            TOR_SPACE to "A separate, hidden button; once enabled it works with a local Tor module",
            AI_SUMMARY to "Article summaries, translation and questions about page content",
            AI_SEARCH to "Direct answers with sources and semantic search",
            SYNC to "Bookmarks, history and settings on all devices",
            CLOUD_BACKUP to "Encrypted backup and restore",
            AUTOMATION to "Repeating tasks and comparing several tabs",
            MULTI_PROFILE to "Work, personal and shopping spaces with independent data",
            DEVTOOLS to "User scripts, advanced tools and automation",
            PARENTAL to "Content filter, time limits and activity reports",
            FAMILY_SHARING to "Use by up to 5 family members at once",
        )
    }
}

data class PlanInfo(
    val plan: Plan,
    val priceNote: String,
    val highlights: List<String>,
    val recommended: Boolean = false,
)

object PlanCatalog {

    fun rank(plan: Plan): Int = when (plan) {
        Plan.FREE -> 0
        Plan.PLUS -> 1
        Plan.PRO -> 2
        Plan.FAMILY -> 2
    }

    fun includes(plan: Plan, feature: Feature): Boolean {
        if (plan == Plan.FREE && feature.requiredPlan != Plan.FREE) return false
        if (feature.requiredPlan == Plan.FAMILY) return plan == Plan.FAMILY
        return rank(plan) >= rank(feature.requiredPlan)
    }

    fun featuresFor(plan: Plan): List<Feature> = Feature.entries.filter { includes(plan, it) }

    val plans: List<PlanInfo>
        get() = listOf(
            PlanInfo(
                plan = Plan.FREE,
                priceNote = tr("همیشه رایگان", "Always free"),
                highlights = listOf(
                    tr("مرور نامحدود با موتور کرومیوم دستگاه", "Unlimited browsing with the device’s Chromium engine"),
                    tr("مسدودساز تبلیغ و ردیاب", "Ad and tracker blocker"),
                    tr("حالت ناشناس و پاک‌سازی هنگام خروج", "Private mode and clear on exit"),
                    tr("شخصی‌سازی کامل تم و پس‌زمینه", "Full theme and background customization"),
                    tr("فضای تور اختیاری (با ماژول جداگانه)", "Optional Tor space (with a separate module)"),
                    tr("بوکمارک، تاریخچه، دانلودر و میان‌برها", "Bookmarks, history, downloads and shortcuts"),
                ),
            ),
            PlanInfo(
                plan = Plan.PLUS,
                priceNote = tr("اشتراک ماهانه یا سالانه", "Monthly or yearly subscription"),
                recommended = true,
                highlights = listOf(
                    tr("همهٔ امکانات رایگان", "All free features"),
                    tr("خلاصهٔ هوشمند صفحه و فایل", "Smart summaries of pages and files"),
                    tr("جست‌وجوی هوشمند با ذکر منبع", "Smart search with sources"),
                    tr("همگام‌سازی رمزنگاری‌شده", "Encrypted sync"),
                    tr("پشتیبان ابری", "Cloud backup"),
                    tr("سهمیهٔ ماهانهٔ هوش مصنوعی", "Monthly AI quota"),
                ),
            ),
            PlanInfo(
                plan = Plan.PRO,
                priceNote = tr("اشتراک ماهانه یا سالانه", "Monthly or yearly subscription"),
                highlights = listOf(
                    tr("همهٔ امکانات پلاس", "All Plus features"),
                    tr("سهمیهٔ بیشتر هوش مصنوعی", "More AI quota"),
                    tr("اتوماسیون و عامل وب", "Automation and web agent"),
                    tr("پروفایل‌های جداگانه", "Separate profiles"),
                    tr("ابزار توسعه‌دهنده و یوزراسکریپت", "Developer tools and user scripts"),
                ),
            ),
            PlanInfo(
                plan = Plan.FAMILY,
                priceNote = tr("اشتراک ماهانه یا سالانه برای خانواده", "Monthly or yearly family subscription"),
                highlights = listOf(
                    tr("همهٔ امکانات پرو", "All Pro features"),
                    tr("اشتراک هم‌زمان تا ۵ عضو", "Shared by up to 5 members at once"),
                    tr("کنترل والدین و پروفایل کودک", "Parental controls and child profile"),
                    tr("فیلتر محتوا و محدودیت زمان", "Content filter and time limits"),
                    tr("گزارش فعالیت هفتگی", "Weekly activity report"),
                ),
            ),
        )
}
