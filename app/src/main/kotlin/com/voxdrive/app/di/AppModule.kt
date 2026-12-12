package com.voxdrive.app.di

import android.content.Context
import com.voxdrive.ai.conversation.ConversationEngine
import com.voxdrive.ai.nlu.IntentParser
import com.voxdrive.ai.nlu.RuleBasedFrenchParser
import com.voxdrive.core.common.DispatcherProvider
import com.voxdrive.core.data.VoxDatabase
import com.voxdrive.voice.engine.AndroidSpeechEngine
import com.voxdrive.voice.engine.AndroidTtsEngine
import com.voxdrive.voice.engine.SpeechEngine
import com.voxdrive.voice.engine.TtsEngine
import com.voxdrive.voice.engine.WakeWordDetector
import com.voxdrive.voice.engine.PorcupineWakeWordDetector
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides
    @Singleton
    fun provideDispatcherProvider(): DispatcherProvider = object : DispatcherProvider {
        override val main: CoroutineDispatcher = Dispatchers.Main
        override val io: CoroutineDispatcher = Dispatchers.IO
        override val default: CoroutineDispatcher = Dispatchers.Default
    }

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): VoxDatabase =
        VoxDatabase.build(context)

    @Provides
    @Singleton
    fun provideConversationEngine(
        parser: IntentParser,
        ambiguityRegistry: com.voxdrive.app.intents.AmbiguityRegistry,
        llmGateway: com.voxdrive.ai.nlu.LlmGateway,
    ): ConversationEngine = ConversationEngine(
        parser = parser,
        ambiguityResolver = { utterance -> ambiguityRegistry.match(utterance) },
        llmGateway = llmGateway,
    )
}

@Module
@InstallIn(SingletonComponent::class)
abstract class BindsModule {

    @Binds
    abstract fun bindIntentParser(impl: RuleBasedFrenchParser): IntentParser

    @Binds
    abstract fun bindSpeechEngine(impl: AndroidSpeechEngine): SpeechEngine

    @Binds
    abstract fun bindTtsEngine(impl: AndroidTtsEngine): TtsEngine

    @Binds
    abstract fun bindLlmGateway(impl: com.voxdrive.app.ai.CloudLlmGateway): com.voxdrive.ai.nlu.LlmGateway

    @Binds
    abstract fun bindTranslationGateway(
        impl: com.voxdrive.app.ai.MlKitTranslator,
    ): com.voxdrive.ai.conversation.TranslationGateway

    @Binds
    abstract fun bindWakeWordDetector(impl: PorcupineWakeWordDetector): WakeWordDetector

}
