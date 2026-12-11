package app.craftanything.calmfeed.ui.pages

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.craftanything.calmfeed.model.AppearanceChoice
import app.craftanything.calmfeed.model.IconStyle
import app.craftanything.calmfeed.model.Platform
import app.craftanything.calmfeed.state.AppState
import app.craftanything.calmfeed.ui.theme.AppBadge
import app.craftanything.calmfeed.ui.theme.CalmCard
import app.craftanything.calmfeed.ui.theme.CalmTheme
import app.craftanything.calmfeed.ui.theme.SectionLabel

@Composable
fun LookSettingsCard(state: AppState) {
    val store by state.store.collectAsState()
    val appearance by state.appearance.collectAsState()
    val iconStyle by state.iconStyle.collectAsState()

    val previewApps = store.selectedApps
        .ifEmpty { listOf(Platform.INSTAGRAM, Platform.TIKTOK, Platform.YOUTUBE, Platform.REDDIT) }
        .take(5)

    CalmCard {
        SectionLabel("LOOK")
        Text("Appearance", style = CalmTheme.head(16.sp), color = CalmTheme.colors.ink)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            AppearanceChoice.entries.forEach { choice ->
                val selected = appearance == choice
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(16.dp))
                        .border(
                            width = if (selected) 2.5.dp else 1.5.dp,
                            color = if (selected) CalmTheme.colors.accent else CalmTheme.colors.cardAlt,
                            shape = RoundedCornerShape(16.dp)
                        )
                        .clickable { state.setAppearance(choice) }
                        .semantics { this.selected = selected }
                        .padding(vertical = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    MiniScreen(choice = choice, modifier = Modifier.size(width = 54.dp, height = 84.dp))
                    Text(
                        text = choice.title,
                        style = CalmTheme.caps(11.sp),
                        color = if (selected) CalmTheme.colors.accent else CalmTheme.colors.muted
                    )
                }
            }
        }

        HorizontalDivider(
            modifier = Modifier.padding(vertical = 4.dp),
            color = CalmTheme.colors.cardAlt
        )

        Text("App tiles", style = CalmTheme.head(16.sp), color = CalmTheme.colors.ink)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            IconStyle.entries.forEach { style ->
                val selected = iconStyle == style
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(16.dp))
                        .border(
                            width = if (selected) 2.5.dp else 1.5.dp,
                            color = if (selected) CalmTheme.colors.accent else CalmTheme.colors.cardAlt,
                            shape = RoundedCornerShape(16.dp)
                        )
                        .clickable { state.setIconStyle(style) }
                        .semantics { this.selected = selected }
                        .padding(vertical = 10.dp, horizontal = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    AppBadge(platform = Platform.INSTAGRAM, size = 46.dp, style = style)
                    Text(
                        text = style.title,
                        style = CalmTheme.caps(11.sp),
                        color = if (selected) CalmTheme.colors.accent else CalmTheme.colors.ink
                    )
                    Text(
                        text = style.subtitle,
                        style = CalmTheme.body(10.sp),
                        color = CalmTheme.colors.muted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(CalmTheme.colors.cardAlt)
                .padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            previewApps.forEach { p ->
                AppBadge(platform = p, size = 44.dp)
            }
        }

        Text(
            text = "Changes the tiles inside CalmFeed only. Your phone's own app icons aren't touched.",
            style = CalmTheme.body(11.sp),
            color = CalmTheme.colors.muted
        )
    }
}

@Composable
private fun MiniScreen(choice: AppearanceChoice, modifier: Modifier = Modifier) {
    val lightBg = Color(246, 244, 239)
    val darkBg = Color(14, 16, 26)
    val shape = RoundedCornerShape(12.dp)

    Box(
        modifier = modifier
            .clip(shape)
            .background(if (choice == AppearanceChoice.DARK) darkBg else lightBg)
            .border(1.dp, Color.Gray.copy(alpha = 0.35f), shape),
        contentAlignment = Alignment.Center
    ) {
        if (choice == AppearanceChoice.SYSTEM) {
            Row(modifier = Modifier.fillMaxSize()) {
                Spacer(modifier = Modifier.weight(1f).fillMaxHeight())
                Box(modifier = Modifier.weight(1f).fillMaxHeight().background(darkBg))
            }
        }
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(22.dp)
                    .border(3.5.dp, CalmTheme.colors.accent, CircleShape)
            )
            repeat(3) { i ->
                Box(
                    modifier = Modifier
                        .width(if (i == 0) 34.dp else 26.dp)
                        .height(4.dp)
                        .clip(CircleShape)
                        .background(Color.Gray.copy(alpha = 0.45f))
                )
            }
        }
    }
}
