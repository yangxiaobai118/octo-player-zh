package app.soulcold.player

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.FirstBaseline
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.soulcold.design.AccentButton
import app.soulcold.design.ButtonSize
import app.soulcold.design.GlassInput
import app.soulcold.design.GlassSheet
import app.soulcold.design.GlazeButton
import app.soulcold.design.SoulColdColors
import app.soulcold.design.SoulColdDuration
import app.soulcold.design.SoulColdIcons
import app.soulcold.design.SoulColdInk
import app.soulcold.design.SoulColdType
import app.soulcold.design.SelectedFill
import app.soulcold.design.SheetFill
import app.soulcold.design.Spinner
import app.soulcold.design.motionScale
import app.soulcold.design.soulcoldTween
import app.soulcold.server.OutsideAdd
import app.soulcold.server.refusalNote
import app.soulcold.server.songFixIssues
import app.soulcold.songfix.SongFixSheetState
import app.soulcold.songfix.SongFixSubmitKind
import app.soulcold.songfix.SongFixWords
import app.soulcold.subsonic.FixIssue
import app.soulcold.subsonic.PLAYS_FROM_STREAM
import app.soulcold.subsonic.PutBackInfo
import app.soulcold.subsonic.STREAM_VERSION_AUTO
import app.soulcold.subsonic.StreamVersion
import app.soulcold.subsonic.StreamVersionPlaying
import app.soulcold.subsonic.WrongVersionKind
import app.soulcold.ui.common.AnswerButtons
import app.soulcold.ui.common.FormDivider
import app.soulcold.ui.common.FormError
import app.soulcold.ui.common.FormGroupCard
import app.soulcold.ui.common.FormNote
import app.soulcold.ui.common.LocalHaze
import app.soulcold.ui.common.MoreBelow
import app.soulcold.ui.common.QuietButton
import app.soulcold.ui.common.QuietButtonInset
import app.soulcold.ui.common.softScrollEdges
import app.soulcold.ui.menu.SongMenuState
import app.soulcold.versions.StreamVersionWords
import app.soulcold.versions.StreamVersionsSheetState
import kotlin.math.roundToInt

private val FixRowShape = RoundedCornerShape(14.dp)
private val ChipShape = RoundedCornerShape(50)
private val FixMarkSlot = 18.dp
private val FixNoteStyle = SoulColdType.caption.copy(fontWeight = FontWeight.SemiBold)

@Composable
fun SongFixHost(menu: SongMenuState, model: SongFixViewModel = hiltViewModel()) {
    val asked = menu.fixFor
    LaunchedEffect(asked) {
        if (asked != null) {
            model.open(asked)
            menu.fixTaken()
        }
    }
    val state by model.state.collectAsStateWithLifecycle()
    val shown by model.shown.collectAsStateWithLifecycle()
    val lyricsTarget by model.lyricsTarget.collectAsStateWithLifecycle()
    val metadataBusy by model.metadataBusy.collectAsStateWithLifecycle()
    val metadataNotice by model.metadataNotice.collectAsStateWithLifecycle()

    GlassSheet(
        visible = state !is SongFixSheetState.Closed,
        onDismiss = model::close,
        tall = true,
        scrolls = false,
    ) {
        SongFixPanel(
            sheet = shown,
            metadataBusy = metadataBusy,
            metadataNotice = metadataNotice,
            model = model,
        )
    }
    LyricsChooserForSongPanel(
        song = lyricsTarget,
        backdrop = LocalHaze.current,
        onDismiss = model::closeLyricsChooser,
    )
}

@Composable
private fun SongFixPanel(
    sheet: SongFixSheetState,
    metadataBusy: Boolean,
    metadataNotice: String?,
    model: SongFixViewModel,
) {
    val target = sheet.target ?: return
    val side = Modifier.padding(horizontal = 16.dp)
    val motion = motionScale()
    val cap = rememberCapHeightPx(SoulColdType.section)
    Column(
        Modifier
            .fillMaxWidth()
            .animateContentSize(soulcoldTween(motion, SoulColdDuration.Card))
            .padding(top = 4.dp),
    ) {
        Row(side.padding(start = 4.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                SongFixWords.TITLE,
                style = SoulColdType.section,
                color = SoulColdColors.TextPrimary,
                modifier = Modifier
                    .weight(1f)
                    .alignBy { capMiddle(it[FirstBaseline].toFloat(), cap).roundToInt() }
                    .semantics { heading() },
            )
            Box(Modifier.alignBy { it.measuredHeight / 2 }) {
                QuietButton(SongFixWords.DONE, model::close)
            }
        }
        Text(
            SongFixWords.songLine(target.title, target.artist),
            style = SoulColdType.formDescription,
            color = SoulColdColors.TextSecondary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = side.padding(start = 4.dp, top = 2.dp, bottom = if (sheet is SongFixSheetState.Chooser) 2.dp else 10.dp),
        )
        if (sheet is SongFixSheetState.Chooser) {
            Text(
                SongFixWords.SUBTITLE,
                style = SoulColdType.caption,
                color = SoulColdColors.TextMuted,
                modifier = side.padding(start = 4.dp, bottom = 10.dp),
            )
        }
        val scroll = rememberScrollState()
        Box(Modifier.weight(1f, fill = false)) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .softScrollEdges(scroll)
                    .verticalScroll(scroll)
                    .padding(bottom = 12.dp),
            ) {
                SongFixBody(
                    sheet = sheet,
                    metadataBusy = metadataBusy,
                    metadataNotice = metadataNotice,
                    model = model,
                    side = side,
                )
            }
            MoreBelow(scroll, Modifier.align(Alignment.BottomCenter), veil = SheetFill)
        }
        SongFixFooter(sheet = sheet, model = model)
    }
}

@Composable
private fun SongFixBody(
    sheet: SongFixSheetState,
    metadataBusy: Boolean,
    metadataNotice: String?,
    model: SongFixViewModel,
    side: Modifier,
) {
    when (sheet) {
        SongFixSheetState.Closed -> Unit
        is SongFixSheetState.Offline -> {
            FormNote(SongFixWords.OFFLINE, side)
            Box(side.padding(start = 16.dp, top = 6.dp).offset(x = -QuietButtonInset)) {
                QuietButton(SongFixWords.TRY_AGAIN, model::retry)
            }
        }
        is SongFixSheetState.Loading -> {
            Row(
                side.padding(horizontal = 12.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Spinner(size = 16.dp, color = SoulColdColors.TextSecondary)
                Text(SongFixWords.LOADING, style = SoulColdType.bodySmall, color = SoulColdColors.TextSecondary)
            }
        }
        is SongFixSheetState.LoadFailed -> {
            FormError(sheet.message, side)
            if (sheet.retryable) {
                Box(side.padding(start = 16.dp, top = 6.dp).offset(x = -QuietButtonInset)) {
                    QuietButton(SongFixWords.TRY_AGAIN, model::retry)
                }
            }
        }
        is SongFixSheetState.StreamVersions -> StreamVersionsSection(sheet = sheet, model = model, side = side)
        is SongFixSheetState.Chooser -> ChooserSection(
            sheet = sheet,
            metadataBusy = metadataBusy,
            metadataNotice = metadataNotice,
            model = model,
            side = side,
        )
        is SongFixSheetState.Working -> WorkingSection(sheet = sheet, side = side)
        is SongFixSheetState.ManualPick -> {
            Row(
                side.padding(horizontal = 12.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Spinner(size = 16.dp, color = SoulColdColors.TextSecondary)
                Text(SongFixWords.MANUAL_PICK_OPENING, style = SoulColdType.bodySmall, color = SoulColdColors.TextSecondary)
            }
        }
        is SongFixSheetState.RequestSent -> {
            StatusCard(
                title = SongFixWords.REQUEST_SENT_TITLE,
                detail = sheet.snapshot.detail?.takeIf(String::isNotBlank) ?: SongFixWords.REQUEST_SENT_DETAIL,
                icon = SoulColdIcons.Check,
                side = side,
            )
        }
        is SongFixSheetState.Done -> {
            StatusCard(
                title = if (sheet.wasPutBack) SongFixWords.PUT_BACK_DONE else SongFixWords.DONE_TITLE,
                detail = sheet.snapshot.detail?.takeIf(String::isNotBlank) ?: SongFixWords.DONE_DETAIL,
                icon = SoulColdIcons.Check,
                side = side,
            )
        }
        is SongFixSheetState.NotFound -> {
            StatusCard(
                title = SongFixWords.NOT_FOUND_TITLE,
                detail = sheet.snapshot.detail?.takeIf(String::isNotBlank) ?: SongFixWords.NOT_FOUND_DETAIL,
                icon = SoulColdIcons.Info,
                side = side,
            )
        }
        is SongFixSheetState.Failed -> {
            FormError(sheet.message, side)
            FormNote(SongFixWords.FAILED_DETAIL, side)
        }
    }
}

@Composable
private fun ChooserSection(
    sheet: SongFixSheetState.Chooser,
    metadataBusy: Boolean,
    metadataNotice: String?,
    model: SongFixViewModel,
    side: Modifier,
) {
    sheet.putBack?.let { info ->
        PutBackCard(
            info = info,
            enabled = sheet.canPutBack,
            loading = sheet.submitting && sheet.submittingKind == SongFixSubmitKind.PutBack,
            onPutBack = model::putBack,
            modifier = side.padding(bottom = 14.dp),
        )
    }

    sheet.options.roleReason?.takeIf(String::isNotBlank)?.let { reason ->
        FormNote(reason, side.padding(bottom = 12.dp))
    }

    if (!sheet.hasAnyAction) {
        if (sheet.options.roleReason.isNullOrBlank()) {
            FormNote(SongFixWords.NOTHING_AVAILABLE, side)
        }
        return
    }

    val mode by model.outsideMusic.collectAsStateWithLifecycle()
    if (!mode.savesOutside) FormNote(refusalNote(mode, OutsideAdd.None), side.padding(bottom = 12.dp))
    val issues = songFixIssues(
        mode.savesOutside,
        listOf(
            FixIssue.Instrumental,
            FixIssue.WrongVersion,
            FixIssue.QualityGlitch,
            FixIssue.Metadata,
        ),
    )
    FormGroupCard(side) {
        issues.forEachIndexed { index, issue ->
            if (index > 0) FormDivider()
            val enabled = when (issue) {
                FixIssue.Metadata -> !sheet.submitting && (sheet.options.metadataPaths.anyAvailable || sheet.options.canEditMetadata)
                else -> !sheet.submitting && sheet.hasAnyAudioAction
            }
            IssueRow(
                issue = issue,
                selected = sheet.selectedIssue == issue,
                enabled = enabled,
                onClick = { model.selectIssue(issue) },
            )
        }
    }

    if (sheet.showsMismatchChips) {
        Spacer(Modifier.height(14.dp))
        MismatchChips(
            selected = sheet.selectedMismatch,
            enabled = !sheet.submitting,
            onSelect = model::selectMismatch,
            modifier = side,
        )
    }

    if (sheet.showsMetadataPaths) {
        Spacer(Modifier.height(14.dp))
        MetadataActionsCard(
            sheet = sheet,
            busy = metadataBusy,
            notice = metadataNotice,
            onChooseLyrics = model::openLyricsChooser,
            onLookupTags = model::lookUpTags,
            onSwapCover = model::fixCoverArt,
            modifier = side,
        )
    }

    if (sheet.canSubmitRequestFix || (sheet.options.canRequestFix && !sheet.options.canReplace && sheet.isAudioIssue)) {
        Spacer(Modifier.height(12.dp))
        GlassInput(
            value = sheet.requestNote,
            onValueChange = model::updateRequestNote,
            placeholder = SongFixWords.REQUEST_NOTE_HINT,
            modifier = side,
            well = true,
        )
    }

    sheet.errorMessage?.let { error ->
        FormError(error, side.padding(top = 8.dp))
    }
}

@Composable
private fun PutBackCard(
    info: PutBackInfo,
    enabled: Boolean,
    loading: Boolean,
    onPutBack: () -> Unit,
    modifier: Modifier,
) {
    FormGroupCard(modifier) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(SongFixWords.PUT_BACK_TITLE, style = SoulColdType.formName, color = SoulColdColors.TextPrimary)
                Text(
                    SongFixWords.putBackSummary(info),
                    style = SoulColdType.formDescription,
                    color = SoulColdColors.TextSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                info.swappedAt?.takeIf(String::isNotBlank)?.let { swapped ->
                    Text(swapped, style = SoulColdType.caption, color = SoulColdColors.TextMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            GlazeButton(
                text = SongFixWords.PUT_BACK_ACTION,
                onClick = onPutBack,
                enabled = enabled,
                loading = loading,
                size = ButtonSize.Medium,
            )
        }
    }
}

@Composable
private fun IssueRow(
    issue: FixIssue,
    selected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val cap = rememberCapHeightPx(SoulColdType.formName)
    Box(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 58.dp)
            .alpha(if (enabled || selected) 1f else SoulColdInk.DisabledAlpha)
            .clip(FixRowShape)
            .then(if (selected) Modifier.background(SoulColdColors.AccentSelected, FixRowShape) else Modifier)
            .clickable(enabled = enabled, role = Role.RadioButton, onClick = onClick)
            .semantics(mergeDescendants = true) { this.selected = selected },
        contentAlignment = Alignment.CenterStart,
    ) {
        SelectedFill(selected) {
            Row(
                Modifier.padding(horizontal = 16.dp, vertical = 11.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Column(Modifier.weight(1f).alignBy { capMiddle(it[FirstBaseline].toFloat(), cap).roundToInt() }) {
                    Text(SongFixWords.issueTitle(issue), style = SoulColdType.formName, color = SoulColdColors.TextPrimary)
                    Text(
                        SongFixWords.issueDetail(issue),
                        style = SoulColdType.formDescription,
                        color = SoulColdColors.TextSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 2.dp),
                    )
                }
                Box(Modifier.size(FixMarkSlot).alignBy { it.measuredHeight / 2 }, contentAlignment = Alignment.Center) {
                    if (selected) {
                        Icon(
                            painterResource(SoulColdIcons.Check),
                            contentDescription = null,
                            tint = SoulColdColors.TextPrimary,
                            modifier = Modifier.size(FixMarkSlot),
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MismatchChips(
    selected: WrongVersionKind?,
    enabled: Boolean,
    onSelect: (WrongVersionKind?) -> Unit,
    modifier: Modifier,
) {
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            SongFixWords.MISMATCH_PROMPT,
            style = SoulColdType.caption.copy(fontWeight = FontWeight.SemiBold),
            color = SoulColdColors.TextSecondary,
            modifier = Modifier.padding(start = 4.dp),
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            WrongVersionKind.entries.forEach { kind ->
                val isSelected = selected == kind
                Box(
                    Modifier
                        .clip(ChipShape)
                        .background(if (isSelected) SoulColdColors.AccentSelected else SoulColdColors.SurfaceRaised, ChipShape)
                        .border(
                            width = 1.dp,
                            color = if (isSelected) Color.Transparent else SoulColdColors.TextPrimary.copy(alpha = 0.12f),
                            shape = ChipShape,
                        )
                        .clickable(enabled = enabled, role = Role.RadioButton) {
                            onSelect(if (isSelected) null else kind)
                        }
                        .semantics { this.selected = isSelected }
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                ) {
                    SelectedFill(isSelected) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            if (isSelected) {
                                Icon(
                                    painterResource(SoulColdIcons.Check),
                                    contentDescription = null,
                                    tint = SoulColdColors.TextPrimary,
                                    modifier = Modifier.size(14.dp),
                                )
                            }
                            Text(
                                SongFixWords.mismatchLabel(kind),
                                style = SoulColdType.caption.copy(fontWeight = FontWeight.SemiBold),
                                color = SoulColdColors.TextPrimary,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MetadataActionsCard(
    sheet: SongFixSheetState.Chooser,
    busy: Boolean,
    notice: String?,
    onChooseLyrics: () -> Unit,
    onLookupTags: () -> Unit,
    onSwapCover: () -> Unit,
    modifier: Modifier,
) {
    val paths = sheet.options.metadataPaths
    val rows = buildList<Triple<Int, String, () -> Unit>> {
        if (paths.canChooseLyrics) add(Triple(SoulColdIcons.Lyrics, SongFixWords.ACTION_CHOOSE_LYRICS, onChooseLyrics))
        if (paths.canLookupTags) add(Triple(SoulColdIcons.Rename, SongFixWords.ACTION_LOOKUP_TAGS, onLookupTags))
        if (paths.canSwapCover) add(Triple(SoulColdIcons.Album, SongFixWords.ACTION_SWAP_COVER, onSwapCover))
    }
    Column(modifier.fillMaxWidth()) {
        if (rows.isEmpty()) {
            FormNote(SongFixWords.NOTHING_AVAILABLE)
        } else {
            FormGroupCard {
                rows.forEachIndexed { index, (icon, label, action) ->
                    if (index > 0) FormDivider()
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
                            .alpha(if (busy) SoulColdInk.DisabledAlpha else 1f)
                            .clickable(enabled = !busy, role = Role.Button, onClick = action)
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Icon(painterResource(icon), contentDescription = null, tint = SoulColdColors.TextSecondary, modifier = Modifier.size(20.dp))
                        Text(label, style = SoulColdType.formName, color = SoulColdColors.TextPrimary, modifier = Modifier.weight(1f))
                        if (busy) {
                            Spinner(size = 16.dp, color = SoulColdColors.TextSecondary)
                        } else {
                            Icon(painterResource(SoulColdIcons.Chevron), contentDescription = null, tint = SoulColdColors.TextMuted, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
        notice?.let { FormNote(it) }
    }
}

@Composable
private fun WorkingSection(sheet: SongFixSheetState.Working, side: Modifier) {
    FormGroupCard(side) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Spinner(size = 20.dp, color = SoulColdColors.Accent)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    sheet.snapshot.stageText?.takeIf(String::isNotBlank) ?: SongFixWords.WORKING_DEFAULT,
                    style = SoulColdType.formName,
                    color = SoulColdColors.TextPrimary,
                )
                SongFixWords.candidateProgress(sheet.snapshot.candidateIndex, sheet.snapshot.candidateTotal)?.let { progress ->
                    Text(progress, style = SoulColdType.formDescription, color = SoulColdColors.TextSecondary)
                }
            }
        }
    }
    if (sheet.connectionLost) {
        FormNote(SongFixWords.CONNECTION_LOST_POLLING, side)
    }
}

@Composable
private fun StatusCard(title: String, detail: String, icon: Int, side: Modifier) {
    FormGroupCard(side) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(painterResource(icon), contentDescription = null, tint = SoulColdColors.Accent, modifier = Modifier.padding(top = 2.dp).size(20.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(title, style = SoulColdType.formName, color = SoulColdColors.TextPrimary)
                Text(detail, style = SoulColdType.formDescription, color = SoulColdColors.TextSecondary)
            }
        }
    }
}

@Composable
private fun StreamVersionsSection(sheet: SongFixSheetState.StreamVersions, model: SongFixViewModel, side: Modifier) {
    when (val versions = sheet.versions) {
        StreamVersionsSheetState.Closed -> Unit
        is StreamVersionsSheetState.Looking -> {
            Row(
                side.padding(horizontal = 12.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Spinner(size = 16.dp, color = SoulColdColors.TextSecondary)
                Text(StreamVersionWords.LOOKING, style = SoulColdType.bodySmall, color = SoulColdColors.TextSecondary)
            }
        }
        is StreamVersionsSheetState.CouldNotReach -> {
            FormError(StreamVersionWords.stateLine(versions).orEmpty(), side)
            Box(side.padding(start = 16.dp, top = 4.dp).offset(x = -QuietButtonInset)) {
                QuietButton(StreamVersionWords.TRY_AGAIN, model::retry)
            }
        }
        is StreamVersionsSheetState.Unavailable -> FormError(versions.message, side)
        is StreamVersionsSheetState.Shown -> {
            versions.playing?.let { playing ->
                FixSectionTitle(StreamVersionWords.PLAYING_NOW, side)
                FixPlayingVersionRow(playing, StreamVersionWords.playingNote(playing, versions.answer.heardVideoId), side)
            }
            if (versions.picksOpen) {
                FixSectionTitle(StreamVersionWords.OTHER_VERSIONS, side)
                versions.notice?.let { FormNote(it, side.padding(bottom = 8.dp)) }
                versions.emptyText?.let { FormNote(it, side) }
                if (versions.rows.isNotEmpty()) {
                    FormGroupCard(side) {
                        versions.rows.forEachIndexed { index, version ->
                            if (index > 0) FormDivider()
                            FixVersionRow(
                                version = version,
                                checking = versions.checking == version.videoId,
                                refusal = versions.refusal.takeIf { versions.refused == version.videoId },
                                enabled = versions.checking == null,
                                onClick = { model.pickStreamVersion(version.videoId) },
                            )
                        }
                    }
                }
            } else {
                versions.notice?.let { FormNote(it, side) }
            }
            val options = sheet.options
            if (options == null || options.metadataPaths.canChooseLyrics) {
                Box(side.padding(start = 12.dp, top = 8.dp).offset(x = -QuietButtonInset)) {
                    QuietButton(SongFixWords.WRONG_LYRICS_LINK, model::openLyricsChooser)
                }
            }
        }
    }
}

@Composable
private fun FixPlayingVersionRow(playing: StreamVersionPlaying, note: String, modifier: Modifier) {
    val detail = StreamVersionWords.rowDetail(playing.channel, playing.duration, playing.kind)
    val cap = rememberCapHeightPx(SoulColdType.bodySmall)
    Box(
        modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clip(FixRowShape)
            .background(SoulColdColors.AccentSelected, FixRowShape)
            .semantics(mergeDescendants = true) { stateDescription = StreamVersionWords.PLAYING_NOW },
        contentAlignment = Alignment.CenterStart,
    ) {
        SelectedFill {
            Row(Modifier.padding(horizontal = 16.dp, vertical = 10.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Column(Modifier.weight(1f).alignBy { capMiddle(it[FirstBaseline].toFloat(), cap).roundToInt() }) {
                    Text(playing.title ?: playing.videoId, style = SoulColdType.bodySmall, color = SoulColdColors.TextPrimary, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    if (detail.isNotEmpty()) Text(detail, style = SoulColdType.caption, color = SoulColdColors.TextMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(note, style = FixNoteStyle, color = SoulColdColors.TextSecondary, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
                Box(Modifier.size(FixMarkSlot).alignBy { it.measuredHeight / 2 }, contentAlignment = Alignment.Center) {
                    Icon(painterResource(SoulColdIcons.Check), contentDescription = null, tint = SoulColdColors.TextPrimary, modifier = Modifier.size(FixMarkSlot))
                }
            }
        }
    }
}

@Composable
private fun FixVersionRow(
    version: StreamVersion,
    checking: Boolean,
    refusal: String?,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val detail = StreamVersionWords.rowDetail(version.channel, version.duration, version.kind)
    val cap = rememberCapHeightPx(SoulColdType.bodySmall)
    Box(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .alpha(if (enabled || checking) 1f else SoulColdInk.DisabledAlpha)
            .clip(FixRowShape)
            .clickable(enabled = enabled, role = Role.Button, onClickLabel = SongFixWords.TITLE, onClick = onClick),
        contentAlignment = Alignment.CenterStart,
    ) {
        Row(Modifier.padding(horizontal = 16.dp, vertical = 10.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(Modifier.weight(1f).alignBy { capMiddle(it[FirstBaseline].toFloat(), cap).roundToInt() }) {
                Text(version.title, style = SoulColdType.bodySmall, color = SoulColdColors.TextPrimary, maxLines = 2, overflow = TextOverflow.Ellipsis)
                if (checking) {
                    Text(StreamVersionWords.CHECKING, style = SoulColdType.caption, color = SoulColdColors.TextSecondary, maxLines = 1)
                } else if (detail.isNotEmpty()) {
                    Text(detail, style = SoulColdType.caption, color = SoulColdColors.TextMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                refusal?.let { Text(it, style = SoulColdType.caption, color = SoulColdColors.ErrorWords, modifier = Modifier.padding(top = 2.dp)) }
            }
            Box(Modifier.size(FixMarkSlot).alignBy { it.measuredHeight / 2 }, contentAlignment = Alignment.Center) {
                if (checking) Spinner(size = FixMarkSlot, color = SoulColdColors.TextSecondary)
            }
        }
    }
}

@Composable
private fun FixSectionTitle(text: String, modifier: Modifier) {
    Text(
        text,
        style = SoulColdType.formGroup,
        color = SoulColdColors.TextPrimary,
        modifier = modifier.padding(start = 4.dp, end = 14.dp, top = 16.dp, bottom = 8.dp).semantics { heading() },
    )
}

@Composable
private fun SongFixFooter(sheet: SongFixSheetState, model: SongFixViewModel) {
    when (sheet) {
        SongFixSheetState.Closed,
        is SongFixSheetState.Loading,
        is SongFixSheetState.Offline,
        is SongFixSheetState.LoadFailed,
        is SongFixSheetState.ManualPick,
        -> Unit
        is SongFixSheetState.StreamVersions -> {
            val shown = sheet.versions as? StreamVersionsSheetState.Shown ?: return
            if (shown.answer.playsFrom != PLAYS_FROM_STREAM) return
            StickyFooterFrame {
                Text(StreamVersionWords.NOTE, style = SoulColdType.caption, color = SoulColdColors.TextSecondary)
                if (shown.canUndo) {
                    Row(Modifier.offset(x = -QuietButtonInset), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        QuietButton(StreamVersionWords.GO_BACK, enabled = shown.checking == null, onClick = model::undoStreamVersion)
                        if (shown.checking == STREAM_VERSION_AUTO) Spinner(size = FixMarkSlot, color = SoulColdColors.TextSecondary)
                    }
                    if (shown.refused == STREAM_VERSION_AUTO) {
                        shown.refusal?.let { Text(it, style = SoulColdType.caption, color = SoulColdColors.ErrorWords) }
                    }
                }
            }
        }
        is SongFixSheetState.Chooser -> {
            StickyFooterFrame {
                when {
                    sheet.options.canReplace -> {
                        AccentButton(
                            text = SongFixWords.FIND_AND_REPLACE,
                            onClick = model::findAndReplace,
                            enabled = sheet.canSubmitReplace,
                            loading = sheet.submitting && sheet.submittingKind == SongFixSubmitKind.Replace,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        if (sheet.options.canPickManually) {
                            GlazeButton(
                                text = SongFixWords.PICK_MANUALLY,
                                onClick = model::pickManually,
                                enabled = sheet.canSubmitManualPick,
                                loading = sheet.submitting && sheet.submittingKind == SongFixSubmitKind.ManualPick,
                                size = ButtonSize.Medium,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                    sheet.options.canRequestFix -> {
                        AccentButton(
                            text = SongFixWords.REQUEST_FIX,
                            onClick = model::requestFix,
                            enabled = sheet.canSubmitRequestFix,
                            loading = sheet.submitting && sheet.submittingKind == SongFixSubmitKind.RequestFix,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    sheet.options.canPickManually -> {
                        GlazeButton(
                            text = SongFixWords.PICK_MANUALLY,
                            onClick = model::pickManually,
                            enabled = sheet.canSubmitManualPick,
                            loading = sheet.submitting && sheet.submittingKind == SongFixSubmitKind.ManualPick,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    else -> {
                        GlazeButton(
                            text = SongFixWords.CLOSE,
                            onClick = model::close,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
        }
        is SongFixSheetState.Working -> {
            StickyFooterFrame {
                GlazeButton(
                    text = SongFixWords.CLOSE,
                    onClick = model::close,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
        is SongFixSheetState.RequestSent,
        is SongFixSheetState.Done,
        -> {
            StickyFooterFrame {
                AccentButton(
                    text = SongFixWords.DONE,
                    onClick = model::close,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
        is SongFixSheetState.NotFound -> {
            StickyFooterFrame {
                if (sheet.options.canPickManually) {
                    AnswerButtons(
                        first = { mod -> GlazeButton(SongFixWords.BACK, model::backToChooser, modifier = mod) },
                        second = { mod -> AccentButton(SongFixWords.PICK_MANUALLY, model::pickManually, modifier = mod) },
                    )
                } else {
                    GlazeButton(SongFixWords.BACK, model::backToChooser, modifier = Modifier.fillMaxWidth())
                }
            }
        }
        is SongFixSheetState.Failed -> {
            StickyFooterFrame {
                if (sheet.options.canPickManually) {
                    AnswerButtons(
                        first = { mod -> GlazeButton(SongFixWords.BACK, model::backToChooser, modifier = mod) },
                        second = { mod -> AccentButton(SongFixWords.PICK_MANUALLY, model::pickManually, modifier = mod) },
                    )
                } else {
                    GlazeButton(SongFixWords.BACK, model::backToChooser, modifier = Modifier.fillMaxWidth())
                }
            }
        }
    }
}

@Composable
private fun StickyFooterFrame(content: @Composable () -> Unit) {
    Box(Modifier.fillMaxWidth().height(1.dp).background(SoulColdColors.TextPrimary.copy(alpha = 0.12f)))
    Column(
        Modifier
            .fillMaxWidth()
            .background(SoulColdColors.TextPrimary.copy(alpha = 0.05f))
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        content()
    }
}
