package io.github.foxskat.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.lifecycle.viewModelScope
import com.thelightphone.sdk.InitialScreen
import com.thelightphone.sdk.LightScreen
import com.thelightphone.sdk.LightViewModel
import com.thelightphone.sdk.SealedLightActivity
import com.thelightphone.sdk.ui.LightIcon
import com.thelightphone.sdk.ui.LightIcons
import com.thelightphone.sdk.ui.LightText
import com.thelightphone.sdk.ui.LightTextVariant
import com.thelightphone.sdk.ui.LightThemeTokens
import com.thelightphone.sdk.ui.gridUnitsAsDp
import com.thelightphone.sdk.ui.lightClickable
import io.github.foxskat.core.Phase
import io.github.foxskat.core.ScoreSheet
import io.github.foxskat.core.Suit
import io.github.foxskat.core.Texts
import kotlinx.coroutines.launch

class HomeViewModel(dataStore: DataStore<Preferences>) : LightViewModel<Unit>() {

    val prefs = Prefs(dataStore)
    val sheet = Table.sheet
    val version = Table.version

    init {
        viewModelScope.launch {
            prefs.applyTheme()
            Table.ensureLoaded(prefs)
        }
    }
}

@InitialScreen
class HomeScreen(sealedActivity: SealedLightActivity) :
    LightScreen<Unit, HomeViewModel>(sealedActivity) {

    override val viewModelClass: Class<HomeViewModel>
        get() = HomeViewModel::class.java

    override fun createViewModel() = HomeViewModel(lightContext.dataStore)

    @Composable
    override fun Content() {
        val sheet by viewModel.sheet.collectAsState()
        val version by viewModel.version.collectAsState()
        val running = Table.round?.let { it.phase != Phase.FINISHED && it.phase != Phase.PASSED_IN } == true

        // Names and the running game live outside Compose state; rebuild when they change.
        key(version) {
            Menu(running, sheet)
        }
    }

    /** Two large buttons (play, score sheet), below them the gear for the settings. */
    @Composable
    private fun Menu(running: Boolean, sheet: ScoreSheet) {
        ToolScaffold(title = "Skat", onBack = null) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 1f.gridUnitsAsDp()),
                horizontalArrangement = Arrangement.spacedBy(0.7f.gridUnitsAsDp()),
            ) {
                Tile(if (running) "Weiterspielen" else "Spielen", onClick = { navigateTo(::GameScreen) }) {
                    PlayCards()
                }
                Tile("Liste", onClick = { navigateTo(::ScoreScreen) }) {
                    Ranking(sheet)
                }
            }
            Box(modifier = Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                LightIcon(
                    icon = LightIcons.SETTINGS,
                    size = 4f,
                    contentDescription = "Einstellungen",
                    modifier = Modifier.lightClickable(role = Role.Button) { navigateTo(::SettingsScreen) },
                )
            }
            LightText(
                text = "Du spielst gegen ${Texts.seatName(1)} (links) und ${Texts.seatName(2)} (rechts). " +
                    "Tippe eine Karte an und tippe noch einmal, um sie zu spielen.",
                variant = LightTextVariant.Detail,
                lighten = true,
                align = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 1f.gridUnitsAsDp()).padding(bottom = 1.25f.gridUnitsAsDp()),
            )
        }
    }

    @Composable
    private fun RowScope.Tile(description: String, onClick: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
        Column(
            modifier = Modifier
                .weight(1f)
                .height(11.25f.gridUnitsAsDp())
                .border(0.125f.gridUnitsAsDp(), LightThemeTokens.colors.content, RoundedCornerShape(0.7f.gridUnitsAsDp()))
                .semantics { contentDescription = description }
                .lightClickable(role = Role.Button, onClick = onClick),
            verticalArrangement = Arrangement.spacedBy(0.5f.gridUnitsAsDp(), Alignment.CenterVertically),
            horizontalAlignment = Alignment.CenterHorizontally,
            content = content,
        )
    }

    /** The three players by points, like the head of a score sheet: "1. Marc 129". */
    @Composable
    private fun ColumnScope.Ranking(sheet: ScoreSheet) {
        val ranked = (0..2).sortedByDescending { sheet.total(it) }
        ranked.forEachIndexed { place, seat ->
            if (place > 0) {
                Box(
                    Modifier.fillMaxWidth()
                        .padding(horizontal = 0.75f.gridUnitsAsDp())
                        .height(0.075f.gridUnitsAsDp())
                        .background(LightThemeTokens.colors.contentSecondary),
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 0.75f.gridUnitsAsDp()),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                LightText(
                    text = "${place + 1}. ${Texts.seatName(seat)}",
                    variant = LightTextVariant.Paragraph,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                LightText("${sheet.total(seat)}", LightTextVariant.Paragraph, lighten = true, maxLines = 1)
            }
        }
    }

    /** Two fanned cards, the front one says "Play". */
    @Composable
    private fun PlayCards() {
        val colors = LightThemeTokens.colors
        val shape = RoundedCornerShape(0.5f.gridUnitsAsDp())
        val card = Modifier
            .size(width = 5.5f.gridUnitsAsDp(), height = 7.5f.gridUnitsAsDp())
        Box(contentAlignment = Alignment.Center) {
            Box(
                card.offset(x = (-1.3f).gridUnitsAsDp(), y = (-0.15f).gridUnitsAsDp())
                    .rotate(-14f)
                    .border(0.125f.gridUnitsAsDp(), colors.content, shape),
            )
            Box(
                card.offset(x = 0.9f.gridUnitsAsDp())
                    .clip(shape)
                    .background(colors.background)
                    .border(0.125f.gridUnitsAsDp(), colors.content, shape)
                    .padding(horizontal = 0.4f.gridUnitsAsDp(), vertical = 0.25f.gridUnitsAsDp()),
            ) {
                LightText(Suit.PIK.symbol + TEXT_STYLE, LightTextVariant.Paragraph, modifier = Modifier.align(Alignment.TopStart))
                LightText("Play", LightTextVariant.Copy, maxLines = 1, modifier = Modifier.align(Alignment.Center))
                LightText(
                    Suit.HERZ.symbol + TEXT_STYLE, LightTextVariant.Paragraph,
                    color = suitRed(colors.background), modifier = Modifier.align(Alignment.BottomEnd),
                )
            }
        }
    }
}
