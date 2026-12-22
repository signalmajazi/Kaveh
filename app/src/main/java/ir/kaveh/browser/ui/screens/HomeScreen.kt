package ir.kaveh.browser.ui.screens

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.SupportAgent
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import ir.kaveh.browser.App
import ir.kaveh.browser.R
import ir.kaveh.browser.browser.TabManager
import ir.kaveh.browser.ui.KavehScreen
import ir.kaveh.browser.ui.NavState
import ir.kaveh.browser.ui.components.IconCircleButton
import ir.kaveh.browser.ui.components.KavehLogo
import ir.kaveh.browser.ui.theme.ChromeLightPalette
import ir.kaveh.browser.ui.theme.LocalKavehPalette
import ir.kaveh.browser.util.JalaliDate
import ir.kaveh.browser.util.Support

/**
 * Chrome-like home screen: a clean white start page with the rounded omnibox, most-visited
 * shortcuts, local suggestions, and a compact tools row. Search engines are only listed in
 * Settings; the ad slot is hidden unless enabled there.
 */
@Composable
fun HomeScreen(nav: NavState, tabs: TabManager) {
    val context = LocalContext.current
    val tor = App.tor
    val dateText = remember { JalaliDate.formatNow() }

    fun openSupport() {
        if (!Support.openEmail(context)) {
            Toast.makeText(
                context,
                "برنامهٔ ایمیل پیدا نشد؛ نشانی پشتیبانی کپی شد: ${Support.EMAIL}",
                Toast.LENGTH_LONG,
            ).show()
        }
    }

    CompositionLocalProvider(LocalKavehPalette provides ChromeLightPalette) {
        val p = LocalKavehPalette.current
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.White),
        ) {
            ChromeStartPage(
                nav = nav,
                onOpenUrl = { url ->
                    tabs.newTab(url)
                    nav.go(KavehScreen.BROWSER)
                },
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding(),
                header = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = dateText,
                            style = MaterialTheme.typography.labelMedium,
                            color = p.textMuted,
                            modifier = Modifier.weight(1f),
                        )
                        if (tor.unlocked) {
                            IconCircleButton(
                                icon = Icons.Outlined.Shield,
                                contentDescription = "فضای تور",
                                size = 40.dp,
                                tint = p.text,
                                onClick = { nav.go(KavehScreen.TOR_SPACE) },
                            )
                            Spacer(Modifier.width(8.dp))
                        }
                        IconCircleButton(
                            icon = Icons.Outlined.SupportAgent,
                            contentDescription = "پشتیبانی",
                            size = 40.dp,
                            tint = p.text,
                            onClick = { openSupport() },
                        )
                        Spacer(Modifier.width(8.dp))
                        IconCircleButton(
                            icon = Icons.Outlined.Settings,
                            contentDescription = "تنظیمات",
                            size = 40.dp,
                            tint = p.text,
                            onClick = { nav.go(KavehScreen.SETTINGS) },
                        )
                    }
                },
            )
        }
    }
}
