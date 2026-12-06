package com.omnichat.app

import com.omnichat.app.integration.telegram.AlbumMediaKind
import com.omnichat.app.integration.telegram.TelegramMapper
import com.omnichat.app.security.PasscodeCheckResult
import com.omnichat.app.security.PasscodeHasher
import org.drinkless.tdlib.TdApi
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class Phase2SecurityAndFixesTest {

    @Test
    fun pbkdf2PasscodeHasherUsesUniqueSaltsAndVerifiesWithoutUpgrade() {
        val hashA = PasscodeHasher.hash("2580")
        val hashB = PasscodeHasher.hash("2580")

        assertTrue(hashA.startsWith("pbkdf2\$120000\$"))
        assertNotEquals(hashA, hashB)
        assertEquals(PasscodeCheckResult.Match(needsUpgrade = false), PasscodeHasher.verify("2580", hashA))
        assertEquals(PasscodeCheckResult.Match(needsUpgrade = false), PasscodeHasher.verify("2580", hashB))
        assertEquals(PasscodeCheckResult.Mismatch, PasscodeHasher.verify("9999", hashA))
        assertEquals(PasscodeCheckResult.Mismatch, PasscodeHasher.verify("2580", "pbkdf2\$bad\$payload"))
    }

    @Test
    fun legacySha256PasscodeVerifiesAndRequestsUpgradeToPbkdf2() {
        val legacyHash = PasscodeHasher.legacySha256Hex("4321")

        assertEquals(64, legacyHash.length)
        assertEquals(PasscodeCheckResult.Match(needsUpgrade = true), PasscodeHasher.verify("4321", legacyHash))
        assertEquals(PasscodeCheckResult.Mismatch, PasscodeHasher.verify("1234", legacyHash))
    }

    @Test
    fun classifyAlbumMediaKindDoesNotTreatDocumentsOrAudioAsPhotos() {
        assertEquals(AlbumMediaKind.PHOTO, TelegramMapper.classifyAlbumMediaKind("image/jpeg"))
        assertEquals(AlbumMediaKind.PHOTO, TelegramMapper.classifyAlbumMediaKind("IMAGE/PNG"))
        assertEquals(AlbumMediaKind.VIDEO, TelegramMapper.classifyAlbumMediaKind("video/mp4"))
        assertEquals(AlbumMediaKind.DOCUMENT, TelegramMapper.classifyAlbumMediaKind("application/pdf"))
        assertEquals(AlbumMediaKind.DOCUMENT, TelegramMapper.classifyAlbumMediaKind("audio/mpeg"))
        assertEquals(AlbumMediaKind.DOCUMENT, TelegramMapper.classifyAlbumMediaKind(null))
        assertEquals(AlbumMediaKind.DOCUMENT, TelegramMapper.classifyAlbumMediaKind(""))
    }

    @Test
    fun mapChatToEntityReadsServerPinnedAndArchivedPositions() {
        val pinnedChat = TdApi.Chat().apply {
            id = 1001L
            title = "Pinned Main"
            type = TdApi.ChatTypePrivate(1001L)
            positions = arrayOf(TdApi.ChatPosition(TdApi.ChatListMain(), 10L, true, null))
        }
        val archivedChat = TdApi.Chat().apply {
            id = 2002L
            title = "Archived Mute"
            type = TdApi.ChatTypePrivate(2002L)
            positions = arrayOf(TdApi.ChatPosition(TdApi.ChatListArchive(), 5L, false, null))
        }

        val mappedPinned = TelegramMapper.mapChatToEntity(pinnedChat)
        val mappedArchived = TelegramMapper.mapChatToEntity(archivedChat)

        assertTrue(mappedPinned.isPinned)
        assertEquals(false, mappedPinned.isArchived)
        assertEquals(false, mappedArchived.isPinned)
        assertTrue(mappedArchived.isArchived)
    }
}
