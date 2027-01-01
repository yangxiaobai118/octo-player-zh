package app.soulcold.desktop.sound

import app.soulcold.audio.CrossfeedSettings
import app.soulcold.audio.DspSettings
import app.soulcold.audio.EqSettings
import app.soulcold.audio.ReplayGainSettings
import app.soulcold.playback.FadeCurve
import app.soulcold.sound.EqMode
import app.soulcold.sound.FilterType
import app.soulcold.sound.ReplayGainMode
import app.soulcold.sound.SoundSettings
import app.soulcold.audio.EqFilter as EngineFilter
import app.soulcold.audio.FadeCurve as EngineFadeCurve
import app.soulcold.audio.EqMode as EngineEqMode
import app.soulcold.audio.FilterType as EngineFilterType
import app.soulcold.audio.HeadphoneCorrection as EngineCorrection
import app.soulcold.audio.ReplayGainMode as EngineGainMode
import app.soulcold.sound.EqFilter as SharedFilter

// The phone's sound settings (shared core) as the audio engine takes them.
// The engine does the same maths as the phone, so these only move values
// across, one to one.

fun SoundSettings.engineEq(): EqSettings = EqSettings(
    enabled = eqEnabled,
    mode = when (mode) {
        EqMode.Graphic -> EngineEqMode.GRAPHIC
        EqMode.Parametric -> EngineEqMode.PARAMETRIC
    },
    graphicGains = graphicGains,
    filters = filters.map { it.engine() },
    preampDb = preampDb,
    autoPreamp = autoPreamp,
    correction = correction?.let { EngineCorrection(it.name, it.source, it.preampDb, it.filters.map { f -> f.engine() }) },
)

fun SoundSettings.engineReplayGain(): ReplayGainSettings = ReplayGainSettings(
    mode = when (replayGain) {
        ReplayGainMode.Off -> EngineGainMode.OFF
        ReplayGainMode.Track -> EngineGainMode.TRACK
        ReplayGainMode.Album -> EngineGainMode.ALBUM
        ReplayGainMode.Smart -> EngineGainMode.SMART
    },
    preampDb = replayGainPreampDb,
    fallbackDb = replayGainFallbackDb,
    preventClipping = preventClipping,
)

fun SoundSettings.engineDsp(): DspSettings = DspSettings(
    limiter = limiter,
    balance = balance.coerceIn(-1f, 1f),
    mono = mono,
    crossfeed = CrossfeedSettings(on = crossfeed.on, cutHz = crossfeed.activeCutHz.toFloat(), feedDb = crossfeed.activeFeedDb),
)

fun FadeCurve.engine(): EngineFadeCurve = when (this) {
    FadeCurve.EqualPower -> EngineFadeCurve.EQUAL_POWER
    FadeCurve.Linear -> EngineFadeCurve.LINEAR
    FadeCurve.SCurve -> EngineFadeCurve.S_CURVE
    FadeCurve.EvenLoudness -> EngineFadeCurve.EVEN_LOUDNESS
    FadeCurve.MixOnly -> EngineFadeCurve.MIX_ONLY
}

private fun SharedFilter.engine() = EngineFilter(
    filterType = when (type) {
        FilterType.Peak -> EngineFilterType.PEAK
        FilterType.LowShelf -> EngineFilterType.LOW_SHELF
        FilterType.HighShelf -> EngineFilterType.HIGH_SHELF
    },
    frequency = frequency,
    gainDb = gainDb,
    q = q,
    enabled = enabled,
)
