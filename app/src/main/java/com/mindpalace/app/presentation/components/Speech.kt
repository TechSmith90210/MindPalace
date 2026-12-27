package com.mindpalace.app.presentation.components

import android.content.ActivityNotFoundException
import android.content.Intent
import android.speech.RecognizerIntent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext

const val QUESTION = "What’s on your mind?"

/** Returns a function that listens and gives the words to [onSpoken]. */
@Composable
fun rememberSpeech(onSpoken: (String) -> Unit): () -> Unit {
    val context = LocalContext.current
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
            speech.launch(listenIntent)
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(
                context, "This phone has no app that turns speech into text.", Toast.LENGTH_LONG
            ).show()
        }
    }
}

/** Android's own screen for speech, which needs no microphone permission from this app. */
private val listenIntent
    get() = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
        .putExtra(
            RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
        )
        .putExtra(RecognizerIntent.EXTRA_PROMPT, QUESTION)
