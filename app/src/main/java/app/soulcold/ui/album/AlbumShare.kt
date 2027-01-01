package app.soulcold.ui.album

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.soulcold.design.SoulColdIcons
import app.soulcold.server.ServerControls
import app.soulcold.ui.common.MoreItem
import app.soulcold.ui.server.LocalShareSheet
import app.soulcold.ui.server.ShareRequest
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.StateFlow
import javax.inject.Inject

@HiltViewModel
class AlbumShareViewModel @Inject constructor(private val controls: ServerControls) : ViewModel() {
    val sharing: StateFlow<Boolean> = controls.sharing

    suspend fun serverAlbumId(albumId: String): String? = controls.serverAlbumId(albumId)
}

// "Share" in an album's More menu, for an album that is on a server that
// shares. It shares the server's album, so the link holds all of it.
@Composable
fun albumShareItem(albumId: String, title: String, vm: AlbumShareViewModel = hiltViewModel()): MoreItem? {
    val sharing by vm.sharing.collectAsStateWithLifecycle()
    val serverId by produceState<String?>(null, albumId, sharing) { value = if (sharing) vm.serverAlbumId(albumId) else null }
    val sheet = LocalShareSheet.current
    val id = serverId ?: return null
    return MoreItem("Share", SoulColdIcons.Share) { sheet.show(ShareRequest(listOf(id), title)) }
}
