package ir.kaveh.browser.billing

/**
 * The commercial model of Kaveh.
 *
 * Core browsing, privacy (ad-block, private tabs), full theme customization and the
 * optional Tor space are always FREE. Subscriptions exist only for features that carry a
 * real server cost: AI, encrypted sync, cloud storage, automation and family controls.
 */
enum class Plan(val title: String, val tagline: String) {
    FREE("رایگان", "همهٔ چیزهای اصلی برای همیشه"),
    PLUS("کاوه پلاس", "هوش مصنوعی و همگام‌سازی"),
    PRO("کاوه پرو", "اتوماسیون و ابزار حرفه‌ای"),
    FAMILY("کاوه خانواده", "تا ۵ عضو، همراه با کنترل والدین"),
}

enum class Feature(
    val title: String,
    val description: String,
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
    ),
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

    val plans: List<PlanInfo> = listOf(
        PlanInfo(
            plan = Plan.FREE,
            priceNote = "همیشه رایگان",
            highlights = listOf(
                "مرور نامحدود با موتور کرومیوم دستگاه",
                "مسدودساز تبلیغ و ردیاب",
                "حالت ناشناس و پاک‌سازی هنگام خروج",
                "شخصی‌سازی کامل تم و پس‌زمینه",
                "فضای تور اختیاری (با ماژول جداگانه)",
                "بوکمارک، تاریخچه، دانلودر و میان‌برها",
            ),
        ),
        PlanInfo(
            plan = Plan.PLUS,
            priceNote = "اشتراک ماهانه یا سالانه",
            recommended = true,
            highlights = listOf(
                "همهٔ امکانات رایگان",
                "خلاصهٔ هوشمند صفحه و فایل",
                "جست‌وجوی هوشمند با ذکر منبع",
                "همگام‌سازی رمزنگاری‌شده",
                "پشتیبان ابری",
                "سهمیهٔ ماهانهٔ هوش مصنوعی",
            ),
        ),
        PlanInfo(
            plan = Plan.PRO,
            priceNote = "اشتراک ماهانه یا سالانه",
            highlights = listOf(
                "همهٔ امکانات پلاس",
                "سهمیهٔ بیشتر هوش مصنوعی",
                "اتوماسیون و عامل وب",
                "پروفایل‌های جداگانه",
                "ابزار توسعه‌دهنده و یوزراسکریپت",
            ),
        ),
        PlanInfo(
            plan = Plan.FAMILY,
            priceNote = "اشتراک ماهانه یا سالانه برای خانواده",
            highlights = listOf(
                "همهٔ امکانات پرو",
                "اشتراک هم‌زمان تا ۵ عضو",
                "کنترل والدین و پروفایل کودک",
                "فیلتر محتوا و محدودیت زمان",
                "گزارش فعالیت هفتگی",
            ),
        ),
    )
}
