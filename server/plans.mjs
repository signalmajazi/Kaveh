/**
 * Plan metadata mirrored from app/src/main/java/ir/kaveh/browser/billing/PlanCatalog.kt.
 * The free plan stays free; paid plans exist only for features with real server cost.
 */
export const PLANS = [
  {
    id: 'FREE',
    title: 'رایگان',
    tagline: 'همهٔ چیزهای اصلی برای همیشه',
    free: true,
    features: [
      'مرور، تب‌ها و حریم خصوصی پایه',
      'مسدودساز تبلیغ و ردیاب',
      'حالت ناشناس و پاک‌سازی هنگام خروج',
      'شخصی‌سازی کامل ظاهر و پس‌زمینه',
      'فضای تور اختیاری با ماژول جداگانه',
      'بوکمارک، تاریخچه، دانلودر و میان‌برها',
    ],
  },
  {
    id: 'PLUS',
    title: 'کاوه پلاس',
    tagline: 'هوش مصنوعی و همگام‌سازی',
    free: false,
    features: [
      'همهٔ امکانات رایگان',
      'خلاصهٔ هوشمند صفحه و فایل',
      'جست‌وجوی هوشمند با ذکر منبع',
      'همگام‌سازی رمزنگاری‌شده',
      'پشتیبان ابری',
      'سهمیهٔ ماهانهٔ هوش مصنوعی',
    ],
  },
  {
    id: 'PRO',
    title: 'کاوه پرو',
    tagline: 'اتوماسیون و ابزار حرفه‌ای',
    free: false,
    features: [
      'همهٔ امکانات پلاس',
      'سهمیهٔ بیشتر هوش مصنوعی',
      'اتوماسیون و عامل وب',
      'پروفایل‌های جداگانه',
      'ابزار توسعه‌دهنده و یوزراسکریپت',
    ],
  },
  {
    id: 'FAMILY',
    title: 'کاوه خانواده',
    tagline: 'تا ۵ عضو، همراه با کنترل والدین',
    free: false,
    features: [
      'همهٔ امکانات پرو',
      'اشتراک هم‌زمان تا ۵ عضو',
      'کنترل والدین و پروفایل کودک',
      'فیلتر محتوا و محدودیت زمان',
      'گزارش فعالیت هفتگی',
    ],
  },
];

export function findPlan(id) {
  return PLANS.find((plan) => plan.id === String(id || '').toUpperCase()) || null;
}
