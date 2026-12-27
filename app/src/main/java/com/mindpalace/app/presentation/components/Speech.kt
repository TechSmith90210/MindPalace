package com.mindpalace.app.presentation.components

import android.content.ActivityNotFoundException
import android.content.Intent
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable

const val QUESTION = "What’s on your mind?"

/** Returns a function that asks [question], listens and gives the words to [onSpoken]. */
@Composable
fun rememberSpeech(question: String = QUESTION, onSpoken: (String) -> Unit): () -> Unit {
    val messages = LocalMessages.current
    val speech = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
            ?.firstOrNull()
            ?.takeIf { it.isNotBlank() }
            ?.let(onSpoken)
    }
    return {
        try {
            speech.launch(listenIntent(question))
        } catch (_: ActivityNotFoundException) {
            messages.show("This phone has no app that turns speech into text.", problem = true)
        }
    }
}

/** Android's own screen for speech, which needs no microphone permission from this app. */
private fun listenIntent(question: String) =
    Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
        .putExtra(
            RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
        )
        .putExtra(RecognizerIntent.EXTRA_PROMPT, question)
