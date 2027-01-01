package app.soulcold.lists

import app.soulcold.subsonic.Playlist

// The kinds of list an SoulCold server makes for its listener, in the order
// they are shown, each with its heading.
enum class SoulColdListGroup(val title: String) {
    ForYou("Made for you"),
    Stations("Radio"),
    Charts("Charts"),
    Years("Years"),
    Genres("Genres"),
    Artists("Artists"),
    Countries("Countries"),
    More("More from SoulCold"),
}

// The group of a list an SoulCold server made for `listener`, or null for any
// other list: the listener's own, someone else's, a smart playlist, and
// Liked Songs, which has a place of its own. A list with no owner counts as
// the listener's. The server says which kind a list is (`octoGroup`); an
// older one does not (`guess`), so its Made for you lists are known by
// `soulcoldList`, and its other read-only lists by the shape of SoulCold's ids:
// stations by "or", decade mixes by their names, the rest as more from
// SoulCold. A server that marks its lists is never guessed at, since
// Navidrome's own ids can have the same shape. Only call it for a server
// that runs SoulCold.
fun soulcoldListGroup(playlist: Playlist, listener: String, guess: Boolean = true): SoulColdListGroup? {
    // An imported or smart playlist sits with the listener's playlists, never in From SoulCold.
    if (playlist.octoImport || playlist.soulcoldSmart) return null
    val owner = playlist.owner.orEmpty()
    if (listener.isNotBlank() && owner.isNotBlank() && !owner.equals(listener, ignoreCase = true)) return null
    playlist.octoGroup?.let { return groupOf(it) }
    if (playlist.soulcoldList == "liked") return null
    if (playlist.soulcoldList != null) return SoulColdListGroup.ForYou
    if (!guess || !playlist.readonly || !isSoulColdListId(playlist.id)) return null
    return when {
        playlist.id.startsWith("or") -> SoulColdListGroup.Stations
        DECADE_MIX.matches(playlist.name) -> SoulColdListGroup.Years
        else -> SoulColdListGroup.More
    }
}

// The lists an SoulCold server made for `listener`, by group in the order the
// groups are shown, groups with none left out. Years show the decades,
// then the single years, each newest first; the others run by name.
fun soulcoldListGroups(playlists: List<Playlist>, listener: String): List<Pair<SoulColdListGroup, List<Playlist>>> {
    val guess = playlists.none { it.octoGroup != null }
    val grouped = playlists.mapNotNull { list -> soulcoldListGroup(list, listener, guess)?.let { it to list } }.groupBy({ it.first }, { it.second })
    return SoulColdListGroup.entries.mapNotNull { group ->
        val lists = grouped[group] ?: return@mapNotNull null
        group to when (group) {
            SoulColdListGroup.Years -> lists.sortedWith(
                compareBy<Playlist> { if (isDecade(it.name)) 0 else 1 }.thenByDescending { yearOf(it.name) }.thenBy { it.name.lowercase() },
            )
            // Made for you and charts keep the order the server gives.
            SoulColdListGroup.ForYou, SoulColdListGroup.Charts -> lists
            else -> lists.sortedBy { it.name.lowercase() }
        }
    }
}

private fun groupOf(word: String): SoulColdListGroup? = when (word) {
    "forYou" -> SoulColdListGroup.ForYou
    "station" -> SoulColdListGroup.Stations
    "chart" -> SoulColdListGroup.Charts
    "decade", "year" -> SoulColdListGroup.Years
    "genre" -> SoulColdListGroup.Genres
    "artist" -> SoulColdListGroup.Artists
    "country" -> SoulColdListGroup.Countries
    "liked" -> null
    else -> SoulColdListGroup.More
}

// SoulCold's own list ids: "og" or "or" and 20 base62 digits.
private fun isSoulColdListId(id: String): Boolean =
    id.length == 22 && (id.startsWith("og") || id.startsWith("or")) && id.all { it.isLetterOrDigit() && it.code < 128 }

private val DECADE_MIX = Regex("""^\d{4}s Mix$""")

// The year a list's name starts with ("1990s Mix", "1994 Mix"), or -1.
private fun yearOf(name: String): Int = name.takeWhile { it.isDigit() }.takeIf { it.length == 4 }?.toInt() ?: -1

private fun isDecade(name: String): Boolean = yearOf(name) >= 0 && name.getOrNull(4) == 's'

