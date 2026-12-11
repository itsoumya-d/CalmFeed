package app.craftanything.calmfeed.ui.onboarding

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChildCare
import androidx.compose.material.icons.rounded.DirectionsRun
import androidx.compose.material.icons.rounded.FamilyRestroom
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Flight
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.craftanything.calmfeed.model.Audience
import app.craftanything.calmfeed.model.Platform
import app.craftanything.calmfeed.state.AppState
import app.craftanything.calmfeed.ui.pages.StepCircleButton
import app.craftanything.calmfeed.ui.theme.AppBadge
import app.craftanything.calmfeed.ui.theme.CalmCard
import app.craftanything.calmfeed.ui.theme.CalmTheme
import app.craftanything.calmfeed.ui.theme.PrimaryButton
import app.craftanything.calmfeed.ui.theme.SectionLabel
import java.util.Locale
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

// MARK: - Who is this for?

@Composable
fun WhoPage(state: AppState, onNext: () -> Unit) {
    val store by state.store.collectAsState()
    val canGo = store.audience != Audience.CHILD || store.parentCode.length >= 6

    OBPage(
        footer = {
            PrimaryButton(text = "Continue", enabled = canGo, onClick = onNext)
        }
    ) {
        OBTitle("Who is this for?", "We'll shape the setup around it.")
        AudienceOption(
            selected = store.audience == Audience.ME,
            icon = Icons.Rounded.Person,
            title = "Just me",
            detail = "Calm my own phone."
        ) { state.updateStore { it.copy(audience = Audience.ME) } }

        AudienceOption(
            selected = store.audience == Audience.FAMILY,
            icon = Icons.Rounded.FamilyRestroom,
            title = "Me and my family",
            detail = "Protect my children's phones too."
        ) { state.updateStore { it.copy(audience = Audience.FAMILY) } }

        AudienceOption(
            selected = store.audience == Audience.CHILD,
            icon = Icons.Rounded.ChildCare,
            title = "I'm a child",
            detail = "A parent gave me a code."
        ) { state.updateStore { it.copy(audience = Audience.CHILD) } }

        if (store.audience == Audience.CHILD) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SectionLabel("Parent code")
                OutlinedTextField(
                    value = store.parentCode,
                    onValueChange = { v ->
                        state.updateStore { it.copy(parentCode = v.uppercase(Locale.US).take(6)) }
                    },
                    placeholder = { Text("6-letter code") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp)
                )
                Text(
                    text = "Ask your parent to open CalmFeed → Family to find it.",
                    style = CalmTheme.body(13.sp),
                    color = CalmTheme.colors.muted
                )
            }
        }
    }
}

@Composable
private fun AudienceOption(
    selected: Boolean,
    icon: ImageVector,
    title: String,
    detail: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(CalmTheme.colors.card)
            .border(
                width = 2.dp,
                color = if (selected) CalmTheme.colors.accent else Color.Transparent,
                shape = RoundedCornerShape(18.dp)
            )
            .clickable(onClick = onClick)
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Icon(icon, contentDescription = null, tint = CalmTheme.colors.ink, modifier = Modifier.size(28.dp))
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, style = CalmTheme.head(18.sp), color = CalmTheme.colors.ink)
            Text(detail, style = CalmTheme.body(14.sp), color = CalmTheme.colors.muted)
        }
        Icon(
            imageVector = if (selected) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
            contentDescription = null,
            tint = if (selected) CalmTheme.colors.accent else CalmTheme.colors.muted
        )
    }
}

@Composable
fun FamilySetupPage(state: AppState, onNext: () -> Unit) {
    val store by state.store.collectAsState()

    OBPage(footer = { PrimaryButton("Continue", onClick = onNext) }) {
        if (store.audience == Audience.CHILD) {
            OBTitle(
                "You're linked.",
                "Your parent sets which apps are calm on this phone. You'll see \"Locked by your parent\" when something is off-limits."
            )
            CalmCard {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.Link, contentDescription = null, tint = CalmTheme.colors.accent)
                    Text(
                        text = "Parent code ${store.parentCode.uppercase(Locale.US)}",
                        style = CalmTheme.head(17.sp),
                        color = CalmTheme.colors.ink
                    )
                }
                Text("Waiting for your parent to approve…", style = CalmTheme.body(14.sp), color = CalmTheme.colors.muted)
            }
        } else {
            OBTitle("How many children?", "You can add or remove them later in Family.")
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                for (n in 1..5) {
                    val on = store.childrenCount == n
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(64.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(if (on) CalmTheme.colors.accent else CalmTheme.colors.card)
                            .clickable { state.updateStore { it.copy(childrenCount = n) } },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "$n",
                            style = CalmTheme.title(26.sp),
                            color = if (on) Color.White else CalmTheme.colors.ink
                        )
                    }
                }
            }
            CalmCard {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.Info, contentDescription = null, tint = CalmTheme.colors.accent)
                    Text("How it works", style = CalmTheme.head(16.sp), color = CalmTheme.colors.ink)
                }
                Text(
                    text = "Each child gets a code. They enter it on their phone and you control their apps from yours.",
                    style = CalmTheme.body(14.sp),
                    color = CalmTheme.colors.muted
                )
            }
        }
    }
}

// MARK: - Goals and hours

@Composable
fun GoalsPage(state: AppState, onNext: () -> Unit) {
    val store by state.store.collectAsState()
    val options = remember {
        listOf(
            "Be with the people I love" to Icons.Rounded.Favorite,
            "Move my body" to Icons.Rounded.DirectionsRun,
            "Make something" to Icons.Rounded.Brush,
            "Focus on work or study" to Icons.Rounded.MenuBook,
            "Sleep better" to Icons.Rounded.Bedtime,
            "Become an astronaut" to Icons.Rounded.Flight,
            "Dream bigger" to Icons.Rounded.AutoAwesome
        )
    }
    val canGo = store.goals.isNotEmpty() || store.customGoal.isNotBlank()

    OBPage(footer = { PrimaryButton("Continue", enabled = canGo, onClick = onNext) }) {
        OBTitle("What would you do with more time?", "Pick as many as you like.")
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            options.chunked(2).forEach { row ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    row.forEach { (label, icon) ->
                        val on = label in store.goals
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .height(104.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .background(if (on) CalmTheme.colors.accent else CalmTheme.colors.card)
                                .clickable {
                                    state.updateStore { st ->
                                        val next = if (on) st.goals - label else st.goals + label
                                        st.copy(goals = next)
                                    }
                                }
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = if (on) Color.White else CalmTheme.colors.ink,
                                modifier = Modifier.size(24.dp)
                            )
                            Text(
                                text = label,
                                style = CalmTheme.head(15.sp),
                                color = if (on) Color.White else CalmTheme.colors.ink
                            )
                        }
                    }
                    if (row.size == 1) Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
        OutlinedTextField(
            value = store.customGoal,
            onValueChange = { v -> state.updateStore { it.copy(customGoal = v) } },
            placeholder = { Text("Something else…") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp)
        )
    }
}

@Composable
fun HoursPage(state: AppState, onNext: () -> Unit) {
    val store by state.store.collectAsState()

    OBPage(footer = { PrimaryButton("See what it costs", onClick = onNext) }) {
        OBTitle("How many hours a day on social apps?", "A guess is fine. Digital Wellbeing can tell you.")
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = "%.1f".format(Locale.US, store.hoursPerDay),
                style = CalmTheme.title(84.sp),
                color = CalmTheme.colors.ink
            )
            Text("hours a day", style = CalmTheme.head(18.sp), color = CalmTheme.colors.muted)
        }
        Slider(
            value = store.hoursPerDay.toFloat(),
            onValueChange = { v ->
                val stepped = (v * 2f).roundToInt() / 2.0
                state.updateStore { it.copy(hoursPerDay = stepped.coerceIn(0.5, 12.0)) }
            },
            valueRange = 0.5f..12f,
            colors = SliderDefaults.colors(
                thumbColor = CalmTheme.colors.accent,
                activeTrackColor = CalmTheme.colors.accent
            )
        )
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("30 min", style = CalmTheme.body(13.sp), color = CalmTheme.colors.muted)
            Text("12 hours", style = CalmTheme.body(13.sp), color = CalmTheme.colors.muted)
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(CalmTheme.colors.card)
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("Your age: ${store.age}", style = CalmTheme.head(16.sp), color = CalmTheme.colors.ink)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StepCircleButton(Icons.Rounded.Remove, "Decrease age") {
                    state.updateStore { it.copy(age = (it.age - 1).coerceAtLeast(10)) }
                }
                StepCircleButton(Icons.Rounded.Add, "Increase age") {
                    state.updateStore { it.copy(age = (it.age + 1).coerceAtMost(90)) }
                }
            }
        }
    }
}

// MARK: - Results

@Composable
fun ResultHoursPage(state: AppState, onNext: () -> Unit) {
    val store by state.store.collectAsState()
    val h = store.hoursPerDay
    val years = h * 365.0 * max(0, 80 - store.age) / 24.0 / 365.0

    OBPage(footer = { PrimaryButton("Continue", onClick = onNext) }) {
        OBTitle("Here's the cost.")
        CalmCard {
            Text("%.1f hrs/day".format(Locale.US, h), style = CalmTheme.title(40.sp), color = CalmTheme.colors.bad)
            Text(
                text = "That's %.0f hours a year, or %.0f full days.".format(Locale.US, h * 365.0, h * 365.0 / 24.0),
                style = CalmTheme.body(16.sp),
                color = CalmTheme.colors.ink
            )
        }
        CalmCard {
            SectionLabel("What your time is worth")
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("$${store.hourValue} an hour", style = CalmTheme.head(17.sp), color = CalmTheme.colors.ink)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StepCircleButton(Icons.Rounded.Remove, "Lower hourly value") {
                        state.updateStore { it.copy(hourValue = (it.hourValue - 5).coerceAtLeast(5)) }
                    }
                    StepCircleButton(Icons.Rounded.Add, "Raise hourly value") {
                        state.updateStore { it.copy(hourValue = (it.hourValue + 5).coerceAtMost(500)) }
                    }
                }
            }
            Text(
                text = "≈ $${(h * 365.0).toInt() * store.hourValue} a year handed to the feeds",
                style = CalmTheme.head(20.sp),
                color = CalmTheme.colors.warn
            )
        }
        CalmCard {
            SectionLabel("Over your lifetime")
            Text("%.1f years".format(Locale.US, years), style = CalmTheme.title(34.sp), color = CalmTheme.colors.ink)
            Text("of waking life, if nothing changes.", style = CalmTheme.body(15.sp), color = CalmTheme.colors.muted)
        }
    }
}

@Composable
fun LifeWeeksPage(state: AppState, onNext: () -> Unit) {
    val store by state.store.collectAsState()
    val total = 80 * 52
    val lived = min(total, store.age * 52)
    val left = total - lived
    val lost = (left * store.hoursPerDay / 16.0).toInt()

    val goodColor = CalmTheme.colors.good
    val badColor = CalmTheme.colors.bad
    val livedColor = Color.Gray.copy(alpha = 0.45f)

    OBPage(footer = { PrimaryButton("Continue", onClick = onNext) }) {
        OBTitle("Your life in weeks.", "Each dot is one week of an 80-year life.")
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(330.dp)
        ) {
            val cols = 52
            val rows = 80
            val cell = min(size.width / cols, size.height / rows)
            val dotSize = cell * 0.78f
            val livedPath = Path()
            val aheadPath = Path()
            val lostPath = Path()
            for (i in 0 until (cols * rows)) {
                val x = (i % cols) * cell
                val y = (i / cols) * cell
                val oval = Rect(x, y, x + dotSize, y + dotSize)
                when {
                    i < lived -> livedPath.addOval(oval)
                    i >= total - lost -> lostPath.addOval(oval)
                    else -> aheadPath.addOval(oval)
                }
            }
            drawPath(livedPath, color = livedColor)
            drawPath(aheadPath, color = goodColor)
            drawPath(lostPath, color = badColor)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            WeekLegend(livedColor, "Lived")
            WeekLegend(goodColor, "Ahead")
            WeekLegend(badColor, "On feeds")
        }
        Text(
            text = "$lost of your remaining $left weeks would go to scrolling.",
            style = CalmTheme.head(18.sp),
            color = CalmTheme.colors.ink
        )
    }
}

@Composable
private fun WeekLegend(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(color))
        Text(label, style = CalmTheme.body(13.sp), color = CalmTheme.colors.ink)
    }
}

@Composable
fun GetBackPage(state: AppState, onNext: () -> Unit) {
    val store by state.store.collectAsState()
    val hoursYear = store.hoursPerDay * 365.0 * 0.6

    OBPage(footer = { PrimaryButton("Continue", onClick = onNext) }) {
        OBTitle("You could get back…", "If CalmFeed cut your scrolling by 60%, in one year that's:")
        GetBackRow(Icons.Rounded.MenuBook, "${(hoursYear / 6.0).toInt()} books", "at six hours a book")
        GetBackRow(Icons.Rounded.DirectionsRun, "${(hoursYear / 0.5).toInt()} runs", "of thirty minutes")
        GetBackRow(Icons.Rounded.Flight, "${(hoursYear / 10.0).toInt()} long flights", "of ten hours each")
        GetBackRow(Icons.Rounded.Restaurant, "${hoursYear.toInt()} dinners", "with people you love")
    }
}

@Composable
private fun GetBackRow(icon: ImageVector, big: String, small: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(CalmTheme.colors.card)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Icon(icon, contentDescription = null, tint = CalmTheme.colors.accent, modifier = Modifier.size(30.dp))
        Column {
            Text(big, style = CalmTheme.title(26.sp), color = CalmTheme.colors.ink)
            Text(small, style = CalmTheme.body(14.sp), color = CalmTheme.colors.muted)
        }
    }
}

@Composable
fun YearBackPage(state: AppState, onNext: () -> Unit) {
    val store by state.store.collectAsState()
    val target = (store.hoursPerDay * 365.0 * 0.6).toFloat()
    var targetValue by remember { mutableFloatStateOf(0f) }
    val animated by animateFloatAsState(
        targetValue = targetValue,
        animationSpec = tween(durationMillis = 1600),
        label = "yearBackCounter"
    )
    LaunchedEffect(target) { targetValue = target }

    OBPage(footer = { PrimaryButton("Let's do it", onClick = onNext) }) {
        Spacer(modifier = Modifier.height(40.dp))
        Text(
            text = "In your first year",
            style = CalmTheme.head(20.sp),
            color = CalmTheme.colors.muted,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
        Text(
            text = "${animated.toInt()}",
            style = CalmTheme.title(92.sp).copy(brush = CalmTheme.calmGradient),
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
        Text(
            text = "hours back",
            style = CalmTheme.title(28.sp),
            color = CalmTheme.colors.ink,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
        Text(
            text = "Time for ${store.goals.firstOrNull()?.lowercase(Locale.getDefault()) ?: "what matters"}.",
            style = CalmTheme.body(17.sp),
            color = CalmTheme.colors.muted,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

// MARK: - Apps and comparison

@Composable
fun PickAppsPage(state: AppState, onNext: () -> Unit) {
    val store by state.store.collectAsState()
    val count = store.selectedApps.size

    OBPage(
        footer = {
            PrimaryButton(
                text = if (count == 1) "Continue with 1 app" else "Continue with $count apps",
                enabled = count > 0,
                onClick = onNext
            )
        }
    ) {
        OBTitle("Which apps pull you in?", "We'll lock these and give you clean versions inside CalmFeed.")
        Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
            Platform.entries.chunked(4).forEach { row ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    row.forEach { p ->
                        val on = p in store.selectedApps
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clickable {
                                    state.updateStore { st ->
                                        val next = if (on) st.selectedApps - p else st.selectedApps + p
                                        st.copy(selectedApps = next)
                                    }
                                },
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(contentAlignment = Alignment.TopEnd) {
                                AppBadge(platform = p, size = 62.dp, dimmed = !on)
                                if (on) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = "Selected",
                                        tint = CalmTheme.colors.good,
                                        modifier = Modifier
                                            .offset(x = 6.dp, y = (-6).dp)
                                            .size(22.dp)
                                            .clip(CircleShape)
                                            .background(Color.White)
                                    )
                                }
                            }
                            Text(
                                text = p.displayName,
                                style = CalmTheme.body(12.sp),
                                color = CalmTheme.colors.ink,
                                maxLines = 1,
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
fun ComparisonPage(onNext: () -> Unit) {
    val rows = remember {
        listOf(
            Triple("Messages and friends", true, true),
            Triple("Posting your own photos", true, true),
            Triple("Endless short videos", true, false),
            Triple("Suggested posts from strangers", true, false),
            Triple("Ads in your feed", true, false),
            Triple("Autoplay", true, false),
            Triple("Daily limits that stick", false, true)
        )
    }

    OBPage(footer = { PrimaryButton("Continue", onClick = onNext) }) {
        OBTitle("Same friends. None of the pull.")
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(CalmTheme.colors.card)
                .padding(horizontal = 16.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Spacer(modifier = Modifier.weight(1f))
                Text("The app", style = CalmTheme.caps(12.sp), color = CalmTheme.colors.ink, textAlign = TextAlign.Center, modifier = Modifier.width(68.dp))
                Text("CalmFeed", style = CalmTheme.caps(12.sp), color = CalmTheme.colors.accent, textAlign = TextAlign.Center, modifier = Modifier.width(78.dp))
            }
            rows.forEach { (label, orig, calm) ->
                HorizontalDivider(color = CalmTheme.colors.cardAlt)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(label, style = CalmTheme.body(15.sp), color = CalmTheme.colors.ink, modifier = Modifier.weight(1f))
                    Box(modifier = Modifier.width(68.dp), contentAlignment = Alignment.Center) {
                        ComparisonMark(orig)
                    }
                    Box(modifier = Modifier.width(78.dp), contentAlignment = Alignment.Center) {
                        ComparisonMark(calm)
                    }
                }
            }
        }
    }
}

@Composable
private fun ComparisonMark(on: Boolean) {
    Icon(
        imageVector = if (on) Icons.Rounded.CheckCircle else Icons.Rounded.Cancel,
        contentDescription = if (on) "Yes" else "No",
        tint = if (on) CalmTheme.colors.good else CalmTheme.colors.muted,
        modifier = Modifier.size(22.dp)
    )
}
