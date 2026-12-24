package com.nuvioyt.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException

class YouTubeEnginePlaybackFailureTest {

    @Test
    fun classifiesNestedLoginRequiredAsVerificationFailure() {
        val error = IOException("Stream extraction failed").apply {
            initCause(IOException("LOGIN_REQUIRED: Sign in to confirm that you're not a bot"))
        }

        assertTrue(YouTubeEngine.isBotBlockError(error))
        assertEquals(
            "YouTube needs sign-in or verification. Connect your account, try another network, or retry later.",
            YouTubeEngine.playbackErrorMessage(error),
        )
    }

    @Test
    fun preservesOrdinaryPlaybackErrorMessages() {
        val error = IOException("network timeout")

        assertEquals("network timeout", YouTubeEngine.playbackErrorMessage(error))
    }

    @Test
    fun providesFallbackForMissingPlaybackError() {
        assertEquals("Failed to load video", YouTubeEngine.playbackErrorMessage(null))
    }
}
