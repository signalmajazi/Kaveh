package ir.kaveh.browser.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import ir.kaveh.browser.ui.i18n.tr
import ir.kaveh.browser.App
import ir.kaveh.browser.billing.Feature
import ir.kaveh.browser.ui.KavehScreen
import ir.kaveh.browser.ui.NavState
import ir.kaveh.browser.ui.components.GlassCard
import ir.kaveh.browser.ui.components.IconCircleButton
import ir.kaveh.browser.ui.components.InfoNote
import ir.kaveh.browser.ui.components.KavehTextField
import ir.kaveh.browser.ui.components.PillButton
import ir.kaveh.browser.ui.components.ScreenTopBar
import ir.kaveh.browser.ui.components.SectionTitle
import ir.kaveh.browser.ui.components.SwitchRow
import ir.kaveh.browser.ui.theme.LocalKavehPalette

@Composable
fun ParentalScreen(nav: NavState) {
    val p = LocalKavehPalette.current
    val parental = App.parental
    val unlocked = App.entitlement.has(Feature.PARENTAL)

    var pinInput by remember { mutableStateOf("") }
    var verified by remember { mutableStateOf(parental.pinHash.isBlank()) }
    var ruleInput by remember { mutableStateOf("") }
    var newPin by remember { mutableStateOf("") }
    var pinMessage by remember { mutableStateOf<String?>(null) }
    var error by remember { mutableStateOf<String?>(null) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            ScreenTopBar(
                title = tr("کنترل والدین", "Parental controls"),
                subtitle = if (parental.isActive) tr("فیلتر فعال است", "Filter is active") else tr("فیلتر غیرفعال است", "Filter is off"),
                onBack = { nav.back() },
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
            ) {
                if (!unlocked) {
                    GlassCard(modifier = Modifier.fillMaxWidth(), strong = true) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            androidx.compose.material3.Icon(
                                imageVector = Icons.Outlined.Lock,
                                contentDescription = null,
                                tint = p.accent,
                                modifier = Modifier.padding(end = 10.dp),
                            )
                            Column {
                                Text(
                                    text = tr("ویژهٔ پلن کاوه خانواده", "Exclusive to the Kaveh Family plan"),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = p.text,
                                )
                                Text(
                                    text = tr("پلن فعلی: ${App.entitlement.effectivePlan.title}", "Current plan: ${App.entitlement.effectivePlan.title}"),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = p.textMuted,
                                )
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = tr("کنترل والدین با فیلتر نشانی‌ها و قفل PIN روی پلن خانواده فعال می‌شود. ", "Parental controls with address filtering and PIN lock are enabled on the Family plan. ") +
                                tr("فیلتر برای تب جدید، نشانی تایپ‌شده و لینک‌های داخل صفحه اعمال می‌شود.", "The filter applies to new tabs, typed addresses and links inside pages."),
                            style = MaterialTheme.typography.bodySmall,
                            color = p.textMuted,
                        )
                        Spacer(Modifier.height(12.dp))
                        PillButton(
                            text = tr("مشاهدهٔ پلن‌ها", "View plans"),
                            onClick = { nav.go(KavehScreen.SUBSCRIPTION) },
                        )
                    }
                    Spacer(Modifier.height(20.dp))
                    return@Column
                }

                if (!verified) {
                    GlassCard(modifier = Modifier.fillMaxWidth(), strong = true) {
                        Text(
                            text = tr("ورود با PIN", "Enter PIN"),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = p.text,
                        )
                        Spacer(Modifier.height(8.dp))
                        KavehTextField(
                            value = pinInput,
                            onValueChange = { pinInput = it },
                            placeholder = tr("PIN والدین", "Parental PIN"),
                            modifier = Modifier.fillMaxWidth(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        )
                        Spacer(Modifier.height(10.dp))
                        error?.let {
                            Text(
                                text = it,
                                style = MaterialTheme.typography.bodySmall,
                                color = p.warning,
                            )
                            Spacer(Modifier.height(8.dp))
                        }
                        PillButton(
                            text = tr("باز کردن", "Open"),
                            icon = Icons.Outlined.Shield,
                            onClick = {
                                if (parental.verifyPin(pinInput)) {
                                    verified = true
                                    error = null
                                    pinInput = ""
                                } else {
                                    error = tr("PIN درست نیست.", "Wrong PIN.")
                                }
                            },
                        )
                    }
                    Spacer(Modifier.height(20.dp))
                    return@Column
                }

                InfoNote(
                    text = tr("فیلتر فقط وقتی فعال است که پلن خانواده معتبر باشد. قوانین شامل دامنه ", "Filtering is active only with a valid Family plan. Rules include domains ") +
                        tr("(مثل example.com) و کلیدواژه در نشانی هستند.", "(e.g. example.com) and keywords in the address."),
                )
                Spacer(Modifier.height(10.dp))

                GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(14.dp)) {
                    SwitchRow(
                        title = tr("فیلتر محتوا", "Content filter"),
                        subtitle = tr("مسدودکردن نشانی‌های فهرست‌شده در همهٔ تب‌ها", "Block listed addresses in all tabs"),
                        checked = parental.enabled,
                        onCheckedChange = { parental.updateEnabled(it) },
                    )
                }

                SectionTitle(text = tr("افزودن مورد مسدود", "Add blocked item"))
                GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(12.dp)) {
                    KavehTextField(
                        value = ruleInput,
                        onValueChange = { ruleInput = it },
                        placeholder = tr("دامنه یا کلیدواژه (مثلاً example.com)", "Domain or keyword (e.g. example.com)"),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(8.dp))
                    PillButton(
                        text = tr("افزودن", "Add"),
                        icon = Icons.Outlined.Add,
                        onClick = {
                            if (ruleInput.isNotBlank()) {
                                parental.addRule(ruleInput)
                                ruleInput = ""
                            }
                        },
                    )
                }

                SectionTitle(text = tr("فهرست مسدودها (${parental.rules.size})", "Blocked list (${parental.rules.size})"))
                if (parental.rules.isEmpty()) {
                    InfoNote(text = tr("هنوز موردی اضافه نشده است؛ هر دامنه یا کلیدواژه‌ای که می‌خواهید مسدود کنید اضافه کنید.", "No items added yet; add any domain or keyword you want to block."))
                } else {
                    GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(6.dp)) {
                        parental.rules.forEach { rule ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = rule,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = p.text,
                                    modifier = Modifier.weight(1f),
                                )
                                IconCircleButton(
                                    icon = Icons.Outlined.Close,
                                    contentDescription = tr("حذف $rule", "Remove $rule"),
                                    size = 34.dp,
                                    tint = p.danger,
                                    onClick = { parental.removeRule(rule) },
                                )
                            }
                        }
                    }
                }

                SectionTitle(text = tr("PIN والدین", "Parental PIN"))
                GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(12.dp)) {
                    Text(
                        text = if (parental.pinHash.isBlank()) tr("PIN تنظیم نشده است.", "No PIN is set.")
                        else tr("PIN فعال است؛ برای تغییر، PIN جدید وارد کنید.", "PIN is active; enter a new PIN to change it."),
                        style = MaterialTheme.typography.bodySmall,
                        color = p.textMuted,
                    )
                    Spacer(Modifier.height(8.dp))
                    KavehTextField(
                        value = newPin,
                        onValueChange = { newPin = it },
                        placeholder = tr("PIN جدید (خالی = حذف PIN)", "New PIN (blank = remove PIN)"),
                        modifier = Modifier.fillMaxWidth(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        PillButton(
                            text = tr("ذخیرهٔ PIN", "Save PIN"),
                            onClick = {
                                parental.setPin(newPin)
                                newPin = ""
                                pinMessage = if (parental.pinHash.isBlank()) tr("PIN حذف شد.", "PIN removed.") else tr("PIN ذخیره شد.", "PIN saved.")
                            },
                        )
                        if (pinMessage != null) {
                            Text(
                                text = pinMessage ?: "",
                                style = MaterialTheme.typography.bodySmall,
                                color = p.accent,
                                modifier = Modifier.align(Alignment.CenterVertically),
                            )
                        }
                    }
                }

                Spacer(Modifier.height(24.dp))
            }
        }
    }
}
