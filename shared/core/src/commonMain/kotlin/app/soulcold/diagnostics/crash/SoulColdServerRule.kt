package app.soulcold.diagnostics.crash

// Whether the server is SoulCold: its status page answered at sign-in, it calls
// itself SoulCold, or it lists an SoulCold extension. The status page only answers at
// home, so away from home the extensions are what tell.
fun isSoulColdServer(probed: Boolean, serverType: String?, extensions: Set<String>): Boolean =
    probed || serverType.equals("octo", ignoreCase = true) || extensions.any { it.startsWith("octo") }

// What the keep-or-send rule reads about a stored server, from the stored list
// alone: its label, whether it is signed in, whether that sign-in is an API key
// and whether it is an SoulCold server by isSoulColdServer.
data class ServerFacts(val label: String, val signedIn: Boolean, val apiKey: Boolean, val soulcold: Boolean)

object CrashRules {
    // A report is kept on the device (never sent automatically) when the switch
    // is off, or its server is missing, signed out, signed in with an API key or
    // not SoulCold.
    fun kept(facts: ServerFacts?, switchOn: Boolean): Boolean =
        !switchOn || facts == null || !facts.signedIn || facts.apiKey || !facts.soulcold

    // The state a new report starts in: kept, or waiting to send.
    fun stateAtCollection(facts: ServerFacts?, switchOn: Boolean): CrashState =
        if (kept(facts, switchOn)) CrashState.Kept else CrashState.Waiting
}
