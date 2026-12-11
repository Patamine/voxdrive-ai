package com.voxdrive.app

import com.voxdrive.core.model.VoxIntent
import com.voxdrive.core.security.ConfirmationPolicy
import org.junit.Assert.assertTrue
import org.junit.Test

class IntentSummaryTest {

    @Test
    fun `send message confirmation contains recipient and content`() {
        val summary = ConfirmationPolicy.describe(
            VoxIntent.SendMessage(com.voxdrive.core.model.Channel.SMS, "Sophie", "J'arrive"),
        )
        assertTrue(summary.contains("Sophie"))
        assertTrue(summary.contains("J'arrive"))
    }
}
