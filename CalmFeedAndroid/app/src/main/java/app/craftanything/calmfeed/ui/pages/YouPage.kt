package app.craftanything.calmfeed.ui.pages

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.FamilyRestroom
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Inbox
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import app.craftanything.calmfeed.model.BadgeDef
import app.craftanything.calmfeed.model.Child
import app.craftanything.calmfeed.model.Platform
import app.craftanything.calmfeed.state.AppState
import app.craftanything.calmfeed.state.CalmFeedEngine
import app.craftanything.calmfeed.ui.main.PageScroll
import app.craftanything.calmfeed.ui.theme.AppBadge
import app.craftanything.calmfeed.ui.theme.CalmCard
import app.craftanything.calmfeed.ui.theme.CalmTheme
import app.craftanything.calmfeed.ui.theme.GhostButton
import app.craftanything.calmfeed.ui.theme.Pill
import app.craftanything.calmfeed.ui.theme.PrimaryButton
import app.craftanything.calmfeed.ui.theme.ProgressBar
import app.craftanything.calmfeed.ui.theme.formatShortTime
import app.craftanything.calmfeed.ui.theme.narrowDayLetter
import kotlin.math.max
import kotlin.math.min

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun YouPage(state: AppState, initialOpenSheet: String? = null) {
    val store by state.store.collectAsState()
    var showSettings by remember { mutableStateOf(initialOpenSheet == "settings") }
    var showInbox by remember { mutableStateOf(initialOpenSheet == "inbox") }
    var activeBadge by remember { mutableStateOf<BadgeDef?>(null) }

    PageScroll(
        title = "You",
        subtitle = "Your progress, your people and your settings.",
        trailingIcon = Icons.Rounded.Settings,
        trailingDescription = "Settings",
        onTrailingClick = { showSettings = true }
    ) {
        RecapCard(state = state)
        BadgesCard(state = state, onPickBadge = { activeBadge = it })
        InviteCard(state = state)
        FamilyCard(state = state)
        InboxRow(count = store.inbox.size, onClick = { showInbox = true })
    }

    if (showSettings) {
        Dialog(
            onDismissRequest = { showSettings = false },
            properties = DialogProperties(
                usePlatformDefaultWidth = false,
                decorFitsSystemWindows = false
            )
        ) {
            SettingsPage(state = state, onDismiss = { showSettings = false })
        }
    }

    if (showInbox) {
        ModalBottomSheet(
            onDismissRequest = { showInbox = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = CalmTheme.colors.background
        ) {
            InboxSheet(state = state, onDismiss = { showInbox = false })
        }
    }

    activeBadge?.let { badge ->
        ModalBottomSheet(
            onDismissRequest = { activeBadge = null },
            containerColor = CalmTheme.colors.background
        ) {
            BadgeDetailSheet(state = state, badge = badge)
        }
    }
}

@Composable
private fun RecapCard(state: AppState) {
    val store by state.store.collectAsState()
    val now by state.now.collectAsState()
    val week = remember(store.history, store.dayKey, store.deductions, now) {
        CalmFeedEngine.last7(store, now)
    }
    val scored = week.filter { it.score >= 0 }
    val avg = if (scored.isEmpty()) 0 else scored.sumOf { it.score } / scored.size
    val minutes = week.sumOf { it.minutes }
    val saved = week.sumOf { it.protectedMinutes }
    val lockedDays = CalmFeedEngine.lockedDays(store)
    val reclaimed = CalmFeedEngine.reclaimedMinutes(store, now)

    CalmCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("This week", style = CalmTheme.head(19.sp), color = CalmTheme.colors.ink)
            Pill("$lockedDays LOCKED-IN DAYS", color = CalmTheme.colors.good)
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(110.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            week.forEach { d ->
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val barColor = when {
                        d.score < 0 -> CalmTheme.colors.cardAlt
                        d.score >= 90 -> CalmTheme.colors.good
                        else -> CalmTheme.colors.accent
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(max(6f, max(0, d.score) * 0.85f).dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(barColor)
                    )
                    Text(narrowDayLetter(d.day), style = CalmTheme.caps(10.sp), color = CalmTheme.colors.muted)
                }
            }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            RecapStat("$avg%", "average Locked In", Modifier.weight(1f))
            RecapStat("${minutes}m", "spent in apps", Modifier.weight(1f))
            RecapStat("${saved}m", "protected", Modifier.weight(1f))
        }

        Text(
            text = "Reclaimed since you started: ${reclaimed / 60}h ${reclaimed % 60}m",
            style = CalmTheme.body(13.sp),
            color = CalmTheme.colors.muted
        )

        OutlinedTextField(
            value = store.weeklyHabit,
            onValueChange = { v -> state.updateStore { it.copy(weeklyHabit = v) } },
            placeholder = { Text("One habit to keep next week") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            shape = RoundedCornerShape(12.dp)
        )
    }
}

@Composable
private fun RecapStat(value: String, label: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(value, style = CalmTheme.head(20.sp), color = CalmTheme.colors.ink)
        Text(label, style = CalmTheme.body(11.sp), color = CalmTheme.colors.muted)
    }
}

@Composable
private fun BadgesCard(state: AppState, onPickBadge: (BadgeDef) -> Unit) {
    val store by state.store.collectAsState()
    val earnedCount = CalmFeedEngine.earnedCount(store)

    CalmCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Badges", style = CalmTheme.head(19.sp), color = CalmTheme.colors.ink)
            Text("$earnedCount of ${BadgeDef.all.size}", style = CalmTheme.head(15.sp), color = CalmTheme.colors.accent)
        }
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            BadgeDef.all.chunked(4).forEach { row ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    row.forEach { badge ->
                        val got = CalmFeedEngine.earned(store, badge)
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onPickBadge(badge) }
                                .padding(4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(CircleShape)
                                    .background(if (got) badge.color.copy(alpha = 0.2f) else CalmTheme.colors.cardAlt),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (got) badge.icon else Icons.Rounded.Lock,
                                    contentDescription = badge.name,
                                    tint = if (got) badge.color else CalmTheme.colors.muted,
                                    modifier = Modifier.size(if (got) 24.dp else 18.dp)
                                )
                            }
                            Text(
                                text = badge.name,
                                style = CalmTheme.body(10.sp),
                                color = if (got) CalmTheme.colors.ink else CalmTheme.colors.muted,
                                maxLines = 2,
                                textAlign = TextAlign.Center,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun InviteCard(state: AppState) {
    val store by state.store.collectAsState()
    val context = LocalContext.current
    val shareCode = remember(store.inviteCode) { state.activeInviteCode() }
    var friendCode by remember { mutableStateOf("") }

    CalmCard {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Groups,
                contentDescription = null,
                tint = CalmTheme.colors.accent,
                modifier = Modifier.size(28.dp)
            )
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text("Bring a friend", style = CalmTheme.head(17.sp), color = CalmTheme.colors.ink)
                Text(
                    text = "${store.friendsJoined} connected · Your code: $shareCode",
                    style = CalmTheme.body(13.sp),
                    color = CalmTheme.colors.muted
                )
            }
        }
        PrimaryButton(
            text = "Share invite",
            onClick = {
                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(
                        Intent.EXTRA_TEXT,
                        "I'm taking my feeds back with CalmFeed. Join me — code $shareCode"
                    )
                }
                context.startActivity(Intent.createChooser(shareIntent, "Share CalmFeed"))
            }
        )
        HorizontalDivider(color = CalmTheme.colors.cardAlt)
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedTextField(
                value = friendCode,
                onValueChange = { friendCode = it.uppercase().filter { ch -> ch.isLetterOrDigit() }.take(6) },
                placeholder = { Text("Friend's 6-letter code") },
                modifier = Modifier.weight(1f),
                singleLine = true,
                shape = RoundedCornerShape(10.dp)
            )
            val canRedeem = friendCode.length == 6
            Text(
                text = "Apply",
                style = CalmTheme.head(15.sp),
                color = if (canRedeem) CalmTheme.colors.accent else CalmTheme.colors.muted,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(enabled = canRedeem) {
                        if (state.redeemReferralCode(friendCode)) {
                            state.showAlert("Friend connected", "Code $friendCode added to your friend badge progress.")
                            friendCode = ""
                        } else {
                            state.showAlert(
                                "Couldn't apply code",
                                "Enter a valid 6-character code from a friend that hasn't already been used."
                            )
                        }
                    }
                    .padding(horizontal = 10.dp, vertical = 8.dp)
            )
        }
    }
}

@Composable
private fun InboxRow(count: Int, onClick: () -> Unit) {
    CalmCard(modifier = Modifier.clickable(onClick = onClick)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(Icons.Rounded.Inbox, contentDescription = null, tint = CalmTheme.colors.accent)
            Text("Inbox", style = CalmTheme.head(17.sp), color = CalmTheme.colors.ink, modifier = Modifier.weight(1f))
            if (count > 0) Pill("$count", color = CalmTheme.colors.accent)
            Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = CalmTheme.colors.muted)
        }
    }
}

@Composable
private fun BadgeDetailSheet(state: AppState, badge: BadgeDef) {
    val store by state.store.collectAsState()
    val got = CalmFeedEngine.earned(store, badge)
    val prog = CalmFeedEngine.progress(store, badge)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 28.dp)
            .padding(bottom = 40.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Box(
            modifier = Modifier
                .size(110.dp)
                .clip(CircleShape)
                .background(if (got) badge.color.copy(alpha = 0.2f) else CalmTheme.colors.cardAlt),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (got) badge.icon else Icons.Rounded.Lock,
                contentDescription = badge.name,
                tint = if (got) badge.color else CalmTheme.colors.muted,
                modifier = Modifier.size(46.dp)
            )
        }
        Text(badge.name, style = CalmTheme.title(26.sp), color = CalmTheme.colors.ink)
        Text(
            text = badge.requirement,
            style = CalmTheme.body(15.sp),
            color = CalmTheme.colors.muted,
            textAlign = TextAlign.Center
        )
        ProgressBar(
            value = min(prog, badge.goal).toDouble() / max(1, badge.goal).toDouble(),
            color = badge.color,
            height = 10.dp
        )
        Text(
            text = if (got) "Earned" else "${min(prog, badge.goal)} of ${badge.goal}",
            style = CalmTheme.head(15.sp),
            color = if (got) CalmTheme.colors.good else CalmTheme.colors.ink
        )
    }
}

@Composable
private fun InboxSheet(state: AppState, onDismiss: () -> Unit) {
    val store by state.store.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .padding(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            GhostButton(text = "Done", onClick = onDismiss)
            Text("Inbox", style = CalmTheme.head(18.sp), color = CalmTheme.colors.ink)
            GhostButton(
                text = "Clear",
                color = CalmTheme.colors.bad,
                enabled = store.inbox.isNotEmpty(),
                onClick = { state.updateStore { it.copy(inbox = emptyList()) } }
            )
        }

        if (store.inbox.isEmpty()) {
            Text(
                text = "Nothing here yet. Reminders and recaps will show up here.",
                style = CalmTheme.body(15.sp),
                color = CalmTheme.colors.muted,
                modifier = Modifier.padding(vertical = 24.dp)
            )
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(420.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(store.inbox, key = { it.id }) { note ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(CalmTheme.colors.card)
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(note.title, style = CalmTheme.head(16.sp), color = CalmTheme.colors.ink)
                        Text(note.body, style = CalmTheme.body(14.sp), color = CalmTheme.colors.muted)
                        Text(formatShortTime(note.atMillis), style = CalmTheme.body(11.sp), color = CalmTheme.colors.muted)
                    }
                }
            }
        }
    }
}

@Composable
fun FamilyCard(state: AppState) {
    val store by state.store.collectAsState()
    var newName by remember { mutableStateOf("") }
    var expandedId by remember { mutableStateOf<String?>(null) }

    CalmCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(Icons.Rounded.FamilyRestroom, contentDescription = null, tint = CalmTheme.colors.good)
            Text("Family", style = CalmTheme.head(19.sp), color = CalmTheme.colors.ink, modifier = Modifier.weight(1f))
            Text("${store.children.size} of 5", style = CalmTheme.body(13.sp), color = CalmTheme.colors.muted)
        }
        Text(
            text = "Add a child, then enter their code in CalmFeed on their phone. You choose what they can open.",
            style = CalmTheme.body(13.sp),
            color = CalmTheme.colors.muted
        )

        store.children.forEach { child ->
            ChildRow(
                child = child,
                expanded = expandedId == child.id,
                onToggleExpand = { expandedId = if (expandedId == child.id) null else child.id },
                onConnect = {
                    state.updateChild(child.id) { it.copy(pending = false) }
                    state.note("${child.name} connected", "You can now manage their apps.")
                },
                onGreyscaleChange = { on -> state.updateChild(child.id) { it.copy(greyscale = on) } },
                onToggleBlock = { p ->
                    state.updateChild(child.id) { k ->
                        val next = if (p in k.blocked) k.blocked - p else k.blocked + p
                        k.copy(blocked = next)
                    }
                },
                onNewCode = {
                    state.updateChild(child.id) { it.copy(code = CalmFeedEngine.makeCode(), pending = true) }
                },
                onRemove = { state.removeChild(child.id) }
            )
            HorizontalDivider(color = CalmTheme.colors.cardAlt)
        }

        if (store.children.size < 5) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = newName,
                    onValueChange = { newName = it },
                    placeholder = { Text("Child's name") },
                    modifier = Modifier.weight(1f),
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp)
                )
                val canAdd = newName.trim().isNotEmpty()
                Text(
                    text = "Add",
                    style = CalmTheme.head(15.sp),
                    color = if (canAdd) CalmTheme.colors.accent else CalmTheme.colors.muted,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(enabled = canAdd) {
                            state.addChild(newName)
                            newName = ""
                        }
                        .padding(horizontal = 10.dp, vertical = 8.dp)
                )
            }
        }
    }
}

@Composable
private fun ChildRow(
    child: Child,
    expanded: Boolean,
    onToggleExpand: () -> Unit,
    onConnect: () -> Unit,
    onGreyscaleChange: (Boolean) -> Unit,
    onToggleBlock: (Platform) -> Unit,
    onNewCode: () -> Unit,
    onRemove: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onToggleExpand),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(CalmTheme.colors.good.copy(alpha = 0.18f)),
                contentAlignment = Alignment.Center
            ) {
                Text(child.name.take(1).uppercase(), style = CalmTheme.head(17.sp), color = CalmTheme.colors.good)
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(child.name, style = CalmTheme.head(16.sp), color = CalmTheme.colors.ink)
                Text(
                    text = if (child.pending) "Waiting · code ${child.code}" else "Connected · ${child.blocked.size} apps blocked",
                    style = CalmTheme.body(12.sp),
                    color = if (child.pending) CalmTheme.colors.warn else CalmTheme.colors.muted
                )
            }
            Icon(
                imageVector = if (expanded) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                contentDescription = null,
                tint = CalmTheme.colors.muted
            )
        }

        if (expanded) {
            if (child.pending) {
                Text(
                    text = "Confirm device linked",
                    style = CalmTheme.head(14.sp),
                    color = CalmTheme.colors.accent,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClick = onConnect)
                        .padding(vertical = 4.dp)
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Greyscale on their phone", style = CalmTheme.body(15.sp), color = CalmTheme.colors.ink)
                Switch(
                    checked = child.greyscale,
                    onCheckedChange = onGreyscaleChange,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = CalmTheme.colors.accent
                    )
                )
            }
            Text("BLOCKED APPS", style = CalmTheme.caps(11.sp), color = CalmTheme.colors.muted)
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Platform.entries.chunked(4).forEach { row ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        row.forEach { p ->
                            val blocked = p in child.blocked
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { onToggleBlock(p) },
                                contentAlignment = Alignment.Center
                            ) {
                                Box(contentAlignment = Alignment.TopEnd) {
                                    AppBadge(platform = p, size = 46.dp, dimmed = blocked)
                                    if (blocked) {
                                        Box(
                                            modifier = Modifier
                                                .offset(x = 4.dp, y = (-4).dp)
                                                .size(18.dp)
                                                .clip(CircleShape)
                                                .background(CalmTheme.colors.bad),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Lock,
                                                contentDescription = "Blocked",
                                                tint = Color.White,
                                                modifier = Modifier.size(11.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "New code",
                    style = CalmTheme.head(14.sp),
                    color = CalmTheme.colors.accent,
                    modifier = Modifier.clickable(onClick = onNewCode).padding(4.dp)
                )
                Text(
                    text = "Remove",
                    style = CalmTheme.head(14.sp),
                    color = CalmTheme.colors.bad,
                    modifier = Modifier.clickable(onClick = onRemove).padding(4.dp)
                )
            }
        }
    }
}
