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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Backspace
import androidx.compose.material.icons.outlined.Fingerprint
import androidx.compose.material.icons.outlined.Keyboard
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Pin
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.fragment.app.FragmentActivity
import ir.kaveh.browser.App
import ir.kaveh.browser.security.BiometricAuth
import ir.kaveh.browser.security.PinHasher
import ir.kaveh.browser.ui.components.KavehLogo
import ir.kaveh.browser.ui.components.PillButton
import ir.kaveh.browser.ui.i18n.tr
import ir.kaveh.browser.ui.theme.LocalKavehPalette
import ir.kaveh.browser.ui.theme.kavehScreenBackground

/**
 * Full-screen lock. Supports a numeric keypad (classic PIN) and a text password mode that accepts
 * every character — letters, digits, symbols, Persian or Latin — plus an optional fingerprint
 * prompt. Used both as the app launch gate and as an in-place gate for private tabs.
 */
@Composable
fun LockScreen(
    activity: FragmentActivity?,
    onUnlocked: () -> Unit,
    modifier: Modifier = Modifier,
    title: String = tr("کاوه قفل است", "Kaveh is locked"),
    subtitle: String = tr("برای ادامه، رمز یا اثر انگشت را وارد کنید.", "Enter your password or fingerprint to continue."),
    allowBiometric: Boolean = true,
) {
    val p = LocalKavehPalette.current
    val store = App.store
    val context = LocalContext.current
    val canBiometric = remember { BiometricAuth.canAuthenticate(context) }
    val biometricReady = allowBiometric && store.lockEnabled && store.biometricEnabled && canBiometric && activity != null

    var secret by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var autoPrompted by remember { mutableStateOf(false) }
    // Passwords with letters/symbols open in text mode; numeric PINs open with the keypad.
    var textMode by remember { mutableStateOf(store.pinUsesText) }

    fun clearError() {
        if (error != null) error = null
    }

    fun submit() {
        if (secret.length < PinHasher.MIN_LENGTH) {
            error = tr(
                "رمز حداقل ${PinHasher.MIN_LENGTH} کاراکتر است.",
                "The password needs at least ${PinHasher.MIN_LENGTH} characters.",
            )
            return
        }
        if (store.verifyPin(secret)) {
            error = null
            secret = ""
            onUnlocked()
        } else {
            error = tr("رمز نادرست است. دوباره تلاش کنید.", "Wrong password. Try again.")
            secret = ""
        }
    }

    fun promptBiometric() {
        val host = activity ?: return
        if (!biometricReady) {
            error = tr(
                tr("اثر انگشت روی این دستگاه در دسترس نیست؛ از رمز استفاده کنید.", "Fingerprint is not available on this device; use your password."),
                "Fingerprint is not available on this device; use the password.",
            )
            return
        }
        BiometricAuth.authenticate(
            activity = host,
            title = tr("ورود با اثر انگشت", "Fingerprint unlock"),
            subtitle = tr("اثر انگشت خود را روی حسگر قرار دهید", "Place your finger on the sensor"),
            negativeLabel = tr("استفاده از رمز", "Use password"),
            onSuccess = {
                error = null
                onUnlocked()
            },
            onError = { /* user cancelled or failed: keep the password pad ready */ },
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
            .background(kavehScreenBackground(p.bgBase))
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

            if (textMode) {
                OutlinedTextField(
                    value = secret,
                    onValueChange = { next ->
                        if (next.length <= PinHasher.MAX_LENGTH) {
                            secret = next
                            clearError()
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = {
                        Text(
                            text = tr(
                                tr("رمز عبور (حروف، عدد، نماد…)", "Password (letters, digits, symbols…)"),
                                "Password (letters, digits, symbols…)",
                            ),
                            color = p.textMuted,
                        )
                    },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Password,
                        imeAction = ImeAction.Done,
                    ),
                    keyboardActions = KeyboardActions(onDone = { submit() }),
                    shape = RoundedCornerShape(18.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = p.text,
                        unfocusedTextColor = p.text,
                        focusedBorderColor = p.accent,
                        unfocusedBorderColor = p.border,
                        cursorColor = p.accent,
                        focusedContainerColor = p.glass,
                        unfocusedContainerColor = p.glass,
                    ),
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    text = tr(
                        "طول رمز: ${secret.length} از ${PinHasher.MAX_LENGTH}",
                        "Length: ${secret.length} of ${PinHasher.MAX_LENGTH}",
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = p.textMuted,
                )
            } else {
                // PIN dots (up to 8 shown; longer values show the count).
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    repeat(PinHasher.KEYPAD_MAX_LENGTH) { index ->
                        val filled = index < secret.length
                        Box(
                            modifier = Modifier
                                .size(if (filled) 12.dp else 10.dp)
                                .clip(CircleShape)
                                .background(if (filled) p.accent else p.border),
                        )
                    }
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

            if (!textMode) {
                // Keypad: three rows of three keys, then fingerprint / 0 / backspace.
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    listOf(
                        listOf("1", "2", "3"),
                        listOf("4", "5", "6"),
                        listOf("7", "8", "9"),
                    ).forEach { rowKeys ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            rowKeys.forEach { key ->
                                LockKey(
                                    text = key,
                                    modifier = Modifier.weight(1f),
                                    onClick = {
                                        if (secret.length < PinHasher.KEYPAD_MAX_LENGTH) {
                                            secret += key
                                            clearError()
                                        }
                                    },
                                )
                            }
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        if (biometricReady) {
                            LockIconKey(
                                icon = Icons.Outlined.Fingerprint,
                                contentDescription = tr("ورود با اثر انگشت", "Fingerprint unlock"),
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
                                if (secret.length < PinHasher.KEYPAD_MAX_LENGTH) {
                                    secret += "0"
                                    clearError()
                                }
                            },
                        )
                        LockIconKey(
                            icon = Icons.Outlined.Backspace,
                            contentDescription = tr("پاک‌کردن", "Backspace"),
                            modifier = Modifier.weight(1f),
                            onClick = {
                                if (secret.isNotEmpty()) secret = secret.dropLast(1)
                                clearError()
                            },
                        )
                    }
                }
            } else if (biometricReady) {
                LockIconKey(
                    icon = Icons.Outlined.Fingerprint,
                    contentDescription = tr("ورود با اثر انگشت", "Fingerprint unlock"),
                    modifier = Modifier.fillMaxWidth(),
                    tint = p.accent,
                    onClick = { promptBiometric() },
                )
            }

            Spacer(Modifier.height(16.dp))
            PillButton(
                text = tr("باز کردن", "Unlock"),
                enabled = secret.length >= PinHasher.MIN_LENGTH,
                onClick = { submit() },
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .clickable {
                        textMode = !textMode
                        secret = ""
                        clearError()
                    }
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = if (textMode) Icons.Outlined.Pin else Icons.Outlined.Keyboard,
                    contentDescription = null,
                    tint = p.accent,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(Modifier.size(6.dp))
                Text(
                    text = if (textMode) {
                        tr("ورود با صفحه‌کلید عددی", "Use numeric keypad")
                    } else {
                        tr("ورود با رمز متنی (حروف و نمادها)", "Use text password (letters & symbols)")
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = p.accent,
                )
            }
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
                    text = tr(
                        tr("رمز فقط به‌صورت هش‌شده روی همین دستگاه ذخیره می‌شود.", "The password is stored only as a hash on this device."),
                        "The password is stored only as a salted hash on this device.",
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = p.textMuted,
                    textAlign = TextAlign.Center,
                )
            }
            Spacer(Modifier.height(20.dp))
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
