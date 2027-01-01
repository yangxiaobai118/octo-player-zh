package app.soulcold.desktop.pages

import app.soulcold.i18n.SoulColdStrings
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.layout.FirstBaseline
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.hideFromAccessibility
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import app.soulcold.connection.SignInWords
import app.soulcold.design.Corner
import app.soulcold.design.FocusRing
import app.soulcold.design.HorizonType
import app.soulcold.design.JoinedField
import app.soulcold.design.JoinedRow
import app.soulcold.design.SoulColdColors
import app.soulcold.design.SoulColdIcons
import app.soulcold.design.SoulColdSwitch
import app.soulcold.design.SoulColdTooltip
import app.soulcold.design.ProgressRing
import app.soulcold.design.SchemeWord
import app.soulcold.design.Space
import app.soulcold.design.SwitchSize
import app.soulcold.design.Txt
import app.soulcold.design.crispPainter
import app.soulcold.design.hoverLift
import app.soulcold.subsonic.Scheme

// The joined rows every sign-in form is made of, in the page's panel and in
// a sheet's card: a field, what a hand-over is doing, and the remember
// switch; and where a note under them sits.

// The rows joined in a sheet's own card (the sheet's glass already frosts
// what is behind it), with `notes` under them on the rows' icons and words.
@Composable
internal fun JoinedGroup(notes: @Composable ColumnScope.() -> Unit, rows: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxWidth()) {
        Card(content = rows)
        CompositionLocalProvider(LocalNoteRoom provides JoinedNoteRoom) { Notes(content = notes) }
    }
}

// Notes one under another, with room over them only when one shows.
@Composable
internal fun Notes(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(modifier.fillMaxWidth().roomAboveWhenShown(10.dp), verticalArrangement = Arrangement.spacedBy(Space.S), content = content)
}

// A field with the form's rules: its Optional tag, heard in its name, and
// word to a waiting callout that the person has gone to it.
@Composable
internal fun JoinedFieldRow(
    title: String,
    icon: ImageVector,
    optional: Boolean = false,
    detail: String? = null,
    value: String,
    onChange: (String) -> Unit,
    placeholder: String = "",
    secret: Boolean = false,
    after: (@Composable () -> Unit)? = null,
    onSubmit: () -> Unit,
    focus: FocusRequester? = null,
    readOnly: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val host = LocalCalloutHost.current
    var held by remember { mutableStateOf(false) }
    JoinedField(
        title,
        icon,
        value,
        onChange,
        modifier.onFocusChanged { state ->
            if (state.hasFocus && !held) host?.focus?.taken = true
            held = state.hasFocus
        },
        name = if (optional) SignInWords.optionalName(title) else title,
        placeholder = placeholder,
        secret = secret,
        tag = if (optional) ({ OptionalTag() }) else null,
        detail = detail,
        after = after,
        onSubmit = onSubmit,
        focusRequester = focus,
        readOnly = readOnly,
    )
}

// What a hand-over is doing, with a spinner at its end while it goes on.
@Composable
internal fun JoinedStatusRow(text: String, busy: Boolean) {
    JoinedRow(crispPainter(SoulColdIcons.Device), label = null, lit = false) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Txt(text, HorizonType.value, SoulColdColors.TextPrimary, Modifier.weight(1f), maxLines = 3)
            if (busy) ProgressRing(null)
        }
    }
}

// The quiet last row: a switch's name and the line saying what it does as it
// is set, on the fields' words. The whole row flips it, and is the one stop
// a screen reader hears; the switch sits on the name's line.
@Composable
internal fun JoinedSwitchRow(title: String, description: String, on: Boolean, change: (Boolean) -> Unit) {
    val caps = capsMiddle(FormType.name)
    Column(
        Modifier
            .fillMaxWidth()
            .hoverLift(Corner.RowShape)
            .toggleable(value = on, interactionSource = null, indication = FocusRing(Corner.RowShape), role = Role.Switch, onValueChange = change)
            .padding(start = JoinedWords, end = 18.dp, top = 10.dp, bottom = 11.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Txt(title, FormType.name, SoulColdColors.TextSecondary, Modifier.weight(1f).alignBy(FirstBaseline), maxLines = 2)
            SoulColdSwitch(on, change, Modifier.alignBy { it.measuredHeight / 2 + caps }.focusProperties { canFocus = false }.semantics { hideFromAccessibility() }, size = SwitchSize.Small)
        }
        Txt(description, HorizonType.label, SoulColdColors.TextMuted, Modifier.padding(top = 3.dp), maxLines = twoLines())
    }
}

// The scheme of a typed address, at its line's end (see SchemeWord). A click
// switches between https and http. Not `enabled`, it only shows the scheme.
@Composable
internal fun JoinedScheme(address: String, scheme: Scheme, onClick: () -> Unit, enabled: Boolean = true) {
    if (address.isBlank()) return
    val secure = scheme == Scheme.Https
    val says = if (secure) SoulColdStrings.t("signin.desktop.scheme_secure") else SoulColdStrings.t("signin.desktop.scheme_open")
    SoulColdTooltip(if (secure) SoulColdStrings.t("signin.desktop.switch_http") else SoulColdStrings.t("signin.desktop.switch_https")) {
        SchemeWord(
            scheme.word,
            carets = crispPainter(SoulColdIcons.UpDown),
            changes = enabled,
            press = Modifier
                .focusProperties { canFocus = false }
                .pointerHoverIcon(if (enabled) PointerIcon.Hand else PointerIcon.Default)
                .clickable(enabled = enabled, interactionSource = null, indication = null, role = Role.Button, onClick = onClick)
                .semantics { contentDescription = says },
        )
    }
}

// Where the rows' words start, past their icons; and where a note under the
// panel sits, its glyph on the icons and its words on the words.
private val JoinedWords = 52.dp
internal val JoinedNoteRoom = NoteRoom(inset = 20.dp, gap = 16.dp)
