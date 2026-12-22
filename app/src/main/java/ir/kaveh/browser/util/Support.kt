package ir.kaveh.browser.util

import ir.kaveh.browser.ui.i18n.tr
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri

/** Support contact used across the app (Settings, browser menu, home header). */
object Support {

    const val EMAIL = "mihanp20@gmail.com"
    val SUBJECT: String get() = tr("پشتیبانی مرورگر کاوه", "Kaveh Browser support")

    /**
     * Opens the user's mail app addressed to [EMAIL]. If no mail app is available the address is
     * copied to the clipboard instead so the user never hits a dead end.
     *
     * @return true when an email app was opened, false when the address was copied.
     */
    fun openEmail(context: Context): Boolean {
        val mailto = Uri.parse("mailto:$EMAIL")
        val intent = Intent(Intent.ACTION_SENDTO, mailto).apply {
            putExtra(Intent.EXTRA_SUBJECT, SUBJECT)
            putExtra(Intent.EXTRA_TEXT, tr("\n\n— ارسال‌شده از مرورگر کاوه", "\n\n— Sent from Kaveh Browser"))
        }
        val opened = runCatching { context.startActivity(intent) }.isSuccess
        if (opened) return true
        runCatching {
            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
            clipboard?.setPrimaryClip(ClipData.newPlainText(tr("ایمیل پشتیبانی کاوه", "Kaveh support email"), EMAIL))
        }
        return false
    }

    /** Copies [EMAIL] to the clipboard; returns true on success. */
    fun copyEmail(context: Context): Boolean = runCatching {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
            ?: return false
        clipboard.setPrimaryClip(ClipData.newPlainText(tr("ایمیل پشتیبانی کاوه", "Kaveh support email"), EMAIL))
        true
    }.getOrDefault(false)
}
