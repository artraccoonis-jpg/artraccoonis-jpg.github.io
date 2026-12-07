package io.github.artraccoonis.studio.ui

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import io.github.artraccoonis.studio.BuildConfig
import io.github.artraccoonis.studio.R
import io.github.artraccoonis.studio.ui.theme.Accents
import io.github.artraccoonis.studio.ui.theme.Card
import io.github.artraccoonis.studio.ui.theme.Card2
import io.github.artraccoonis.studio.ui.theme.Muted
import io.github.artraccoonis.studio.ui.theme.accentBrush
import io.github.artraccoonis.studio.util.ArtActions

private const val OFFER = "https://telegra.ph/Publichnaya-oferta-na-uslugi-cifrovogo-hudozhnika-ArtRaccoon-09-19"

private data class LinkItem(val emoji: String, val title: String, val text: Int, val url: String)

@Composable
fun StudioScreen(vm: MainViewModel, bottomPadding: PaddingValues) {
    val context = LocalContext.current
    val accent by vm.accent.collectAsState()
    val slide by vm.slideSeconds.collectAsState()
    val uiScale by vm.uiScale.collectAsState()
    val notify by vm.notify.collectAsState()
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        vm.setNotify(granted)
    }
    val open: (String) -> Unit = { ArtActions.openUrl(context, it) }
    val site = BuildConfig.SITE_URL
    val primary = MaterialTheme.colorScheme.primary
    val w = Modifier.widthIn(max = 720.dp).fillMaxWidth()

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = bottomPadding.calculateBottomPadding() + 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        item {
            Column(w.windowInsetsPadding(WindowInsets.statusBars).padding(top = 22.dp)) {
                Text("🦝 ArtRaccoon studio", style = MaterialTheme.typography.headlineMedium.merge(TextStyle(brush = accentBrush(primary))))
                MutedText(stringResource(R.string.hero_text))
            }
        }

        item { SectionHeader("кто мы · who we are", stringResource(R.string.studio_about), w) }
        item { InfoCard(stringResource(R.string.about_raccoon_t), stringResource(R.string.about_raccoon), w) }
        item { InfoCard(stringResource(R.string.about_what_t), stringResource(R.string.about_what), w) }
        item { InfoCard(stringResource(R.string.about_where_t), stringResource(R.string.about_where), w) { open("https://t.me/ArtRaccoon") } }

        item { SectionHeader("люди · people", stringResource(R.string.studio_team), w) }
        item {
            LinkGroup(
                listOf(
                    LinkItem("🦝", "Енот · Raccoon", R.string.team_raccoon, "https://t.me/ArtRaccoon"),
                    LinkItem("✍️", "Виктория · Victoria", R.string.team_victoria, "https://t.me/StoriiViktorii"),
                    LinkItem("💼", "Aelita Art", R.string.team_aelita, "https://t.me/ArtRaccoons"),
                    LinkItem("🧭", "Team Raccoon", R.string.team_all, "https://t.me/teamArtRaccoon"),
                ),
                open, w,
            )
        }

        item { SectionHeader("экосистема · ecosystem", stringResource(R.string.studio_projects), w) }
        item {
            LinkGroup(
                listOf(
                    LinkItem("🖼️", "ArtRaccoon studio", R.string.proj_gallery, "https://t.me/ArtRaccoon"),
                    LinkItem("🤖", "@RaccoonasBot", R.string.proj_bot, "https://t.me/RaccoonasBot"),
                    LinkItem("📖", "Истории Виктории", R.string.proj_stories, "https://t.me/StoriiViktorii"),
                    LinkItem("✉️", "Енотья почта", R.string.proj_mail, "https://t.me/ArtRaccoonMailBot"),
                    LinkItem("🔥", "Boosty", R.string.proj_boosty, "https://boosty.to/artraccoon"),
                ),
                open, w,
            )
        }

        item { SectionHeader("сотрудничество · work with us", stringResource(R.string.studio_order), w) }
        item { InfoCard(stringResource(R.string.order_art), stringResource(R.string.order_art_text) + "\n@ArtRaccoonMailBot", w) { open("https://t.me/ArtRaccoonMailBot") } }
        item { InfoCard(stringResource(R.string.order_ads), stringResource(R.string.order_ads_text), w) { open("https://t.me/ArtRaccoons") } }
        item { InfoCard(stringResource(R.string.order_offer), stringResource(R.string.order_offer_text), w) { open(OFFER) } }

        item { SectionHeader("FAQ", stringResource(R.string.studio_faq), w) }
        item {
            Column(w.siteCard(RoundedCornerShape(20.dp))) {
                listOf(
                    R.string.faq_q1 to R.string.faq_a1, R.string.faq_q2 to R.string.faq_a2, R.string.faq_q3 to R.string.faq_a3,
                    R.string.faq_q4 to R.string.faq_a4, R.string.faq_q5 to R.string.faq_a5,
                ).forEachIndexed { i, (q, a) ->
                    if (i > 0) HorizontalDivider(color = Card2)
                    Faq(stringResource(q), stringResource(a))
                }
            }
        }

        item { SectionHeader("app", stringResource(R.string.studio_settings), w) }
        item {
            Column(w.siteCard(RoundedCornerShape(20.dp)).padding(16.dp)) {
                Text(stringResource(R.string.set_accent), style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    Accents.forEachIndexed { i, c ->
                        Box(
                            Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(c)
                                .border(if (i == accent) 3.dp else 0.dp, Color.White, CircleShape)
                                .clickable { vm.setAccent(i) },
                            contentAlignment = Alignment.Center,
                        ) { if (i == accent) Icon(Icons.Default.Check, null, tint = Color.Black) }
                    }
                }
                Spacer(Modifier.height(18.dp))
                Text(stringResource(R.string.set_scale), style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(R.string.scale_auto, R.string.scale_small, R.string.scale_normal, R.string.scale_large).forEachIndexed { i, l ->
                        androidx.compose.material3.FilterChip(
                            selected = uiScale == i, onClick = { vm.setUiScale(i) },
                            label = { Text(stringResource(l), maxLines = 1) },
                            shape = RoundedCornerShape(50), border = null,
                            colors = androidx.compose.material3.FilterChipDefaults.filterChipColors(
                                containerColor = io.github.artraccoonis.studio.ui.theme.Card2,
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                            ),
                        )
                    }
                }
                Spacer(Modifier.height(18.dp))
                Text(stringResource(R.string.set_slideshow, slide), style = MaterialTheme.typography.titleMedium)
                Slider(value = slide.toFloat(), onValueChange = { vm.setSlideSeconds(it.toInt()) }, valueRange = 2f..15f, steps = 12)
                Spacer(Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(stringResource(R.string.set_notify), style = MaterialTheme.typography.titleMedium)
                        MutedText(stringResource(R.string.set_notify_hint))
                    }
                    Switch(checked = notify, onCheckedChange = { on ->
                        if (on && Build.VERSION.SDK_INT >= 33 &&
                            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                        ) permission.launch(Manifest.permission.POST_NOTIFICATIONS)
                        else vm.setNotify(on)
                    })
                }
            }
        }
        item {
            LinkGroup(
                listOf(
                    LinkItem("🌐", stringResource(R.string.set_site), 0, site),
                    LinkItem("🔒", stringResource(R.string.set_privacy), 0, site + "privacy.html"),
                    LinkItem("📄", stringResource(R.string.set_terms), 0, site + "terms.html"),
                ),
                open, w,
            )
        }
        item {
            Text(
                stringResource(R.string.version, BuildConfig.VERSION_NAME),
                style = MaterialTheme.typography.bodySmall,
                color = Muted,
                modifier = Modifier.padding(top = 8.dp),
            )
        }
    }
}

@Composable
private fun InfoCard(title: String, text: String, modifier: Modifier, onClick: (() -> Unit)? = null) {
    Column(
        modifier
            .clip(RoundedCornerShape(20.dp))
            .background(Brush.linearGradient(listOf(Card2, Card)))
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
            if (onClick != null) Icon(Icons.AutoMirrored.Filled.OpenInNew, null, tint = Muted, modifier = Modifier.size(18.dp))
        }
        Spacer(Modifier.height(4.dp))
        MutedText(text)
    }
}

@Composable
private fun LinkGroup(items: List<LinkItem>, open: (String) -> Unit, modifier: Modifier) {
    Column(modifier.siteCard(RoundedCornerShape(20.dp))) {
        items.forEachIndexed { i, it ->
            if (i > 0) HorizontalDivider(color = Card2, modifier = Modifier.padding(start = 64.dp))
            Row(
                Modifier.fillMaxWidth().clickable { open(it.url) }.padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.size(38.dp).clip(RoundedCornerShape(12.dp)).background(Card2), contentAlignment = Alignment.Center) {
                    Text(it.emoji, fontSize = 20.sp)
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(it.title, style = MaterialTheme.typography.titleMedium)
                    if (it.text != 0) MutedText(stringResource(it.text))
                }
                Icon(Icons.AutoMirrored.Filled.OpenInNew, null, tint = Muted, modifier = Modifier.size(18.dp))
            }
        }
    }
}

@Composable
private fun Faq(q: String, a: String) {
    var open by remember { mutableStateOf(false) }
    val rot by animateFloatAsState(if (open) 180f else 0f, label = "r")
    Column(Modifier.fillMaxWidth().clickable { open = !open }.padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(q, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
            Icon(Icons.Default.ExpandMore, null, modifier = Modifier.rotate(rot))
        }
        AnimatedVisibility(open) { MutedText(a, Modifier.padding(top = 8.dp)) }
    }
}
