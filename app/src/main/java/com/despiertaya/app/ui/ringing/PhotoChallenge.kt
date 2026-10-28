package com.despiertaya.app.ui.ringing

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.despiertaya.app.R
import com.despiertaya.app.challenge.PhotoStrictness
import com.despiertaya.app.challenge.photo.BitmapFingerprints
import com.despiertaya.app.challenge.photo.Fingerprint
import com.despiertaya.app.challenge.photo.ImageComparator
import com.despiertaya.app.ui.camera.CameraCapture
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private enum class PhotoFeedback { NONE, NO_DETAIL, DIFFERENT }

/**
 * Take a photo of the same spot as the reference. Attempt photos stay in memory and are
 * discarded right after the comparison.
 */
@Composable
fun PhotoChallenge(
    reference: Fingerprint,
    strictness: PhotoStrictness,
    /** True after several failed attempts: offers harder math instead of the photo. */
    canEscape: Boolean,
    onFailedAttempt: () -> Unit,
    onSuccess: () -> Unit,
    /** The camera could not start: the caller switches to math so the alarm can still be stopped. */
    onCameraUnavailable: () -> Unit,
    onEscape: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }
    var feedback by remember { mutableStateOf(PhotoFeedback.NONE) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(stringResource(R.string.photo_instructions), style = MaterialTheme.typography.titleMedium)
        CameraCapture(
            captureLabel = stringResource(R.string.photo_take),
            busy = busy,
            onError = onCameraUnavailable,
            onCaptured = { bitmap ->
                busy = true
                scope.launch {
                    val attempt = withContext(Dispatchers.Default) {
                        try {
                            BitmapFingerprints.fingerprint(bitmap)
                        } finally {
                            bitmap.recycle()
                        }
                    }
                    val match = ImageComparator.compare(reference, attempt, strictness)
                    busy = false
                    when {
                        match.passed -> onSuccess()
                        !ImageComparator.hasEnoughDetail(attempt) -> {
                            feedback = PhotoFeedback.NO_DETAIL
                            onFailedAttempt()
                        }
                        else -> {
                            feedback = PhotoFeedback.DIFFERENT
                            onFailedAttempt()
                        }
                    }
                }
            },
        )
        val message = when (feedback) {
            PhotoFeedback.NONE -> null
            PhotoFeedback.NO_DETAIL -> stringResource(R.string.photo_no_detail)
            PhotoFeedback.DIFFERENT -> stringResource(R.string.photo_different)
        }
        if (message != null) {
            Text(
                message,
                color = MaterialTheme.colorScheme.primary,
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Assertive },
            )
        }
        if (canEscape) {
            OutlinedButton(onClick = onEscape, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)) {
                Text(stringResource(R.string.photo_escape))
            }
        }
    }
}
