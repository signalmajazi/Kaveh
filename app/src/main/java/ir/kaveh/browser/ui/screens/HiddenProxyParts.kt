package ir.kaveh.browser.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.ContextWrapper
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.Visibility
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import ir.kaveh.browser.proxy.XrayController
import ir.kaveh.browser.security.BiometricAuth
import ir.kaveh.browser.security.PinHasher
import ir.kaveh.browser.ui.components.GlassCard
import ir.kaveh.browser.ui.components.InfoNote
import ir.kaveh.browser.ui.components.KavehTextField
import ir.kaveh.browser.ui.components.PillButton
import ir.kaveh.browser.ui.components.ScreenTopBar
import ir.kaveh.browser.ui.i18n.tr
import ir.kaveh.browser.ui.theme.LocalKavehPalette
import ir.kaveh.browser.util.JalaliDate

private const val HIDDEN_LOCK_PREFS = "kaveh_hidden_lock"

/** Local-only PIN + fingerprint lock for the hidden Xray screen; stored as a salted PBKDF2 hash. */
object HiddenLock {
    private const val KEY_SALT = "salt"
    private const val KEY_HASH = "hash"
    private const val KEY_BIO = "bio"

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(HIDDEN_LOCK_PREFS, Context.MODE_PRIVATE)

    fun isEnabled(context: Context): Boolean = prefs(context).getString(KEY_HASH, "").orEmpty().isNotBlank()

    fun biometricEnabled(context: Context): Boolean = prefs(context).getBoolean(KEY_BIO, false)

    fun enable(context: Context, pin: String): Boolean {
        val salt = PinHasher.generateSalt()
        val hash = PinHasher.hash(pin, salt)
        return prefs(context).edit().putString(KEY_SALT, salt).putString(KEY_HASH, hash).apply {
            if (!biometricEnabled(context)) putBoolean(KEY_BIO, BiometricAuth.canAuthenticate(context))
        }.commit()
    }

    fun setBiometric(context: Context, on: Boolean) {
        prefs(context).edit().putBoolean(KEY_BIO, on && BiometricAuth.canAuthenticate(context)).apply()
    }

    fun verify(context: Context, pin: String): Boolean {
        val p = prefs(context)
        return PinHasher.verify(pin, p.getString(KEY_SALT, "").orEmpty(), p.getString(KEY_HASH, "").orEmpty())
    }

    fun disable(context: Context) {
        prefs(context).edit().clear().apply()
    }
}

fun Context.findFragmentActivity(): FragmentActivity? {
    var c: Context? = this
    while (c is ContextWrapper) {
        if (c is FragmentActivity) return c
        c = c.baseContext
    }
    return null
}

@Composable
internal fun HiddenLockGate(onBack: () -> Unit, onUnlocked: () -> Unit) {
    val context = LocalContext.current
    var pin by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    val bioAvailable = HiddenLock.biometricEnabled(context) && BiometricAuth.canAuthenticate(context)

    fun tryBiometric() {
        val activity = context.findFragmentActivity() ?: return
        BiometricAuth.authenticate(
            activity = activity,
            title = tr("قفل صفحهٔ اتصال", "Connection screen lock"),
            subtitle = tr("برای باز شدن تأیید کنید", "Authenticate to open"),
            negativeLabel = tr("انصراف", "Cancel"),
            onSuccess = onUnlocked,
            onError = { message -> error = message },
        )
    }

    LaunchedEffect(Unit) { if (bioAvailable) tryBiometric() }

    Column(modifier = Modifier.fillMaxSize().statusBarsPadding()) {
        ScreenTopBar(
            title = tr("قفل صفحهٔ اتصال", "Connection screen lock"),
            onBack = onBack,
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
        ) {
            Spacer(Modifier.height(12.dp))
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = tr("برای دیدن سرورها رمز صفحه را وارد کنید.", "Enter the screen password to see your servers."),
                    style = MaterialTheme.typography.bodyMedium,
                    color = LocalKavehPalette.current.text,
                )
                Spacer(Modifier.height(10.dp))
                KavehTextField(
                    value = pin,
                    onValueChange = {
                        pin = it
                        error = null
                    },
                    placeholder = tr("رمز", "Password"),
                    modifier = Modifier.fillMaxWidth(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                )
                error?.let {
                    Spacer(Modifier.height(6.dp))
                    InfoNote(it)
                }
                Spacer(Modifier.height(10.dp))
                PillButton(
                    text = tr("باز کردن", "Unlock"),
                    modifier = Modifier.fillMaxWidth(),
                    onClick = {
                        if (HiddenLock.verify(context, pin)) onUnlocked()
                        else error = tr("رمز درست نیست.", "Wrong password.")
                    },
                )
                if (bioAvailable) {
                    Spacer(Modifier.height(8.dp))
                    PillButton(
                        text = tr("با اثر انگشت", "Use fingerprint"),
                        filled = false,
                        modifier = Modifier.fillMaxWidth(),
                        onClick = { tryBiometric() },
                    )
                }
            }
        }
    }
}

@Composable
internal fun HiddenLockDialog(context: Context, onDismiss: () -> Unit) {
    val p = LocalKavehPalette.current
    val enabled = HiddenLock.isEnabled(context)
    var pinA by remember { mutableStateOf("") }
    var pinB by remember { mutableStateOf("") }
    var bio by remember { mutableStateOf(HiddenLock.biometricEnabled(context)) }
    var error by remember { mutableStateOf<String?>(null) }
    val bioAvailable = BiometricAuth.canAuthenticate(context)
    val keyboard = KeyboardOptions(keyboardType = KeyboardType.Password)

    ChromeDialogCard(
        title = if (enabled) tr("قفل صفحهٔ اتصال", "Connection screen lock") else tr("قفل صفحهٔ اتصال", "Connection screen lock"),
        onDismiss = onDismiss,
    ) {
        if (enabled) {
            Text(
                text = tr("قفل فعال است. رمز جدید را وارد کنید تا عوض شود، یا قفل را بردارید.", "The lock is on. Enter a new password to change it, or turn the lock off."),
                style = MaterialTheme.typography.bodySmall,
                color = p.textMuted,
            )
            Spacer(Modifier.height(10.dp))
        }
        Text(
            text = tr("رمز (حداقل ۴ نویسه)", "Password (at least 4 characters)"),
            style = MaterialTheme.typography.bodyMedium,
            color = p.text,
        )
        Spacer(Modifier.height(6.dp))
        KavehTextField(
            value = pinA,
            onValueChange = {
                pinA = it
                error = null
            },
            placeholder = tr("رمز", "Password"),
            modifier = Modifier.fillMaxWidth(),
            keyboardOptions = keyboard,
        )
        Spacer(Modifier.height(6.dp))
        KavehTextField(
            value = pinB,
            onValueChange = {
                pinB = it
                error = null
            },
            placeholder = tr("تکرار رمز", "Repeat password"),
            modifier = Modifier.fillMaxWidth(),
            keyboardOptions = keyboard,
        )
        if (bioAvailable) {
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = tr("باز شدن با اثر انگشت", "Open with fingerprint"),
                    style = MaterialTheme.typography.bodyMedium,
                    color = p.text,
                    modifier = Modifier.weight(1f),
                )
                androidx.compose.material3.Switch(checked = bio, onCheckedChange = { bio = it })
            }
        }
        error?.let {
            Spacer(Modifier.height(6.dp))
            InfoNote(it)
        }
        Spacer(Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            PillButton(
                text = if (enabled) tr("تغییر رمز", "Change password") else tr("فعال‌کردن قفل", "Turn lock on"),
                modifier = Modifier.weight(1f),
                onClick = {
                    if (pinA.length < 4) {
                        error = tr("رمز باید حداقل ۴ نویسه باشد.", "Password must be at least 4 characters.")
                    } else if (pinA != pinB) {
                        error = tr("رمز و تکرارش یکی نیستند.", "Passwords do not match.")
                    } else {
                        HiddenLock.enable(context, pinA)
                        HiddenLock.setBiometric(context, bio)
                        onDismiss()
                    }
                },
            )
            if (enabled) {
                PillButton(
                    text = tr("برداشتن قفل", "Turn lock off"),
                    filled = false,
                    modifier = Modifier.weight(1f),
                    onClick = {
                        HiddenLock.disable(context)
                        onDismiss()
                    },
                )
            } else {
                PillButton(
                    text = tr("انصراف", "Cancel"),
                    filled = false,
                    modifier = Modifier.weight(1f),
                    onClick = onDismiss,
                )
            }
        }
    }
}

@Composable
internal fun StatusCard(
    now: Long,
    onConnect: () -> Unit,
    onDisconnect: () -> Unit,
    onSpeed: () -> Unit,
    onLeak: () -> Unit,
) {
    val p = LocalKavehPalette.current
    val controller = XrayController
    val connected = controller.status == XrayController.Status.CONNECTED
    val connecting = controller.status == XrayController.Status.CONNECTING
    val failed = controller.status == XrayController.Status.FAILED

    GlassCard(modifier = Modifier.fillMaxWidth(), strong = true, contentPadding = PaddingValues(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(12.dp)
                    .then(
                        if (connected) Modifier.padding(0.dp) else Modifier.padding(0.dp),
                    ),
            ) {
                androidx.compose.foundation.Canvas(modifier = Modifier.fillMaxSize()) {
                    drawCircle(
                        color = when {
                            connected -> p.success
                            connecting -> p.warning
                            failed -> p.danger
                            else -> p.textMuted
                        },
                    )
                }
            }
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = when {
                        connected -> tr("متصل", "Connected")
                        connecting -> tr("در حال اتصال…", "Connecting…")
                        failed -> tr("اتصال ناموفق", "Connection failed")
                        else -> tr("قطع", "Disconnected")
                    },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = p.text,
                )
                controller.selected()?.let { server ->
                    Text(
                        text = server.displayName(),
                        style = MaterialTheme.typography.bodySmall,
                        color = p.textMuted,
                        maxLines = 1,
                    )
                }
            }
            if (connected) {
                Text(
                    text = durationText(now, controller.connectedAt),
                    style = MaterialTheme.typography.labelMedium,
                    color = p.textMuted,
                )
            }
        }
        if (connected) {
            Spacer(Modifier.height(8.dp))
            Text(
                text = tr(
                    "سرعت: ${"%.1f".format(controller.speedMbps)} مگابیت/ثانیه",
                    "Speed: ${"%.1f".format(controller.speedMbps)} Mbps",
                ),
                style = MaterialTheme.typography.bodySmall,
                color = p.textMuted,
            )
        }
        if (failed && controller.lastError.isNotBlank()) {
            Spacer(Modifier.height(8.dp))
            val reason = when (controller.lastError) {
                "ping_failed" -> tr(
                    "هسته بالا آمد ولی سرور پاسخ نداد. سرور یا شبکهٔ آن را بررسی کنید.",
                    "The core started but the server did not answer. Check the server and its network.",
                )
                "core_start" -> tr(
                    "هستهٔ اتصال بالا نیامد. یک بار دیگر تلاش کنید.",
                    "The connection core did not start. Try again.",
                )
                "no_port" -> tr(
                    "پورت محلی خالی پیدا نشد. برنامه را ببندید و دوباره باز کنید.",
                    "No free local port was found. Close the app and open it again.",
                )
                "all_failed" -> tr(
                    "هیچ‌کدام از سرورها پاسخ ندادند.",
                    "None of the servers answered.",
                )
                else -> tr(
                    "اتصال برقرار نشد (کد: ${controller.lastError}). سرور یا تنظیمات آن را بررسی کنید.",
                    "Could not connect (code: ${controller.lastError}). Check the server and its settings.",
                )
            }
            InfoNote(
                text = reason,
                tint = p.danger,
            )
        }
        Spacer(Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (connected || connecting) {
                PillButton(
                    text = tr("قطع", "Disconnect"),
                    modifier = Modifier.weight(1f),
                    onClick = onDisconnect,
                )
            } else {
                PillButton(
                    text = tr("اتصال", "Connect"),
                    modifier = Modifier.weight(1f),
                    enabled = controller.servers.isNotEmpty(),
                    onClick = onConnect,
                )
            }
            PillButton(
                text = tr("تست سرعت", "Speed test"),
                filled = false,
                enabled = connected,
                modifier = Modifier.weight(1f),
                onClick = onSpeed,
            )
        }
        if (connected) {
            Spacer(Modifier.height(8.dp))
            PillButton(
                text = tr("تست نشت", "Leak test"),
                filled = false,
                icon = Icons.Outlined.Visibility,
                onClick = onLeak,
            )
        }
    }
}

private fun durationText(now: Long, since: Long): String {
    if (since <= 0) return ""
    val total = ((now - since) / 1000).coerceAtLeast(0)
    val h = total / 3600
    val m = (total % 3600) / 60
    val s = total % 60
    return if (h > 0) "$h:$m:${s.toString().padStart(2, '0')}" else "$m:${s.toString().padStart(2, '0')}"
}