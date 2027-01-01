package app.soulcold.ui.settings

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.util.Log
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import app.soulcold.design.AccentButton
import app.soulcold.design.ButtonSize
import app.soulcold.design.GlassSheet
import app.soulcold.design.GlazeButton
import app.soulcold.design.SoulColdColors
import app.soulcold.design.SoulColdType
import app.soulcold.design.raisedPanel
import app.soulcold.i18n.LocalSoulColdStrings
import app.soulcold.i18n.SoulColdStrings
import app.soulcold.legal.LegalText
import app.soulcold.ui.common.softScrollEdges
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

internal const val SOULCOLD_LICENSE_ASSET = "soulcold_license.txt"
internal const val SOULCOLD_TRADEMARK_ASSET = "soulcold_trademark.txt"

private val LicensePanelShape = RoundedCornerShape(20.dp)
private val LicenseFade = 28.dp

/** SoulCold's license and its trademark notice, as the sheet shows them. */
internal class SoulColdLegal(val license: String, val trademark: String)

@Volatile
private var cachedSoulColdLegal: SoulColdLegal? = null

// SoulCold Player's full license with its trademark notice under it, scrollable
// and selectable inside a glass sheet matching BugDetailsSheet, with Copy and
// Done pinned below. Until the text is read a quiet line says it is loading.
@Composable
fun SoulColdLicenseSheet(visible: Boolean, onDismiss: () -> Unit) {
    GlassSheet(visible = visible, onDismiss = onDismiss, scrolls = false) {
        val context = LocalContext.current
        val strings = LocalSoulColdStrings.current
        val legal by produceState(initialValue = cachedSoulColdLegal, context) {
            if (value == null) {
                val loaded = withContext(Dispatchers.IO) { readSoulColdLegal(context.applicationContext) }
                cachedSoulColdLegal = loaded
                value = loaded
            }
        }
        val title = strings["about.soulcold_license"]
        val trademarkHeading = strings["about.trademarks"]
        val face = legalFace(LocalDensity.current.fontScale)
        val scroll = rememberScrollState()
        var copied by remember { mutableStateOf(false) }
        LaunchedEffect(copied) {
            if (copied) {
                delay(1800L)
                copied = false
            }
        }
        Column(
            Modifier.padding(horizontal = 20.dp).padding(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                title,
                style = SoulColdType.headline,
                color = SoulColdColors.TextPrimary,
                modifier = Modifier.semantics { heading() },
            )
            Box(Modifier.weight(1f, fill = false)) {
                SelectionContainer {
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .raisedPanel(LicensePanelShape)
                            .softScrollEdges(scroll, fade = LicenseFade)
                            .verticalScroll(scroll)
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                    ) {
                        val shown = legal
                        if (shown == null) {
                            Text(strings["common.loading"], style = SoulColdType.caption, color = SoulColdColors.TextMuted)
                        } else {
                            Text(LegalText.readable(shown.license), style = face, color = SoulColdColors.TextSecondary)
                            Text(
                                trademarkHeading,
                                style = SoulColdType.label,
                                color = SoulColdColors.TextPrimary,
                                modifier = Modifier.padding(top = 20.dp, bottom = 8.dp).semantics { heading() },
                            )
                            Text(LegalText.readable(shown.trademark), style = face, color = SoulColdColors.TextSecondary)
                        }
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                GlazeButton(
                    if (copied) strings["action.copied"] else strings["action.copy"],
                    {
                        val shown = legal ?: return@GlazeButton
                        val ok = runCatching {
                            val clipboard = context.getSystemService(ClipboardManager::class.java) ?: return@runCatching false
                            val text = LegalText.copyText(shown.license, trademarkHeading, shown.trademark)
                            clipboard.setPrimaryClip(ClipData.newPlainText(title, text))
                            true
                        }.getOrDefault(false)
                        if (ok) copied = true
                    },
                    Modifier.weight(1f),
                    enabled = legal != null,
                    size = ButtonSize.Medium,
                )
                AccentButton(strings["action.done"], onDismiss, Modifier.weight(1f), size = ButtonSize.Medium)
            }
        }
    }
}

/** The license's face: monospace at ordinary text sizes, the body face once text is set more than 30% larger. */
internal fun legalFace(fontScale: Float): TextStyle =
    if (LegalText.monospaced(fontScale)) SoulColdType.caption.copy(fontFamily = FontFamily.Monospace) else SoulColdType.caption

internal fun readSoulColdLegal(context: Context): SoulColdLegal = SoulColdLegal(
    license = readLegalAsset(context, SOULCOLD_LICENSE_ASSET)
        ?: SoulColdStrings.t("about.license_fallback", "url" to LegalText.POLYFORM_URL),
    trademark = readLegalAsset(context, SOULCOLD_TRADEMARK_ASSET)?.let(LegalText::trademark)
        ?: SoulColdStrings.t("about.trademark_fallback"),
)

private fun readLegalAsset(context: Context, name: String): String? = try {
    LegalText.lines(context.assets.open(name).bufferedReader().use { it.readText() }).takeIf(String::isNotBlank)
} catch (e: IOException) {
    Log.w("SoulCold", "license: could not read $name: ${e.javaClass.simpleName}")
    null
}
