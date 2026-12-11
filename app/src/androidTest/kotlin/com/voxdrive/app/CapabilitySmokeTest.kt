package com.voxdrive.app

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import android.speech.SpeechRecognizer
import org.junit.Assert.assertNotNull
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class CapabilitySmokeTest {

    @Test
    fun speechRecognizerQueriedWithoutCrash() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val available = SpeechRecognizer.isRecognitionAvailable(context)
        assertNotNull(available)
    }

    @Test
    fun packageContextResolves() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        assertNotNull(context.packageName)
    }
}
