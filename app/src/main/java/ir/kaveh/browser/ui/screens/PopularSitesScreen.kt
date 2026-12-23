package ir.kaveh.browser.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.kaveh.browser.browser.TabManager
import ir.kaveh.browser.ui.KavehScreen
import ir.kaveh.browser.ui.NavState
import ir.kaveh.browser.ui.components.ScreenTopBar
import ir.kaveh.browser.ui.components.backdropTextShadow
import ir.kaveh.browser.ui.i18n.tr
import ir.kaveh.browser.ui.theme.LocalKavehPalette
import ir.kaveh.browser.ui.theme.kavehFontFamily
import ir.kaveh.browser.ui.theme.kavehScreenBackground

/** One curated website shown on the «popular websites» page. */
data class PopularSite(
    val id: String,
    val nameFa: String,
    val nameEn: String,
    val url: String,
    val background: Long,
    val foreground: Long,
) {
    val displayName: String get() = tr(nameFa, nameEn)
    val initial: String get() = tr(nameFa, nameEn).trim().take(1)
}

object PopularSites {
    /** Curated Iranian sites, ordered right-to-left the way the grid reads. */
    val all: List<PopularSite> = listOf(
        PopularSite("digikala", "دیجی‌کالا", "Digikala", "https://www.digikala.com", 0xFFFCE7EB, 0xFFE0244A),
        PopularSite("mci", "همراه اول", "Hamrah-e Aval", "https://mci.ir", 0xFFE4EFFB, 0xFF1A8FE3),
        PopularSite("torob", "ترب", "Torob", "https://torob.com", 0xFFE4F2E6, 0xFFD9383A),
        PopularSite("behtarinino", "بهترینو", "Behtarinino", "https://behtarinino.com", 0xFFE9EBFB, 0xFF3B4BC8),
        PopularSite("snapp", "اسنپ", "Snapp", "https://snapp.ir", 0xFFE4F4EA, 0xFF2BB24C),
        PopularSite("hamrahman", "همراه من", "Hamrah-e Man", "https://my.mci.ir", 0xFFE8F1FC, 0xFF2D7FF0),
        PopularSite("varzesh3", "ورزش۳", "Varzesh3", "https://www.varzesh3.com", 0xFFE3F4F1, 0xFF1F9D8B),
        PopularSite("balad", "بلد", "Balad", "https://balad.ir", 0xFFFCF4DE, 0xFF7B4BC9),
        PopularSite("dolateMan", "دولت من", "Dolat-e Man", "https://my.gov.ir", 0xFFE5F0FD, 0xFF2E7CD6),
        PopularSite("khabarfoori", "خبرفوری", "Khabarfoori", "https://khabarfoori.com", 0xFFE1F5EC, 0xFF169B62),
        PopularSite("cafevideo", "کافه ویدیو", "Cafe Video", "https://cafevideo.com", 0xFFFCE7EC, 0xFFD6335F),
        PopularSite("avano", "اوانو", "Avano", "https://avano.ir", 0xFFE2F5F1, 0xFF0F9D8F),
        PopularSite("adliran", "عدل ایران", "Adl-e Iran", "https://adliran.ir", 0xFFE7ECF8, 0xFF31427A),
        PopularSite("technolife", "تکنولایف", "Technolife", "https://technolife.ir", 0xFFE6EEFB, 0xFF25467F),
        PopularSite("basalam", "باسلام", "Basalam", "https://basalam.com", 0xFFFDEDE4, 0xFFE8752C),
        PopularSite("khanoumi", "خانومی", "Khanoumi", "https://www.khanoumi.com", 0xFFFCE7F3, 0xFFD93B8C),
        PopularSite("rubika", "روبیکا", "Rubika", "https://rubika.ir", 0xFFFDF4DC, 0xFFE0A21B),
        PopularSite("shadin", "شادین", "Shadin", "https://shadin.ir", 0xFFFCE8EC, 0xFFD9325B),
        PopularSite("mymedio", "مای مدیو", "MyMedio", "https://mymedio.ir", 0xFFE4F0FB, 0xFF2E86D8),
        PopularSite("nishan", "نشان", "Nishan", "https://nishan.ir", 0xFFE5F5F0, 0xFF169C84),
        PopularSite("bale", "بله", "Bale", "https://bale.ai", 0xFFE3F5EC, 0xFF16A958),
        PopularSite("tamin", "تامین اجتماعی", "Tamin Ejtemaei", "https://eservices.tamin.ir", 0xFFE8EDF8, 0xFF2B4A8C),
        PopularSite("telewebion", "تلوبیون", "Telewebion", "https://telewebion.com", 0xFFFDECEC, 0xFFD93636),
        PopularSite("alibaba", "علی بابا", "Alibaba", "https://www.alibaba.ir", 0xFFFDF3DC, 0xFFE09A16),
    )
}

@Composable
fun PopularSitesScreen(nav: NavState, tabs: TabManager) {
    val p = LocalKavehPalette.current
    val sites = PopularSites.all
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(kavehScreenBackground(Color(0xFFFAF8F2)))
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            ScreenTopBar(
                title = tr("وب‌سایت‌های پربازدید", "Popular websites"),
                subtitle = tr(
                    "سایت‌های پرمصرف ایرانی؛ با یک ضربه باز می‌شوند",
                    "Popular Iranian sites; open with a single tap",
                ),
                onBack = { nav.back() },
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
            ) {
                Spacer(Modifier.height(6.dp))
                sites.chunked(4).forEach { rowSites ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        rowSites.forEach { site ->
                            SiteTile(
                                site = site,
                                modifier = Modifier.weight(1f),
                                onClick = {
                                    tabs.newTab(site.url)
                                    nav.go(KavehScreen.BROWSER)
                                },
                            )
                        }
                        repeat(4 - rowSites.size) {
                            Spacer(Modifier.weight(1f))
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                }
                Text(
                    text = tr(
                        "سایت‌های پرکاربرد ایرانی در یک نگاه؛ بدون نیاز به جست‌وجو.",
                        "Frequently used Iranian sites at a glance, without searching.",
                    ),
                    style = MaterialTheme.typography.bodySmall.copy(shadow = backdropTextShadow()),
                    color = p.backdropTextMuted,
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp),
                )
                Spacer(Modifier.height(18.dp))
            }
        }
    }
}

@Composable
private fun SiteTile(
    site: PopularSite,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val p = LocalKavehPalette.current
    val shape = RoundedCornerShape(22.dp)
    val bg = Color(site.background)
    val fg = Color(site.foreground)
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .clickable { onClick() }
            .padding(vertical = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(shape)
                .background(bg)
                .border(1.dp, fg.copy(alpha = 0.14f), shape),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = site.initial,
                color = fg,
                fontSize = 26.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = kavehFontFamily(),
                textAlign = TextAlign.Center,
                maxLines = 1,
            )
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = site.displayName,
            style = MaterialTheme.typography.labelSmall,
            color = p.text,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )
    }
}
