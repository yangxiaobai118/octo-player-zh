package app.soulcold.di

import app.soulcold.connection.JoinClients
import app.soulcold.connection.ServerClients
import app.soulcold.playback.ServerSwitch
import app.soulcold.playback.SignInSwitch
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

// What the sign-in page signs in and joins through: the app's own switch
// and clients.
@Module
@InstallIn(SingletonComponent::class)
abstract class SignInModule {
    @Binds
    abstract fun signIns(switcher: ServerSwitch): SignInSwitch

    @Binds
    abstract fun joinClients(clients: ServerClients): JoinClients
}
