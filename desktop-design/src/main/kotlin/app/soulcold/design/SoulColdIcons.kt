package app.soulcold.design

import androidx.compose.ui.graphics.vector.ImageVector

// The icons, by the same names the phone app uses, from the same Phosphor
// vector files (tools/icons/make_icons.py). Back, forward and the player's
// open and close are the chevron turned.
object SoulColdIcons {
    private fun sym(file: String) = lazy { loadIcon(file).toImageVector() }

    val Previous by sym("sym_fast_rewind")
    val Next by sym("sym_fast_forward")
    val Play by sym("sym_play_arrow")
    val Pause by sym("sym_pause")
    val Shuffle by sym("sym_shuffle")
    val Repeat by sym("sym_repeat")
    val RepeatOne by sym("sym_repeat_one")
    val SleepTimer by sym("sym_bedtime")
    val Queue by sym("sym_queue_music")
    val VolumeDown by sym("sym_volume_down")
    val VolumeUp by sym("sym_volume_up")
    val Lossless by sym("sym_graphic_eq")
    val Like by sym("sym_favorite")
    val Liked by sym("sym_favorite_filled")
    val More by sym("sym_more_horiz")
    val PlayNext by sym("sym_queue_play_next")
    val AddToQueue by sym("sym_add_to_queue")
    val AddToPlaylist by sym("sym_playlist_add")
    val Rename by sym("sym_edit")
    val Delete by sym("sym_delete")
    val Album by sym("sym_album")
    val Artist by sym("sym_person")
    val Songs by sym("sym_music_note")
    val Genres by sym("sym_genres")
    val Playlists by sym("sym_playlist")
    val Chevron by sym("sym_chevron_right")
    val Cloud by sym("sym_cloud")
    val Check by sym("sym_check")
    val Download by sym("sym_download")
    val Downloading by sym("sym_downloading")
    val Downloaded by sym("sym_download_done")

    // A plus: has the server add a song found online to the library.
    val AddToLibrary by sym("sym_add")

    // The same plus drawn thinner, on things not in the library.
    val NotInLibrary by sym("sym_add_light")
    val Radio by sym("sym_radio")
    val Share by sym("sym_share")
    val Sound by sym("sym_tune")
    val Star by sym("sym_star")
    val StarFilled by sym("sym_star_filled")
    val Lyrics by sym("sym_lyrics")
    val Folder by sym("sym_folder")

    // A folder of playlists, set apart from the music Folders page's glyph.
    val PlaylistFolder by sym("sym_playlist_folder")
    val Sort by sym("sym_sort")
    val Ascending by sym("sym_arrow_upward")
    val Descending by sym("sym_arrow_downward")
    val Info by sym("sym_info")
    // What an error note leads with: filled, a shape of its own beside the
    // info circle, whatever the accent.
    val Error by sym("sym_error_fill")
    val Select by sym("sym_check_circle")
    val Close by sym("sym_close")
    val History by sym("sym_history")
    val Pin by sym("sym_keep")
    // The pin filled: something kept pinned, or kept on top.
    val Pinned by sym("sym_keep_filled")
    val RemoveFromPlaylist by sym("sym_playlist_remove")
    val Playback by sym("sym_play_circle")
    val Appearance by sym("sym_palette")
    val Library by sym("sym_library_music")
    val Search by sym("sym_search")
    val Add by sym("sym_add")
    val Filter by sym("sym_filter_list")
    val Speaker by sym("sym_speaker")
    val Headphones by sym("sym_headphones")
    // SoulCold Connect: the person's devices, a phone and a computer among them.
    val Devices by sym("sym_speaker_group")
    // The sections of Settings and Sound.
    val Servers by sym("sym_servers")
    val System by sym("sym_system")
    val Keyboard by sym("sym_keyboard")
    val Equalizer by sym("sym_equalizer")
    val Loudness by sym("sym_loudness")
    val Balance by sym("sym_balance")
    val Crossfade by sym("sym_crossfade")
    // The family: its page, a member's devices, and an app password.
    val Family by sym("sym_listeners")
    val Device by sym("sym_smartphone")
    val Key by sym("sym_key")
    // A QR code shown for another device.
    val QrCode by sym("sym_qr_code")
    // Copying a link, code or password, and the link beside it.
    val Copy by sym("sym_copy")
    val Link by sym("sym_link")
    // How long a code has left.
    val Timer by sym("sym_timer")
    // Where a join link works: anywhere, or behind a lock until the outside
    // address is set.
    val Globe by sym("sym_globe")
    val Lock by sym("sym_lock")
    val LockOpen by sym("sym_lock_open")
    // Signing out of a server: an arrow leaving a box.
    val SignOut by sym("sym_sign_out")

    // Settings' own cards and sections: songs kept on this computer, keeping
    // a server well, crossfeed between the ears, the mini and full player,
    // a family plan, requests waiting, motion and startup.
    val HardDrive by sym("sym_hard_drive")
    val Wrench by sym("sym_wrench")
    val LeftRight by sym("sym_arrows_left_right")
    val PictureInPicture by sym("sym_picture_in_picture")
    val Enlarge by sym("sym_arrows_out")
    val Plan by sym("sym_identification_card")
    val Hourglass by sym("sym_hourglass")
    val Wave by sym("sym_waves")
    val Power by sym("sym_power")

    // The window's background, what the server is, and SoulCold's own updates.
    val Backdrop by sym("sym_square_half")
    val Database by sym("sym_database")
    val Upgrade by sym("sym_arrow_circle_up")

    // More switches, for a card that holds a few of them.
    val Switches by sym("sym_toggle_right")

    // Back and forward through the pages, and opening the full player: the
    // chevron turned.
    val Back by lazy { loadIcon("sym_chevron_right").toImageVector(mirrored = true) }
    val Forward by lazy { loadIcon("sym_chevron_right").toImageVector() }
    val Expand by lazy { loadIcon("sym_chevron_right").toImageVector(rotation = -90f) }
    val Collapse by lazy { loadIcon("sym_chevron_right").toImageVector(rotation = 90f) }

    // The arrow the phone goes back with: the sign-in's main button draws it
    // turned round.
    val ArrowBack by sym("sym_arrow_back")

    // Beside a word that changes to another when pressed.
    val UpDown by sym("sym_carets_up_down")

    // Home, settings, a password shown or hidden, and the window's own
    // buttons for the title bar drawn by the app.
    val Home by sym("sym_home")
    val Settings by sym("sym_settings")
    val Reveal by sym("sym_visibility")
    val Conceal by sym("sym_visibility_off")
    val Minimize by sym("sym_minimize")
    val Maximize by sym("sym_maximize")
    val Restore by sym("sym_restore")
}

// Every icon by name, so a test can load them all.
val allIcons: List<Pair<String, () -> ImageVector>> = listOf(
    "Previous" to { SoulColdIcons.Previous }, "Next" to { SoulColdIcons.Next }, "Play" to { SoulColdIcons.Play },
    "Pause" to { SoulColdIcons.Pause }, "Shuffle" to { SoulColdIcons.Shuffle }, "Repeat" to { SoulColdIcons.Repeat },
    "RepeatOne" to { SoulColdIcons.RepeatOne }, "SleepTimer" to { SoulColdIcons.SleepTimer }, "Queue" to { SoulColdIcons.Queue },
    "VolumeDown" to { SoulColdIcons.VolumeDown }, "VolumeUp" to { SoulColdIcons.VolumeUp },
    "Lossless" to { SoulColdIcons.Lossless }, "Like" to { SoulColdIcons.Like }, "Liked" to { SoulColdIcons.Liked },
    "More" to { SoulColdIcons.More }, "PlayNext" to { SoulColdIcons.PlayNext }, "AddToQueue" to { SoulColdIcons.AddToQueue },
    "AddToPlaylist" to { SoulColdIcons.AddToPlaylist }, "Rename" to { SoulColdIcons.Rename },
    "Delete" to { SoulColdIcons.Delete }, "Album" to { SoulColdIcons.Album }, "Artist" to { SoulColdIcons.Artist },
    "Songs" to { SoulColdIcons.Songs }, "Genres" to { SoulColdIcons.Genres }, "Playlists" to { SoulColdIcons.Playlists },
    "Chevron" to { SoulColdIcons.Chevron }, "Cloud" to { SoulColdIcons.Cloud }, "Check" to { SoulColdIcons.Check },
    "Download" to { SoulColdIcons.Download }, "Downloading" to { SoulColdIcons.Downloading },
    "Downloaded" to { SoulColdIcons.Downloaded }, "AddToLibrary" to { SoulColdIcons.AddToLibrary },
    "NotInLibrary" to { SoulColdIcons.NotInLibrary }, "Radio" to { SoulColdIcons.Radio }, "Share" to { SoulColdIcons.Share },
    "Sound" to { SoulColdIcons.Sound }, "Star" to { SoulColdIcons.Star }, "StarFilled" to { SoulColdIcons.StarFilled },
    "Lyrics" to { SoulColdIcons.Lyrics }, "Folder" to { SoulColdIcons.Folder }, "Sort" to { SoulColdIcons.Sort },
    "Ascending" to { SoulColdIcons.Ascending }, "Descending" to { SoulColdIcons.Descending }, "Info" to { SoulColdIcons.Info },
    "Error" to { SoulColdIcons.Error }, "LockOpen" to { SoulColdIcons.LockOpen },
    "Select" to { SoulColdIcons.Select }, "Close" to { SoulColdIcons.Close }, "History" to { SoulColdIcons.History },
    "Pin" to { SoulColdIcons.Pin }, "Pinned" to { SoulColdIcons.Pinned },
    "RemoveFromPlaylist" to { SoulColdIcons.RemoveFromPlaylist }, "Playback" to { SoulColdIcons.Playback },
    "Appearance" to { SoulColdIcons.Appearance }, "Library" to { SoulColdIcons.Library }, "Search" to { SoulColdIcons.Search },
    "Add" to { SoulColdIcons.Add }, "Filter" to { SoulColdIcons.Filter }, "Speaker" to { SoulColdIcons.Speaker },
    "Headphones" to { SoulColdIcons.Headphones }, "Servers" to { SoulColdIcons.Servers }, "System" to { SoulColdIcons.System },
    "Keyboard" to { SoulColdIcons.Keyboard }, "Equalizer" to { SoulColdIcons.Equalizer }, "Loudness" to { SoulColdIcons.Loudness },
    "Balance" to { SoulColdIcons.Balance }, "Crossfade" to { SoulColdIcons.Crossfade }, "Back" to { SoulColdIcons.Back }, "Forward" to { SoulColdIcons.Forward },
    "Expand" to { SoulColdIcons.Expand }, "Collapse" to { SoulColdIcons.Collapse }, "Home" to { SoulColdIcons.Home },
    "Settings" to { SoulColdIcons.Settings }, "Reveal" to { SoulColdIcons.Reveal }, "Conceal" to { SoulColdIcons.Conceal },
    "Minimize" to { SoulColdIcons.Minimize }, "Maximize" to { SoulColdIcons.Maximize }, "Restore" to { SoulColdIcons.Restore },
    "SignOut" to { SoulColdIcons.SignOut }, "HardDrive" to { SoulColdIcons.HardDrive }, "Wrench" to { SoulColdIcons.Wrench },
    "LeftRight" to { SoulColdIcons.LeftRight }, "UpDown" to { SoulColdIcons.UpDown }, "PictureInPicture" to { SoulColdIcons.PictureInPicture }, "Enlarge" to { SoulColdIcons.Enlarge },
    "Plan" to { SoulColdIcons.Plan }, "Hourglass" to { SoulColdIcons.Hourglass }, "Wave" to { SoulColdIcons.Wave }, "Power" to { SoulColdIcons.Power },
    "Backdrop" to { SoulColdIcons.Backdrop }, "Database" to { SoulColdIcons.Database }, "Upgrade" to { SoulColdIcons.Upgrade },
    "Switches" to { SoulColdIcons.Switches }, "ArrowBack" to { SoulColdIcons.ArrowBack },
)
