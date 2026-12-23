package com.metrolist.shared.api

import com.metrolist.innertubex.models.response.BrowseResponse
import com.metrolist.shared.api.lyrics.MlxParser
import com.metrolist.shared.model.SongItem
import com.metrolist.shared.model.YTItem
import com.metrolist.shared.playback.MusicQueue
import com.metrolist.shared.playback.StoredQueueSnapshotSerializer
import kotlinx.serialization.json.*
import kotlin.test.*

// eng/failures.py compares every byte after the marker, even if all assertions pass.
class ReplayTest {
    private val format = Json { encodeDefaults = true; ignoreUnknownKeys = true }

    private fun rows(file: String): List<SongItem> {
        val shelf = decodeYouTubeJson(fixtureText(file)).getValue("contents").jsonArray.single().jsonObject
            .getValue("musicPlaylistShelfRenderer").jsonObject
        return shelf.getValue("contents").jsonArray.map { assertIs<SongItem>(YouTubeItemParser.parseItem(it.jsonObject)) }
    }

    @Test fun recordedPlaylists() {
        for (name in listOf("user", "curated", "large")) {
            val raw = decodeYouTubeJson(fixtureText("playlist-header-$name.json"))
            val response = repositoryJson.decodeFromJsonElement<BrowseResponse>(raw)
            val parsed = YouTubeResponseParser.parseBrowseResponse(response)
            val sections = YouTubePlaylistParser.parsePlaylistSections(response, parsed, "PLtest")
            assertEquals(1, sections.getValue("header").size)
            println("##REPLAY $name " + format.encodeToString<Map<String, List<YTItem>>>(sections))
        }
    }

    @Test fun recordedResponses() {
        for (name in listOf("greyed-album", "playlist-header-album", "playlist-header-visitor",
            "playlist-header-user", "playlist-header-curated", "playlist-header-large",
            "unavailable-playlist", "unavailable-playlist-continuation")) {
            val value = decodeYouTubeJson(fixtureText("$name.json"))
            println("##REPLAY $name " + format.encodeToString(value))
        }
    }

    @Test fun queueMutations() {
        val page = rows("unavailable-playlist.json")
        val next = rows("unavailable-playlist-continuation.json")
        val queue = MusicQueue()
        queue.setQueue(page + page.first().copy(isUnavailable = true), startIndex = 1)
        assertEquals(page, queue.items.value)
        queue.appendPage(next)
        queue.playNext(page.first())
        queue.move(0, 3)
        assertEquals(page[1], queue.currentSong())
        val before = queue.snapshot()
        val removed = assertNotNull(queue.removeAt(setOf(0, 2)))
        assertEquals(3, queue.items.value.size)
        queue.restore(removed)
        assertEquals(before, queue.snapshot())
        println("##REPLAY restored " + format.encodeToString(queue.snapshot()))
    }

    @Test fun queueStorage() {
        val songs = rows("unavailable-playlist.json")
        val queue = MusicQueue()
        queue.setQueue(songs + songs, startIndex = 2)
        val snapshot = queue.snapshot()
        val encoded = format.encodeToString(StoredQueueSnapshotSerializer, snapshot)
        val decoded = format.decodeFromString(StoredQueueSnapshotSerializer, encoded)
        assertEquals(snapshot, decoded)
        println("##REPLAY storage " + encoded)
    }

    @Test fun timedLyrics() {
        val parsed = MlxParser.parse("[00:01.00]First <00:01.50>word<00:02.00>\n[00:03.10]朝")
        assertEquals(2, parsed.lines.size)
        println("##REPLAY lyrics " + format.encodeToString(parsed.lines))
    }

    // The project's own test compares String.hashCode(), which .NET computes with a seed per process.
    @Test fun audioSignature() {
        val samples = ByteArray(16_000 * 12 * 2)
        var noise = 12345
        for (index in 0 until samples.size / 2) {
            noise = noise * 1664525 + 1013904223
            val value = (noise ushr 16).toShort().toInt()
            samples[index * 2] = value.toByte()
            samples[index * 2 + 1] = (value shr 8).toByte()
        }
        println("##REPLAY signature " + com.metrolist.shared.recognition.ShazamSignatureGenerator.fromI16(samples))
    }
}
