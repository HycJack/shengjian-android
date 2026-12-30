package com.example.asr

import com.example.audio.StreamingEndpointDetector
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.launch

sealed interface AsrStreamCommand {
    data class Start(val generationId: Long, val preRoll: ShortArray = ShortArray(0)) : AsrStreamCommand
    data class Feed(val generationId: Long, val samples: ShortArray, val rmsNormalized: Float, val timestampMs: Long) : AsrStreamCommand
    data class Finish(val generationId: Long) : AsrStreamCommand
    data class Cancel(val generationId: Long) : AsrStreamCommand
}

/**
 * Single-consumer serialized streaming ASR pipeline.
 * Fixes two key races:
 * 1. Prevents spawning 50 coroutines/sec on the main thread from 20 ms AudioRecord frames.
 * 2. Guarantees `Start(newGen, preRoll)` executes strictly BEFORE any subsequent `Feed(newGen)`
 *    frame, preventing clipped opening words or dropped frames during barge-in.
 * Also drives [StreamingEndpointDetector] + optional engine-native `isEndpoint()` to automatically
 * finalize utterances and invoke [onFinal].
 */
class AsrStreamCoordinator(
    private val engine: AsrEngine,
    private val scope: CoroutineScope,
    private val dispatcher: CoroutineDispatcher = Dispatchers.Default,
    private val endpointDetector: StreamingEndpointDetector = StreamingEndpointDetector(),
    private val onPartial: (generationId: Long, text: String) -> Unit,
    private val onFinal: (generationId: Long, text: String) -> Unit,
    private val onError: (String) -> Unit = {}
) {
    private val commands = Channel<AsrStreamCommand>(capacity = 128)
    private var consumerJob: Job? = null

    @Volatile
    private var currentGen: Long = -1L

    fun ensureStarted() {
        if (consumerJob?.isActive == true) return
        consumerJob = scope.launch(dispatcher) {
            for (cmd in commands) {
                when (cmd) {
                    is AsrStreamCommand.Start -> handleStart(cmd)
                    is AsrStreamCommand.Feed -> handleFeed(cmd)
                    is AsrStreamCommand.Finish -> handleFinish(cmd.generationId)
                    is AsrStreamCommand.Cancel -> handleCancel(cmd.generationId)
                }
            }
        }
    }

    fun startStream(generationId: Long, preRoll: ShortArray = ShortArray(0)) {
        ensureStarted()
        currentGen = generationId
        // Critical control command uses trySend first; falls back to launch if buffer momentarily full
        if (!commands.trySend(AsrStreamCommand.Start(generationId, preRoll)).isSuccess) {
            scope.launch(dispatcher) { commands.send(AsrStreamCommand.Start(generationId, preRoll)) }
        }
    }

    fun offerAudioFrame(generationId: Long, samples: ShortArray, rmsNormalized: Float, timestampMs: Long) {
        if (generationId != currentGen) return
        ensureStarted()
        // Drop oldest excess frames naturally via bounded trySend failure rather than stalling AudioRecord
        commands.trySend(AsrStreamCommand.Feed(generationId, samples, rmsNormalized, timestampMs))
    }

    fun finishStream(generationId: Long) {
        if (generationId != currentGen) return
        ensureStarted()
        if (!commands.trySend(AsrStreamCommand.Finish(generationId)).isSuccess) {
            scope.launch(dispatcher) { commands.send(AsrStreamCommand.Finish(generationId)) }
        }
    }

    fun cancelStream(generationId: Long) {
        if (currentGen == generationId) {
            currentGen = -1L
        }
        ensureStarted()
        if (!commands.trySend(AsrStreamCommand.Cancel(generationId)).isSuccess) {
            scope.launch(dispatcher) { commands.send(AsrStreamCommand.Cancel(generationId)) }
        }
    }

    fun stopAll() {
        currentGen = -1L
        endpointDetector.reset()
        consumerJob?.cancel()
        consumerJob = null
    }

    private suspend fun handleStart(cmd: AsrStreamCommand.Start) {
        if (currentGen != cmd.generationId) return
        endpointDetector.reset()
        val started = engine.startStream(cmd.generationId)
        if (started.isFailure) {
            onError(started.exceptionOrNull()?.message ?: "启动 ASR 流失败")
            return
        }
        if (cmd.preRoll.isNotEmpty()) {
            val res = engine.feedPcm16k(cmd.generationId, cmd.preRoll)
            if (currentGen == cmd.generationId && res != null && res.text.isNotBlank()) {
                onPartial(cmd.generationId, res.text)
            }
        }
    }

    private suspend fun handleFeed(cmd: AsrStreamCommand.Feed) {
        if (currentGen != cmd.generationId) return
        val res = engine.feedPcm16k(cmd.generationId, cmd.samples)
        if (currentGen == cmd.generationId && res != null && res.text.isNotBlank()) {
            onPartial(cmd.generationId, res.text)
        }
        val energyEnd = endpointDetector.onFrame(cmd.rmsNormalized, cmd.timestampMs)
        val engineEnd = endpointDetector.hasActiveSpeech() && engine.isEndpoint(cmd.generationId)
        if (currentGen == cmd.generationId && (energyEnd || engineEnd)) {
            handleFinish(cmd.generationId)
        }
    }

    private suspend fun handleFinish(generationId: Long) {
        if (currentGen != generationId) return
        endpointDetector.reset()
        val finalRes = engine.finishStream(generationId)
        if (currentGen != generationId) return
        currentGen = -1L
        val text = finalRes?.text?.trim().orEmpty()
        if (text.isNotEmpty()) {
            onFinal(generationId, text)
        }
    }

    private suspend fun handleCancel(generationId: Long) {
        endpointDetector.reset()
        engine.cancelStream(generationId)
    }
}
