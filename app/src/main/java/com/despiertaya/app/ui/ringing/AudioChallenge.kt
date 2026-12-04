package com.despiertaya.app.ui.ringing

import android.content.Context
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.despiertaya.app.R
import com.despiertaya.app.alarm.RingingController
import com.despiertaya.app.alarm.sound.ToneSynth
import com.despiertaya.app.challenge.audio.AudioSession
import com.despiertaya.app.challenge.audio.DigitChallenge
import java.util.Locale

private const val MAX_DIGITS = 9

/**
 * Audio challenge for blind and low-vision users: the digits are spoken aloud (the alarm sound
 * pauses while speaking) and typed on the keypad. Works with TalkBack.
 */
@Composable
fun AudioChallenge(session: AudioSession, onComplete: () -> Unit, onUnavailable: () -> Unit) {
    val context = LocalContext.current
    var input by remember { mutableStateOf("") }
    var version by remember { mutableIntStateOf(0) }
    var wrong by remember { mutableStateOf(false) }
    var ready by remember { mutableStateOf(false) }
    val speaker = remember { Speaker(context, onReady = { ready = true }, onUnavailable = onUnavailable) }
    DisposableEffect(Unit) { onDispose { speaker.shutdown() } }
    val digits = remember(version) { session.current }
    val intro = stringResource(R.string.audio_intro)
    LaunchedEffect(ready, version) { if (ready) speaker.say("$intro ${DigitChallenge.spoken(digits)}") }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            stringResource(R.string.audio_progress, session.solved + 1, session.total),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(stringResource(R.string.audio_instructions), style = MaterialTheme.typography.bodyLarge)
        FilledTonalButton(
            onClick = { speaker.say(DigitChallenge.spoken(digits)) },
            enabled = ready,
            modifier = Modifier.fillMaxWidth().heightIn(min = 64.dp),
        ) { Text(stringResource(R.string.audio_repeat), style = MaterialTheme.typography.titleMedium) }
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            modifier = Modifier.fillMaxWidth().heightIn(min = 64.dp),
        ) {
            val label = stringResource(R.string.cd_your_answer, input.ifEmpty { "—" })
            Text(
                input.ifEmpty { "?" },
                style = MaterialTheme.typography.headlineLarge,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(12.dp).semantics { contentDescription = label },
            )
        }
        if (wrong) {
            Text(
                stringResource(R.string.audio_wrong),
                color = MaterialTheme.colorScheme.primary,
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Assertive },
            )
        }
        Keypad(
            onDigit = { if (input.length < MAX_DIGITS) input += it },
            onDelete = { input = input.dropLast(1) },
            submitEnabled = input.isNotEmpty(),
            onSubmit = {
                val correct = session.submit(input)
                wrong = !correct
                input = ""
                version++
                if (session.isComplete) onComplete()
            },
        )
    }
}

/** Text-to-speech on the alarm stream; the alarm sound is paused while it speaks. */
private class Speaker(context: Context, private val onReady: () -> Unit, private val onUnavailable: () -> Unit) {
    private var tts: TextToSpeech? = null

    init {
        tts = TextToSpeech(context.applicationContext) { status ->
            val engine = tts
            val usable = status == TextToSpeech.SUCCESS && engine != null &&
                engine.setLanguage(Locale.getDefault()) >= TextToSpeech.LANG_AVAILABLE
            if (!usable) {
                onUnavailable()
                return@TextToSpeech
            }
            engine!!.setAudioAttributes(ToneSynth.alarmAttributes())
            engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(utteranceId: String?) = RingingController.setSpeaking(true)
                override fun onDone(utteranceId: String?) = RingingController.setSpeaking(false)

                @Deprecated("Required override on older APIs")
                override fun onError(utteranceId: String?) = RingingController.setSpeaking(false)
            })
            onReady()
        }
    }

    fun say(text: String) {
        tts?.speak(text, TextToSpeech.QUEUE_FLUSH, Bundle(), "digits")
    }

    fun shutdown() {
        RingingController.setSpeaking(false)
        tts?.stop()
        tts?.shutdown()
        tts = null
    }
}
