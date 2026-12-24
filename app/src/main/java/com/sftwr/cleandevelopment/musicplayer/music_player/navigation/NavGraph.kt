package com.sftwr.cleandevelopment.musicplayer.music_player.navigation

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import com.sftwr.cleandevelopment.musicplayer.library.presentation.albums.navigation.albumDetailGraph
import com.sftwr.cleandevelopment.musicplayer.library.presentation.albums.navigation.albumsGraph
import com.sftwr.cleandevelopment.musicplayer.library.presentation.artists.navigation.artistDetailGraph
import com.sftwr.cleandevelopment.musicplayer.library.presentation.artists.navigation.artistsGraph
import com.sftwr.cleandevelopment.musicplayer.library.presentation.drive_mode.navigation.driveModeGraph
import com.sftwr.cleandevelopment.musicplayer.library.presentation.edit.navigation.editTagScreenGraph
import com.sftwr.cleandevelopment.musicplayer.library.presentation.trim.navigation.trimScreenGraph
import com.sftwr.cleandevelopment.musicplayer.library.presentation.permissions.navigation.permissionsGraph
import com.sftwr.cleandevelopment.musicplayer.library.presentation.scan.navigation.scanLibraryGraph
import com.sftwr.cleandevelopment.musicplayer.library.presentation.settings.main.navigation.settingsGraph
import com.sftwr.cleandevelopment.musicplayer.library.presentation.settings.theme.navigation.themePickerGraph
import com.sftwr.cleandevelopment.musicplayer.library.presentation.visualizer.ui.visualizerSelectionGraph
import com.sftwr.cleandevelopment.musicplayer.library.presentation.soundeffect.navigation.soundEffectScreen
import com.sftwr.cleandevelopment.musicplayer.library.presentation.favorites.navigation.favoritesGraph
import com.sftwr.cleandevelopment.musicplayer.library.presentation.folders.navigation.folderDetailGraph
import com.sftwr.cleandevelopment.musicplayer.library.presentation.folders.navigation.foldersGraph
import com.sftwr.cleandevelopment.musicplayer.library.presentation.genres.navigation.genreDetailGraph
import com.sftwr.cleandevelopment.musicplayer.library.presentation.genres.navigation.genresGraph
import com.sftwr.cleandevelopment.musicplayer.library.presentation.home.navigation.homeGraph
import com.sftwr.cleandevelopment.musicplayer.library.presentation.lyrics.ui.LyricManagementScreen
import com.sftwr.cleandevelopment.musicplayer.library.presentation.player.ui.PlayerScreen
import com.sftwr.cleandevelopment.musicplayer.library.presentation.playlist_detail.navigation.playlistDetailGraph
import com.sftwr.cleandevelopment.musicplayer.library.presentation.playlists.navigation.playlistsGraph
import com.sftwr.cleandevelopment.musicplayer.library.presentation.search.navigation.SearchRoute
import com.sftwr.cleandevelopment.musicplayer.library.presentation.song_detail.navigation.SongDetailRoute
import com.sftwr.cleandevelopment.musicplayer.library.presentation.tracks.navigation.TracksRouteKey
import com.sftwr.cleandevelopment.musicplayer.library.presentation.tracks.navigation.tracksGraph
import com.sftwr.cleandevelopment.musicplayer.model.Screen

/**
 * Main application navigation graph hosting all top-level destinations, feature graphs,
 * and type-safe screen routes using Jetpack Compose Navigation.
 */
@Composable
fun AppNavGraph(
    navController: NavHostController,
    modifier: Modifier = Modifier,
    onOpenDrawer: () -> Unit = {}
) {
    NavHost(
        navController = navController,
        startDestination = Screen.Home,
        modifier = modifier
    ) {
        // Home feature navigation graph
        homeGraph(
            onNavigateToPlayer = { songId ->
                navController.navigate(Screen.Player)
            },
            onNavigateToSearch = {
                navController.navigate(Screen.Search)
            },
            onOpenPlaylist = {
                // Legacy callback
            },
            onNavigateToTracks = {
                // Navigate to tracks library screen when card is selected
                navController.navigate(TracksRouteKey)
            },
            onNavigateToAlbums = {
                navController.navigate(Screen.Albums)
            },
            onNavigateToArtists = {
                navController.navigate(Screen.Artists)
            },
            onNavigateToFavorites = {
                navController.navigate(Screen.Favorites)
            },
            onNavigateToFolders = {
                navController.navigate(Screen.Folders)
            },
            onNavigateToGenres = {
                navController.navigate(Screen.Genres)
            },
            onNavigateToPlaylists = {
                navController.navigate(Screen.Playlists)
            },
            onOpenPlaylistDetail = { id, title, typeName ->
                navController.navigate(Screen.PlaylistDetail(id, title, typeName))
            },
            onOpenDrawer = onOpenDrawer
        )

        // Favorites feature navigation graph
        favoritesGraph(
            onBackClick = {
                navController.popBackStack()
            },
            onSearchClick = {
                navController.navigate(Screen.Search)
            },
            onAlbumClick = { albumId, albumTitle ->
                navController.navigate(Screen.AlbumDetail(albumId, albumTitle))
            },
            onArtistClick = { artistName ->
                navController.navigate(Screen.ArtistDetail(artistName))
            },
            onGenreClick = { genreName ->
                navController.navigate(Screen.GenreDetail(genreName))
            },
            onInfoClick = { songId ->
                navController.navigate(Screen.SongDetail(songId))
            },
            onTagEditClick = { songId ->
                navController.navigate(Screen.EditTagScreen(songId))
            }
        )

        // Albums feature navigation graph
        albumsGraph(
            onAlbumClick = { albumId, albumTitle ->
                navController.navigate(Screen.AlbumDetail(albumId, albumTitle))
            },
            onBackClick = {
                navController.popBackStack()
            },
            onSearchClick = {
                navController.navigate(Screen.Search)
            }
        )

        // Artists feature navigation graph
        artistsGraph(
            onArtistClick = { artistName ->
                navController.navigate(Screen.ArtistDetail(artistName))
            },
            onBackClick = {
                navController.popBackStack()
            },
            onSearchClick = {
                navController.navigate(Screen.Search)
            }
        )

        // Folders feature navigation graph
        foldersGraph(
            onFolderClick = { folderPath, folderName ->
                navController.navigate(Screen.FolderDetail(folderPath, folderName))
            },
            onBackClick = {
                navController.popBackStack()
            },
            onSearchClick = {
                navController.navigate(Screen.Search)
            }
        )

        // Genres feature navigation graph
        genresGraph(
            onGenreClick = { genreName ->
                navController.navigate(Screen.GenreDetail(genreName))
            },
            onBackClick = {
                navController.popBackStack()
            },
            onSearchClick = {
                navController.navigate(Screen.Search)
            }
        )

        // Folder Detail feature navigation graph
        folderDetailGraph(
            onBackClick = {
                navController.popBackStack()
            },
            onSearchClick = {
                navController.navigate(Screen.Search)
            },
            onInfoClick = { songId ->
                navController.navigate(Screen.SongDetail(songId))
            },
            onTagEditClick = { songId ->
                navController.navigate(Screen.EditTagScreen(songId))
            }
        )

        // Genre Detail feature navigation graph
        genreDetailGraph(
            onBackClick = {
                navController.popBackStack()
            },
            onSearchClick = {
                navController.navigate(Screen.Search)
            },
            onInfoClick = { songId ->
                navController.navigate(Screen.SongDetail(songId))
            },
            onTagEditClick = { songId ->
                navController.navigate(Screen.EditTagScreen(songId))
            }
        )

        // Album Detail feature navigation graph
        albumDetailGraph(
            onBackClick = {
                navController.popBackStack()
            },
            onSearchClick = {
                navController.navigate(Screen.Search)
            },
            onInfoClick = { songId ->
                navController.navigate(Screen.SongDetail(songId))
            },
            onTagEditClick = { songId ->
                navController.navigate(Screen.EditTagScreen(songId))
            }
        )

        // Artist Detail feature navigation graph
        artistDetailGraph(
            onBackClick = {
                navController.popBackStack()
            },
            onSearchClick = {
                navController.navigate(Screen.Search)
            },
            onAlbumClick = { albumId, albumTitle ->
                navController.navigate(Screen.AlbumDetail(albumId, albumTitle))
            },
            onInfoClick = { songId ->
                navController.navigate(Screen.SongDetail(songId))
            },
            onTagEditClick = { songId ->
                navController.navigate(Screen.EditTagScreen(songId))
            }
        )

        // Playlists feature navigation graph
        playlistsGraph(
            onBackClick = {
                navController.popBackStack()
            },
            onNavigateToSearch = {
                navController.navigate(Screen.Search)
            },
            onOpenPlaylistDetail = { id, title, typeName ->
                navController.navigate(Screen.PlaylistDetail(id, title, typeName))
            }
        )

        // Playlist Detail feature navigation graph
        playlistDetailGraph(
            onBackClick = {
                navController.popBackStack()
            },
            onNavigateToSearch = {
                navController.navigate(Screen.Search)
            },
            onInfoClick = { songId ->
                navController.navigate(Screen.SongDetail(songId))
            },
            onTagEditClick = { songId ->
                navController.navigate(Screen.EditTagScreen(songId))
            }
        )

        // Tracks library feature navigation graph
        tracksGraph(
            onBackClick = {
                navController.popBackStack()
            },
            onNavigateToSearch = {
                navController.navigate(Screen.Search)
            },
            onInfoClick = { songId ->
                navController.navigate(Screen.SongDetail(songId))
            },
            onTagEditClick = { songId ->
                navController.navigate(Screen.EditTagScreen(songId))
            },
            onTrimClick = { songId ->
                navController.navigate(Screen.TrimScreen(songId))
            }
        )

        // Search destination screen route
        composable<Screen.Search> {
            SearchRoute(
                onNavigateBack = {
                    navController.popBackStack()
                },
                onNavigateToPlayer = {
                    navController.navigate(Screen.Player)
                },
                onInfoClick = { songId ->
                    navController.navigate(Screen.SongDetail(songId))
                },
                onTagEditClick = { songId ->
                    navController.navigate(Screen.EditTagScreen(songId))
                },
                onAlbumClick = { albumId, albumTitle ->
                    navController.navigate(Screen.AlbumDetail(albumId, albumTitle))
                },
                onArtistClick = { artistName ->
                    navController.navigate(Screen.ArtistDetail(artistName))
                },
                onGenreClick = { genreName ->
                    navController.navigate(Screen.GenreDetail(genreName))
                },
                onPlaylistClick = { id, title, typeName ->
                    navController.navigate(Screen.PlaylistDetail(id, title, typeName))
                }
            )
        }

        // Full-screen audio player destination route
        composable<Screen.Player> {
            PlayerScreen(
                onBackClick = {
                    navController.popBackStack()
                },
                onNavigateToVisualizerSelection = {
                    navController.navigate(Screen.VisualizerSelection)
                },
                onNavigateToSoundEffect = {
                    navController.navigate(Screen.SoundEffect)
                },
                onNavigateToLyricManagement = {
                    navController.navigate(Screen.LyricManagement)
                }
            )
        }

        // Local lyrics management screen destination route
        composable<Screen.LyricManagement> {
            LyricManagementScreen(
                onBackClick = {
                    navController.popBackStack()
                }
            )
        }

        // Dedicated full-screen Drive Mode destination route
        driveModeGraph(
            onBackClick = {
                navController.popBackStack()
            }
        )

        // Detailed song metadata view destination route
        composable<Screen.SongDetail> {
            SongDetailRoute(
                onBackClick = {
                    navController.popBackStack()
                },
            )
        }

        // Edit tag feature navigation graph
        editTagScreenGraph(
            onBackClick = {
                navController.popBackStack()
            },
        )

        // Audio trim feature navigation graph
        trimScreenGraph(
            onBackClick = {
                navController.popBackStack()
            },
        )

        // Permissions management feature navigation graph
        permissionsGraph(
            onBackClick = {
                navController.popBackStack()
            }
        )

        // Settings feature navigation graph
        settingsGraph(
            onBackClick = {
                navController.popBackStack()
            },
            onNavigateToPermissions = {
                navController.navigate(Screen.Permissions)
            },
            onNavigateToVisualizerSelection = {
                navController.navigate(Screen.VisualizerSelection)
            },
            onNavigateToThemePicker = {
                navController.navigate(Screen.ThemePicker)
            },
            onNavigateToSoundEffect = {
                navController.navigate(Screen.SoundEffect)
            },
            onNavigateToScanLibrary = {
                navController.navigate(Screen.ScanLibrary)
            }
        )

        // Sound effect feature navigation graph
        soundEffectScreen(
            onBackClick = {
                navController.popBackStack()
            }
        )

        // Theme picker feature navigation graph
        themePickerGraph(
            onBackClick = {
                navController.popBackStack()
            }
        )

        // Visualizer selection feature navigation graph
        visualizerSelectionGraph(
            onBackClick = {
                navController.popBackStack()
            }
        )

        // Full-screen Scan Library destination graph
        scanLibraryGraph(
            onBackClick = {
                navController.popBackStack()
            }
        )
    }
}
