package ir.kaveh.browser.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.ChevronLeft
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import android.widget.Toast
import ir.kaveh.browser.App
import ir.kaveh.browser.R
import ir.kaveh.browser.data.SavedTab
import ir.kaveh.browser.ui.i18n.tr
import ir.kaveh.browser.browser.BrowserTab
import ir.kaveh.browser.browser.TabGroup
import ir.kaveh.browser.browser.TabManager
import ir.kaveh.browser.browser.UrlUtils
import ir.kaveh.browser.ui.components.KavehTextField
import ir.kaveh.browser.ui.components.PillButton
import ir.kaveh.browser.ui.theme.ChromeLightPalette
import ir.kaveh.browser.ui.theme.LocalKavehPalette
import ir.kaveh.browser.util.JalaliDate

/** Chrome tab-group colours (blue, red, green, orange, purple, teal, pink, yellow). */
val TabGroupColors: List<Color> = listOf(
    Color(0xFF0D8A7A),
    Color(0xFFD93025),
    Color(0xFF188038),
    Color(0xFFE37400),
    Color(0xFF9334E6),
    Color(0xFF12A4AF),
    Color(0xFFE91E63),
    Color(0xFFF9AB00),
)

fun groupColor(index: Int): Color = TabGroupColors[((index % TabGroupColors.size) + TabGroupColors.size) % TabGroupColors.size]

@Composable
fun ChromeDialogCard(
    title: String,
    onDismiss: () -> Unit,
    content: @Composable () -> Unit,
) {
    val p = ChromeLightPalette
    Dialog(onDismissRequest = onDismiss) {
        val shape = RoundedCornerShape(26.dp)
        // The card surface is always white, so its content is forced onto the light palette —
        // otherwise dark themes would paint near-white text on white.
        CompositionLocalProvider(LocalKavehPalette provides ChromeLightPalette) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(Color.White)
                .border(1.dp, Color(0xFFDCE6E1), shape)
                .padding(18.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = p.text,
                    modifier = Modifier.weight(1f),
                )
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFEDF4F1))
                        .clickable { onDismiss() },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = tr("بستن", "Close"),
                        tint = p.textMuted,
                        modifier = Modifier.size(17.dp),
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            content()
        }
        }
    }
}

@Composable
private fun ColorPickerRow(
    selected: Int,
    onSelect: (Int) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TabGroupColors.forEachIndexed { index, color ->
            val active = index == selected
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(color)
                    .then(
                        if (active) {
                            Modifier.border(2.dp, Color.White, CircleShape)
                        } else {
                            Modifier
                        },
                    )
                    .clickable { onSelect(index) },
                contentAlignment = Alignment.Center,
            ) {
                if (active) {
                    Icon(
                        imageVector = Icons.Outlined.Check,
                        contentDescription = tr("انتخاب‌شده", "Selected"),
                        tint = Color.White,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
        }
    }
}

/** Lets the user put a tab into an existing group or create a new named/colored group. */
@Composable
fun GroupPickerDialog(
    tabId: String,
    tabs: TabManager,
    onDismiss: () -> Unit,
) {
    val p = LocalKavehPalette.current
    val tab = tabs.tabs.firstOrNull { it.id == tabId }
    var name by remember { mutableStateOf("") }
    var colorIndex by remember { mutableStateOf(0) }
    var error by remember { mutableStateOf<String?>(null) }

    ChromeDialogCard(title = tr("افزودن به گروه", "Add to group"), onDismiss = onDismiss) {
        if (tab == null) return@ChromeDialogCard
        if (tabs.groups.isNotEmpty()) {
            Text(
                text = tr("گروه‌های موجود", "Existing groups"),
                style = MaterialTheme.typography.labelMedium,
                color = p.textMuted,
                modifier = Modifier.padding(bottom = 6.dp),
            )
            Column(modifier = Modifier.heightIn(max = 180.dp).verticalScroll(rememberScrollState())) {
                tabs.groups.toList().forEach { group ->
                    val selected = tab.groupId == group.id
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable {
                                tabs.addTabToGroup(tab.id, group.id)
                                onDismiss()
                            }
                            .padding(vertical = 8.dp, horizontal = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(22.dp)
                                .clip(RoundedCornerShape(7.dp))
                                .background(groupColor(group.colorIndex)),
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = group.name,
                            style = MaterialTheme.typography.bodyMedium,
                            color = p.text,
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = tr(
                                "${JalaliDate.toPersianDigits(tabs.tabsInGroup(group.id).size.toString())} تب",
                                "${tabs.tabsInGroup(group.id).size} tabs",
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = p.textMuted,
                        )
                        if (selected) {
                            Spacer(Modifier.width(8.dp))
                            Icon(
                                imageVector = Icons.Outlined.Check,
                                contentDescription = tr("گروه فعلی", "Current group"),
                                tint = p.accent,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
        }
        Text(
            text = tr("گروه جدید", "New group"),
            style = MaterialTheme.typography.labelMedium,
            color = p.textMuted,
            modifier = Modifier.padding(bottom = 6.dp),
        )
        KavehTextField(
            value = name,
            onValueChange = {
                name = it
                error = null
            },
            placeholder = tr("نام گروه (مثلاً خرید)", "Group name (e.g. Shopping)"),
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(10.dp))
        ColorPickerRow(selected = colorIndex, onSelect = { colorIndex = it })
        val message = error
        if (message != null) {
            Spacer(Modifier.height(6.dp))
            Text(text = message, style = MaterialTheme.typography.bodySmall, color = p.danger)
        }
        Spacer(Modifier.height(14.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            PillButton(
                text = tr("ساخت گروه", "Create group"),
                modifier = Modifier.weight(1f),
                onClick = {
                    val group = tabs.createGroup(name, colorIndex, listOf(tab.id))
                    tabs.setGroupCollapsed(group.id, false)
                    onDismiss()
                },
            )
            if (tab.groupId != null) {
                PillButton(
                    text = tr("حذف از گروه", "Remove from group"),
                    filled = false,
                    modifier = Modifier.weight(1f),
                    onClick = {
                        tabs.removeTabFromGroup(tab.id)
                        onDismiss()
                    },
                )
            }
        }
    }
}

/** Rename/recolor a group, add a tab to it, dissolve it, or close all its tabs. */
@Composable
fun GroupOptionsDialog(
    groupId: String,
    tabs: TabManager,
    onOpenNewTabInGroup: () -> Unit,
    onDismiss: () -> Unit,
) {
    val p = LocalKavehPalette.current
    val group: TabGroup = tabs.groups.firstOrNull { it.id == groupId } ?: return
    var name by remember(group.id) { mutableStateOf(group.name) }
    var colorIndex by remember(group.id) { mutableStateOf(group.colorIndex) }

    val context = LocalContext.current
    ChromeDialogCard(title = tr("گروهٔ «${group.name}»", "Group \"${group.name}\""), onDismiss = onDismiss) {
        KavehTextField(
            value = name,
            onValueChange = { name = it },
            placeholder = tr("نام گروه", "Group name"),
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(10.dp))
        ColorPickerRow(selected = colorIndex, onSelect = { colorIndex = it })
        Spacer(Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            PillButton(
                text = tr("ذخیره", "Save"),
                modifier = Modifier.weight(1f),
                enabled = name.isNotBlank(),
                onClick = {
                    tabs.renameGroup(groupId, name)
                    tabs.setGroupColor(groupId, colorIndex)
                    onDismiss()
                },
            )
            PillButton(
                text = tr("تب جدید در گروه", "New tab in group"),
                filled = false,
                modifier = Modifier.weight(1f),
                onClick = {
                    tabs.newTab(groupId = groupId)
                    onDismiss()
                    onOpenNewTabInGroup()
                },
            )
        }
        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            PillButton(
                text = tr("حذف گروه‌بندی", "Ungroup"),
                filled = false,
                modifier = Modifier.weight(1f),
                onClick = {
                    tabs.ungroup(groupId)
                    onDismiss()
                },
            )
            PillButton(
                text = tr("بستن گروه", "Close group"),
                filled = false,
                modifier = Modifier.weight(1f),
                accentOverride = p.danger,
                onClick = {
                    tabs.closeGroup(groupId)
                    onDismiss()
                },
            )
        }
        Spacer(Modifier.height(10.dp))
        PillButton(
            text = tr("ذخیرهٔ گروه در کارگاه تب‌ها", "Save group to the tab workshop"),
            filled = false,
            modifier = Modifier.fillMaxWidth(),
            onClick = {
                val saved = tabs.tabsInGroup(groupId).filter { it.url.isNotBlank() }
                if (saved.isEmpty()) {
                    Toast.makeText(
                        context,
                        tr("این گروه تبی برای ذخیره ندارد.", "This group has no tabs to save."),
                        Toast.LENGTH_SHORT,
                    ).show()
                } else {
                    App.store.addSavedGroup(
                        name = group.name,
                        colorIndex = group.colorIndex,
                        tabs = saved.map { SavedTab(it.title, it.url) },
                    )
                    Toast.makeText(
                        context,
                        tr("گروه در کارگاه تب‌ها ذخیره شد.", "Group saved to the tab workshop."),
                        Toast.LENGTH_SHORT,
                    ).show()
                }
                onDismiss()
            },
        )
        Spacer(Modifier.height(10.dp))
        val mergeTargets = tabs.groups.toList().filter { it.id != groupId }
        if (mergeTargets.isNotEmpty()) {
            Text(
                text = tr("ادغام در گروه دیگر", "Merge into another group"),
                style = MaterialTheme.typography.labelMedium,
                color = p.textMuted,
                modifier = Modifier.padding(bottom = 4.dp),
            )
            Column(modifier = Modifier.heightIn(max = 150.dp).verticalScroll(rememberScrollState())) {
                mergeTargets.forEach { target ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable {
                                val sourceName = group.name
                                if (tabs.mergeGroups(groupId, target.id)) {
                                    Toast.makeText(
                                        context,
                                        tr(
                                            "گروه «$sourceName» با «${target.name}» ادغام شد.",
                                            "Group \"$sourceName\" was merged into \"${target.name}\".",
                                        ),
                                        Toast.LENGTH_SHORT,
                                    ).show()
                                }
                                onDismiss()
                            }
                            .padding(vertical = 8.dp, horizontal = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(20.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(groupColor(target.colorIndex)),
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = target.name,
                            style = MaterialTheme.typography.bodyMedium,
                            color = p.text,
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = tr(
                                "${tabs.tabsInGroup(target.id).size} تب · ادغام",
                                "${tabs.tabsInGroup(target.id).size} tabs · Merge",
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = p.accent,
                        )
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
        }
        Text(
            text = tr(
                "با حذف گروه‌بندی، تب‌ها باز می‌مانند و از گروه خارج می‌شوند. «بستن گروه» همهٔ تب‌های داخل گروه را می‌بندد.",
                "Ungrouping keeps the tabs open and removes them from the group. \"Close group\" " +
                    "closes every tab inside the group.",
            ),
            style = MaterialTheme.typography.bodySmall,
            color = p.textMuted,
        )
    }
}

/** Chooses the parent tab for a nested tab (or makes it a top-level tab). */
@Composable
fun ParentPickerDialog(
    tabId: String,
    tabs: TabManager,
    onDismiss: () -> Unit,
) {
    val p = LocalKavehPalette.current
    val tab = tabs.tabs.firstOrNull { it.id == tabId } ?: return

    fun descendantsOf(rootId: String): Set<String> {
        val out = mutableSetOf<String>()
        var changed = true
        while (changed) {
            changed = false
            tabs.tabs.forEach { t ->
                val parent = t.parentId ?: return@forEach
                if ((parent == rootId || parent in out) && out.add(t.id)) changed = true
            }
        }
        return out
    }

    ChromeDialogCard(title = tr("انتخاب تب والد", "Choose parent tab"), onDismiss = onDismiss) {
        Text(
            text = tr(
                "تب‌های تودرتو زیر تب والد و با کمی تورفتگی نمایش داده می‌شوند.",
                "Nested tabs appear under their parent tab with a small indent.",
            ),
            style = MaterialTheme.typography.bodySmall,
            color = p.textMuted,
            modifier = Modifier.padding(bottom = 8.dp),
        )
        Column(modifier = Modifier.heightIn(max = 320.dp).verticalScroll(rememberScrollState())) {
            PickerRow(
                icon = Icons.Outlined.Folder,
                title = tr("بدون والد (سطح اول)", "No parent (top level)"),
                subtitle = null,
                selected = tab.parentId == null,
                onClick = {
                    tabs.setTabParent(tab.id, null)
                    onDismiss()
                },
            )
            val blocked = descendantsOf(tab.id) + tab.id
            tabs.tabs.toList().filter { it.id !in blocked }.forEach { candidate ->
                val subtitle = candidate.title.ifBlank {
                    UrlUtils.hostOf(candidate.url) ?: tr("صفحهٔ جدید", "New page")
                }
                PickerRow(
                    icon = when {
                        candidate.isPrivate -> Icons.Outlined.Lock
                        else -> Icons.Outlined.Language
                    },
                    title = subtitle,
                    subtitle = if (candidate.parentId != null) {
                        tr(
                            "زیر ${tabs.tabs.firstOrNull { it.id == candidate.parentId }?.title.orEmpty()}",
                            "Under ${tabs.tabs.firstOrNull { it.id == candidate.parentId }?.title.orEmpty()}",
                        )
                    } else {
                        null
                    },
                    selected = tab.parentId == candidate.id,
                    onClick = {
                        tabs.setTabParent(tab.id, candidate.id)
                        onDismiss()
                    },
                )
            }
        }
    }
}

@Composable
private fun PickerRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String?,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val p = LocalKavehPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable { onClick() }
            .padding(vertical = 9.dp, horizontal = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (selected) p.accent else p.textMuted,
            modifier = Modifier.size(19.dp),
        )
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                color = p.text,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = p.textMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (selected) {
            Icon(
                imageVector = Icons.Outlined.Check,
                contentDescription = tr("انتخاب‌شده", "Selected"),
                tint = p.accent,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}


/** Name + colour picker for creating a group straight from the search/browser page. */
@Composable
fun CreateGroupDialog(
    onDismiss: () -> Unit,
    onCreate: (name: String, colorIndex: Int) -> Unit,
) {
    var name by remember { mutableStateOf("") }
    var colorIndex by remember { mutableStateOf(0) }
    ChromeDialogCard(title = tr("گروه جدید", "New group"), onDismiss = onDismiss) {
        Text(
            text = tr(
                "تب فعلی داخل این گروه قرار می‌گیرد و تب‌های بعدی هم در همین گروه باز می‌شوند.",
                "The current tab joins this group and new tabs open inside it too.",
            ),
            style = MaterialTheme.typography.bodySmall,
            color = LocalKavehPalette.current.textMuted,
        )
        Spacer(Modifier.height(10.dp))
        KavehTextField(
            value = name,
            onValueChange = { name = it },
            placeholder = tr("نام گروه (مثلاً خرید)", "Group name (e.g. Shopping)"),
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(10.dp))
        ColorPickerRow(selected = colorIndex, onSelect = { colorIndex = it })
        Spacer(Modifier.height(14.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            PillButton(
                text = tr("ساخت گروه", "Create group"),
                modifier = Modifier.weight(1f),
                onClick = { onCreate(name.trim(), colorIndex) },
            )
            PillButton(
                text = tr("انصراف", "Cancel"),
                filled = false,
                modifier = Modifier.weight(1f),
                onClick = onDismiss,
            )
        }
    }
}

/**
 * Chrome-style horizontal chip bar for tab groups: one coloured chip per group (tap opens the
 * group's own page) plus a "+" chip to create a new group right on the current page.
 */
@Composable
fun GroupChipStrip(
    groups: List<TabGroup>,
    counts: Map<String, Int>,
    activeGroupId: String?,
    onOpenGroup: (String) -> Unit,
    onCreateGroup: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val p = LocalKavehPalette.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 10.dp, vertical = 5.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        groups.forEach { g ->
            val color = groupColor(g.colorIndex)
            val active = g.id == activeGroupId
            val shape = RoundedCornerShape(16.dp)
            val count = counts[g.id] ?: 0
            Row(
                modifier = Modifier
                    .clip(shape)
                    .background(if (active) color else color.copy(alpha = 0.16f))
                    .border(1.dp, color.copy(alpha = if (active) 1f else 0.55f), shape)
                    .clickable { onOpenGroup(g.id) }
                    .padding(horizontal = 11.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(9.dp)
                        .clip(CircleShape)
                        .background(if (active) Color.White else color),
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = g.name,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (active) Color.White else p.text,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.width(5.dp))
                Text(
                    text = JalaliDate.toPersianDigits(count.toString()),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    color = if (active) Color.White.copy(alpha = 0.85f) else color,
                )
                Spacer(Modifier.width(3.dp))
                Icon(
                    imageVector = Icons.Outlined.ChevronLeft,
                    contentDescription = tr("باز کردن صفحهٔ گروه", "Open group page"),
                    tint = if (active) Color.White else color,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
        val addShape = RoundedCornerShape(16.dp)
        Row(
            modifier = Modifier
                .clip(addShape)
                .background(p.glassStrong)
                .border(1.dp, p.border, addShape)
                .clickable { onCreateGroup() }
                .padding(horizontal = 11.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(18.dp)
                    .clip(CircleShape)
                    .background(p.accent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_kv_plus),
                    contentDescription = null,
                    tint = p.accent,
                    modifier = Modifier.size(12.dp),
                )
            }
            Spacer(Modifier.width(6.dp))
            Text(
                text = tr("گروه جدید", "New group"),
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Bold,
                color = p.text,
            )
        }
    }
}
