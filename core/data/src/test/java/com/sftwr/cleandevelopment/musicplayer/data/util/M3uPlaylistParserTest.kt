package com.sftwr.cleandevelopment.musicplayer.data.util

import com.sftwr.cleandevelopment.musicplayer.domain.model.ExportedPlaylist
import com.sftwr.cleandevelopment.musicplayer.domain.model.ExportedSong
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class M3uPlaylistParserTest {

    @Test
    fun exportToM3u_singlePlaylist_formatsCorrectly() {
        val playlist = ExportedPlaylist(
            name = "Rock Classics",
            createdAt = 1000L,
            tracks = listOf(
                ExportedSong(
                    id = 1L,
                    title = "Bohemian Rhapsody",
                    artist = "Queen",
                    album = "A Night at the Opera",
                    albumId = 10L,
                    duration = 354000L,
                    size = 5000000L,
                    path = "/storage/emulated/0/Music/Queen - Bohemian Rhapsody.mp3"
                ),
                ExportedSong(
                    id = 2L,
                    title = "Back in Black",
                    artist = "AC/DC",
                    album = "Back in Black",
                    albumId = 20L,
                    duration = 255000L,
                    size = 4000000L,
                    path = "/storage/emulated/0/Music/ACDC - Back in Black.mp3"
                )
            )
        )

        val m3uOutput = M3uPlaylistParser.exportToM3u(listOf(playlist))

        assertTrue(m3uOutput.startsWith("#EXTM3U"))
        assertTrue(m3uOutput.contains("#EXTPLAYLIST:Rock Classics"))
        assertTrue(m3uOutput.contains("#EXTINF:354,Queen - Bohemian Rhapsody"))
        assertTrue(m3uOutput.contains("/storage/emulated/0/Music/Queen - Bohemian Rhapsody.mp3"))
        assertTrue(m3uOutput.contains("#EXTINF:255,AC/DC - Back in Black"))
        assertTrue(m3uOutput.contains("/storage/emulated/0/Music/ACDC - Back in Black.mp3"))
    }

    @Test
    fun exportToM3u_multiplePlaylists_formatsAllSections() {
        val playlist1 = ExportedPlaylist(
            name = "Rock",
            createdAt = 1000L,
            tracks = listOf(
                ExportedSong(
                    id = 1L,
                    title = "Song 1",
                    artist = "Artist 1",
                    album = "Album 1",
                    albumId = 10L,
                    duration = 180000L,
                    size = 3000000L,
                    path = "/storage/Music/song1.mp3"
                )
            )
        )
        val playlist2 = ExportedPlaylist(
            name = "Pop",
            createdAt = 2000L,
            tracks = listOf(
                ExportedSong(
                    id = 2L,
                    title = "Song 2",
                    artist = "Artist 2",
                    album = "Album 2",
                    albumId = 20L,
                    duration = 200000L,
                    size = 4000000L,
                    path = "/storage/Music/song2.mp3"
                )
            )
        )

        val m3uOutput = M3uPlaylistParser.exportToM3u(listOf(playlist1, playlist2))

        assertTrue(m3uOutput.contains("#EXTPLAYLIST:Rock"))
        assertTrue(m3uOutput.contains("/storage/Music/song1.mp3"))
        assertTrue(m3uOutput.contains("#EXTPLAYLIST:Pop"))
        assertTrue(m3uOutput.contains("/storage/Music/song2.mp3"))
    }

    @Test
    fun parseM3u_standardSinglePlaylist_parsesTracksAndMetadata() {
        val m3uContent = """
            #EXTM3U
            #EXTINF:240,Queen - Bohemian Rhapsody
            /storage/emulated/0/Music/Queen - Bohemian Rhapsody.mp3
            #EXTINF:180,AC/DC - Back in Black
            /storage/emulated/0/Music/ACDC - Back in Black.mp3
        """.trimIndent()

        val playlists = M3uPlaylistParser.parseM3u(m3uContent, fallbackPlaylistName = "My Favorites")

        assertEquals(1, playlists.size)
        val playlist = playlists.first()
        assertEquals("My Favorites", playlist.name)
        assertEquals(2, playlist.tracks.size)

        val track1 = playlist.tracks[0]
        assertEquals("Bohemian Rhapsody", track1.title)
        assertEquals("Queen", track1.artist)
        assertEquals(240L, track1.durationSeconds)
        assertEquals("/storage/emulated/0/Music/Queen - Bohemian Rhapsody.mp3", track1.path)

        val track2 = playlist.tracks[1]
        assertEquals("Back in Black", track2.title)
        assertEquals("AC/DC", track2.artist)
        assertEquals(180L, track2.durationSeconds)
        assertEquals("/storage/emulated/0/Music/ACDC - Back in Black.mp3", track2.path)
    }

    @Test
    fun parseM3u_multiplePlaylistsWithHeaders_parsesDistinctPlaylists() {
        val m3uContent = """
            #EXTM3U
            
            #EXTPLAYLIST:Chill Vibes
            #EXTINF:200,Lofi - Night Chill
            /Music/lofi1.mp3
            
            #PLAYLIST:Workout Pump
            #EXTINF:180,Eminem - Lose Yourself
            /Music/workout1.mp3
        """.trimIndent()

        val playlists = M3uPlaylistParser.parseM3u(m3uContent, fallbackPlaylistName = "Fallback")

        assertEquals(2, playlists.size)
        assertEquals("Chill Vibes", playlists[0].name)
        assertEquals(1, playlists[0].tracks.size)
        assertEquals("Night Chill", playlists[0].tracks[0].title)

        assertEquals("Workout Pump", playlists[1].name)
        assertEquals(1, playlists[1].tracks.size)
        assertEquals("Lose Yourself", playlists[1].tracks[0].title)
    }

    @Test
    fun parseM3u_emptyPlaylistHeader_preservesEmptyPlaylist() {
        val m3uContent = """
            #EXTM3U
            #EXTPLAYLIST:Empty Playlist
            #EXTPLAYLIST:Active Playlist
            #EXTINF:120,Artist - Track
            /path/to/song.mp3
        """.trimIndent()

        val playlists = M3uPlaylistParser.parseM3u(m3uContent)

        assertEquals(2, playlists.size)
        assertEquals("Empty Playlist", playlists[0].name)
        assertTrue(playlists[0].tracks.isEmpty())

        assertEquals("Active Playlist", playlists[1].name)
        assertEquals(1, playlists[1].tracks.size)
    }

    @Test
    fun parseM3u_extInfWithoutArtist_parsesTitleOnly() {
        val m3uContent = """
            #EXTM3U
            #EXTINF:300,Solo Instrument Track Title
            /Music/solo.mp3
        """.trimIndent()

        val playlists = M3uPlaylistParser.parseM3u(m3uContent)

        assertEquals(1, playlists.size)
        val track = playlists[0].tracks[0]
        assertEquals("Solo Instrument Track Title", track.title)
        assertNull(track.artist)
        assertEquals(300L, track.durationSeconds)
    }

    @Test
    fun parseM3u_edgeCases_handlesWindowsLineEndingsCommentsAndBlankLines() {
        val m3uContent = "#EXTM3U\r\n" +
                "# Comment line to ignore\r\n" +
                "\r\n" +
                "#EXTINF:150,Test Artist - Test Title\r\n" +
                "/Music/test.mp3\r\n" +
                "\r\n" +
                "#EXT-X-RATING:5\r\n" +
                "/Music/unannotated.mp3\r\n"

        val playlists = M3uPlaylistParser.parseM3u(m3uContent, "Test Playlist")

        assertEquals(1, playlists.size)
        val tracks = playlists[0].tracks
        assertEquals(2, tracks.size)

        assertEquals("Test Title", tracks[0].title)
        assertEquals("Test Artist", tracks[0].artist)
        assertEquals("/Music/test.mp3", tracks[0].path)

        assertNull(tracks[1].title)
        assertNull(tracks[1].artist)
        assertEquals("/Music/unannotated.mp3", tracks[1].path)
    }

    @Test
    fun parseM3u_malformedExtInfLines_doesNotCrash() {
        val m3uContent = """
            #EXTM3U
            #EXTINF:malformed_duration
            /Music/track1.mp3
            #EXTINF:
            /Music/track2.mp3
            #EXTINF:120
            /Music/track3.mp3
        """.trimIndent()

        val playlists = M3uPlaylistParser.parseM3u(m3uContent)

        assertEquals(1, playlists.size)
        val tracks = playlists[0].tracks
        assertEquals(3, tracks.size)
        assertEquals("/Music/track1.mp3", tracks[0].path)
        assertEquals("/Music/track2.mp3", tracks[1].path)
        assertEquals("/Music/track3.mp3", tracks[2].path)
        assertEquals(120L, tracks[2].durationSeconds)
    }
}
