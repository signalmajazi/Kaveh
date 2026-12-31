package ir.kaveh.browser.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.journeyapps.barcodescanner.ScanContract
import com.journeyapps.barcodescanner.ScanOptions
import ir.kaveh.browser.ui.components.PillButton
import ir.kaveh.browser.ui.components.QrImage
import ir.kaveh.browser.ui.i18n.tr
import ir.kaveh.browser.ui.theme.ChromeLightPalette

/**
 * Shows a scannable QR code for any link or proxy config, with copy and share buttons.
 * Works for ordinary web links as well as VLESS/VMess/Trojan/SS share links.
 */
@Composable
fun QrShareDialog(
    title: String,
    payload: String,
    onDismiss: () -> Unit,
    subtitle: String? = null,
) {
    val context = LocalContext.current
    val p = ChromeLightPalette
    ChromeDialogCard(title = title, onDismiss = onDismiss) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = p.textMuted,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(10.dp))
            }
            QrImage(text = payload, size = 220.dp)
            Spacer(Modifier.height(10.dp))
            Text(
                text = payload,
                style = MaterialTheme.typography.labelSmall,
                color = p.textMuted,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(14.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp),
            ) {
                PillButton(
                    text = tr("کپی", "Copy"),
                    onClick = {
                        copyText(context, payload)
                        Toast.makeText(context, tr("کپی شد", "Copied"), Toast.LENGTH_SHORT).show()
                    },
                    modifier = Modifier.weight(1f),
                )
                PillButton(
                    text = tr("هم‌رسانی", "Share"),
                    filled = false,
                    onClick = { shareText(context, payload) },
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

private fun copyText(context: Context, text: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
    clipboard.setPrimaryClip(ClipData.newPlainText("kaveh", text))
}

private fun shareText(context: Context, text: String) {
    val send = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, text)
    }
    runCatching {
        context.startActivity(Intent.createChooser(send, tr("هم‌رسانی لینک", "Share link")))
    }
}

/**
 * Returns a function that opens the camera QR reader and passes the decoded text to [onScan].
 * The scanner activity asks for the camera permission itself.
 */
@Composable
fun rememberQrScanner(onScan: (String) -> Unit): () -> Unit {
    val current = rememberUpdatedState(onScan)
    val launcher = rememberLauncherForActivityResult(ScanContract()) { result ->
        val contents = result.contents?.trim()
        if (!contents.isNullOrEmpty()) current.value(contents)
    }
    return remember(launcher) {
        {
            val options = ScanOptions()
                .setDesiredBarcodeFormats(ScanOptions.QR_CODE)
                .setPrompt(tr("کد QR را داخل کادر بگیر", "Place the QR code inside the frame"))
                .setBeepEnabled(false)
                .setOrientationLocked(false)
            launcher.launch(options)
        }
    }
}