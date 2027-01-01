package app.soulcold.subsonic

// What an app knows of what the signed-in user may do to an SoulCold server's
// library, from its one read of getLibraryActions.
sealed interface ActionsRead {
    // Not an SoulCold server: nothing to read, nothing is said about fixing.
    data object NotSoulCold : ActionsRead

    // An SoulCold server not yet answered.
    data object NotRead : ActionsRead

    // Asked, and the answer did not come or held no library actions.
    data object Failed : ActionsRead

    data class Read(val actions: LibraryActions) : ActionsRead
}

// The actions when they were read, else null.
val ActionsRead.actionsOrNull: LibraryActions? get() = (this as? ActionsRead.Read)?.actions

// Reads the actions of a server known to be SoulCold. A failure keeps what an
// earlier read gave (`before`) and is Failed when there was none.
suspend fun SubsonicClient.readActions(before: ActionsRead = ActionsRead.NotRead): ActionsRead =
    try {
        libraryActionsOrNull()?.let { ActionsRead.Read(it) } ?: keptAfterFailure(before)
    } catch (e: SubsonicException) {
        keptAfterFailure(before)
    }

// The same, first asking whether the server is SoulCold (it lists
// octoAcquisitions): a server that is not gives NotSoulCold at once, and one that
// cannot be asked keeps `before`.
suspend fun SubsonicClient.readActionsOnSoulCold(before: ActionsRead = ActionsRead.NotRead): ActionsRead =
    when (supportsIfKnown(SOULCOLD_ACQUISITIONS)) {
        false -> ActionsRead.NotSoulCold
        null -> before
        true -> readActions(before)
    }

private fun keptAfterFailure(before: ActionsRead): ActionsRead = if (before is ActionsRead.Read) before else ActionsRead.Failed
