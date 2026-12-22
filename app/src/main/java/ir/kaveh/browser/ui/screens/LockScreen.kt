package ir.kaveh.browser.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Backspace
import androidx.compose.material.icons.outlined.Fingerprint
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.fragment.app.FragmentActivity
import ir.kaveh.browser.App
import ir.kaveh.browser.security.BiometricAuth
import ir.kaveh.browser.security.PinHasher
import ir.kaveh.browser.ui.components.KavehLogo
import ir.kaveh.browser.ui.components.PillButton
import ir.kaveh.browser.ui.theme.ChromeLightPalette
import ir.kaveh.browser.ui.theme.LocalKavehPalette
import androidx.compose.runtime.CompositionLocalProvider

/**
 * Full-screen lock with a numeric PIN keypad and optional fingerprint prompt. Used both as the
 * app launch gate and as an in-place gate for private tabs.
 */
@Composable
fun LockScreen(
    activity: FragmentActivity?,
    onUnlocked: () -> Unit,
    modifier: Modifier = Modifier,
    title: String = "کاوه قفل است",
    subtitle: String = "برای ادامه، رمز یا اثر انگشت را وارد کنید.",
    allowBiometric: Boolean = true,
) {
    CompositionLocalProvider(LocalKavehPalette provides ChromeLightPalette) {
        val p = LocalKavehPalette.current
        val store = App.store
        val context = LocalContext.current
        val canBiometric = remember { BiometricAuth.canAuthenticate(context) }
        val biometricReady = allowBiometric && store.lockEnabled && store.biometricEnabled && canBiometric && activity != null

        var pin by remember { mutableStateOf("") }
        var error by remember { mutableStateOf<String?>(null) }
        var autoPrompted by remember { mutableStateOf(false) }

        fun submitPin() {
            if (pin.length < PinHasher.MIN_LENGTH) {
                error = "رمز حداقل ${PinHasher.MIN_LENGTH} رقم است."
                return
            }
            if (store.verifyPin(pin)) {
                error = null
                pin = ""
                onUnlocked()
            } else {
                error = "رمز نادرست است. دوباره تلاش کنید."
                pin = ""
            }
        }

        fun promptBiometric() {
            val host = activity ?: return
            if (!biometricReady) {
                error = "اثر انگشت روی این دستگاه در دسترس نیست؛ از رمز استفاده کنید."
                return
            }
            BiometricAuth.authenticate(
                activity = host,
                title = "ورود با اثر انگشت",
                subtitle = "اثر انگشت خود را روی حسگر قرار دهید",
                negativeLabel = "استفاده از رمز",
                onSuccess = {
                    error = null
                    onUnlocked()
                },
                onError = { /* user cancelled or failed: keep the PIN keypad ready */ },
            )
        }

        LaunchedEffect(biometricReady) {
            if (biometricReady && !autoPrompted) {
                autoPrompted = true
                promptBiometric()
            }
        }

        Box(
            modifier = modifier
                .fillMaxSize()
                .background(ChromeLightPalette.bgBase)
                .statusBarsPadding()
                .navigationBarsPadding()
                .clickable(enabled = false) {},
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Spacer(Modifier.height(36.dp))
                KavehLogo(56.dp)
                Spacer(Modifier.height(14.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = p.text,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = p.textMuted,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(20.dp))

                // PIN dots
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    repeat(PinHasher.MAX_LENGTH) { index ->
                        val filled = index < pin.length
                        Box(
                            modifier = Modifier
                                .size(if (filled) 12.dp else 10.dp)
                                .clip(CircleShape)
                                .background(if (filled) p.accent else p.border),
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    text = error ?: " ",
                    style = MaterialTheme.typography.bodySmall,
                    color = if (error != null) p.danger else p.textMuted,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.height(20.dp),
                )
                Spacer(Modifier.height(4.dp))

                // Keypad
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    listOf("1", "2", "3").forEach { rowKeys ->
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            rowKeys.map { it.toString() }.forEach { key ->
                                LockKey(
                                    text = key,
                                    modifier = Modifier.weight(1f),
                                    onClick = {
                                        if (pin.length < PinHasher.MAX_LENGTH) {
                                            pin += key
                                            error = null
                                        }
                                    },
                                )
                            }
                        }
                    }
                    listOf("4", "5", "6").forEach { rowKeys ->
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            rowKeys.map { it.toString() }.forEach { key ->
                                LockKey(
                                    text = key,
                                    modifier = Modifier.weight(1f),
                                    onClick = {
                                        if (pin.length < PinHasher.MAX_LENGTH) {
                                            pin += key
                                            error = null
                                        }
                                    },
                                )
                            }
                        }
                    }
                    listOf("7", "8", "9").forEach { rowKeys ->
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            rowKeys.map { it.toString() }.forEach { key ->
                                LockKey(
                                    text = key,
                                    modifier = Modifier.weight(1f),
                                    onClick = {
                                        if (pin.length < PinHasher.MAX_LENGTH) {
                                            pin += key
                                            error = null
                                        }
                                    },
                                )
                            }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        if (biometricReady) {
                            LockIconKey(
                                icon = Icons.Outlined.Fingerprint,
                                contentDescription = "ورود با اثر انگشت",
                                modifier = Modifier.weight(1f),
                                tint = p.accent,
                                onClick = { promptBiometric() },
                            )
                        } else {
                            Spacer(Modifier.weight(1f))
                        }
                        LockKey(
                            text = "0",
                            modifier = Modifier.weight(1f),
                            onClick = {
                                if (pin.length < PinHasher.MAX_LENGTH) {
                                    pin += "0"
                                    error = null
                                }
                            },
                        )
                        LockIconKey(
                            icon = Icons.Outlined.Backspace,
                            contentDescription = "پاک‌کردن",
                            modifier = Modifier.weight(1f),
                            onClick = {
                                if (pin.isNotEmpty()) pin = pin.dropLast(1)
                                error = null
                            },
                        )
                    }
                }

                Spacer(Modifier.height(16.dp))
                PillButton(
                    text = "باز کردن",
                    enabled = pin.length >= PinHasher.MIN_LENGTH,
                    onClick = { submitPin() },
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Outlined.Lock,
                        contentDescription = null,
                        tint = p.textMuted,
                        modifier = Modifier.size(14.dp),
                    )
                    Spacer(Modifier.size(6.dp))
                    Text(
                        text = "رمز فقط به‌صورت هش‌شده روی همین دستگاه ذخیره می‌شود.",
                        style = MaterialTheme.typography.labelSmall,
                        color = p.textMuted,
                        textAlign = TextAlign.Center,
                    )
                }
                Spacer(Modifier.height(20.dp))
            }
        }
    }
}

@Composable
private fun LockKey(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val p = LocalKavehPalette.current
    Box(
        modifier = modifier
            .height(60.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(p.glass)
            .clickable { onClick() },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            fontSize = 24.sp,
            fontWeight = FontWeight.Medium,
            color = p.text,
        )
    }
}

@Composable
private fun LockIconKey(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: androidx.compose.ui.graphics.Color? = null,
) {
    val p = LocalKavehPalette.current
    Box(
        modifier = modifier
            .height(60.dp)
            .clip(RoundedCornerShape(18.dp))
            .clickable { onClick() },
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint ?: p.text,
            modifier = Modifier.size(26.dp),
        )
    }
}
