package app.soulcold.desktop.system

import app.soulcold.desktop.server.Accounts
import app.soulcold.diagnostics.crash.ClientOpen
import app.soulcold.diagnostics.crash.CrashClients

class DesktopCrashClients(private val accounts: Accounts) : CrashClients {
    override suspend fun open(serverId: String): ClientOpen = accounts.crashClient(serverId)
}
