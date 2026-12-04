package com.despiertaya.app.ui.editor

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import com.despiertaya.app.R
import com.despiertaya.app.challenge.ChallengeType
import com.despiertaya.app.challenge.PhotoStrictness
import com.despiertaya.app.challenge.photo.BitmapFingerprints
import com.despiertaya.app.challenge.photo.ImageComparator
import com.despiertaya.app.container
import com.despiertaya.app.data.db.AlarmEntity
import com.despiertaya.app.ui.camera.CameraCapture
import com.despiertaya.app.ui.camera.CodeScanView
import com.despiertaya.app.ui.components.AppChip
import com.despiertaya.app.ui.components.AppIcon
import com.despiertaya.app.ui.components.Section
import com.despiertaya.app.ui.labelRes
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Challenge type, reference photo and photo strictness. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ChallengeSection(vm: AlarmEditorViewModel, draft: AlarmEntity) {
    val context = LocalContext.current
    var capturing by remember { mutableStateOf(false) }
    var scanning by remember { mutableStateOf(false) }
    var wantScan by remember { mutableStateOf(false) }
    val cameraPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) {
            if (wantScan) scanning = true else capturing = true
        }
    }
    val hasCamera = { ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED }
    val openCamera = {
        wantScan = false
        if (hasCamera()) capturing = true else cameraPermission.launch(Manifest.permission.CAMERA)
    }
    val openScanner = {
        wantScan = true
        if (hasCamera()) scanning = true else cameraPermission.launch(Manifest.permission.CAMERA)
    }

    Section(stringResource(R.string.section_challenge)) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            ChallengeType.entries.forEach { type ->
                AppChip(selected = draft.challengeType == type, onClick = { vm.update { it.copy(challengeType = type) } }, label = stringResource(type.labelRes()))
            }
        }
        Text(
            stringResource(
                when (draft.challengeType) {
                    ChallengeType.MATH -> R.string.challenge_math_desc
                    ChallengeType.PHOTO -> R.string.challenge_photo_desc
                    ChallengeType.BOTH -> R.string.challenge_both_desc
                    ChallengeType.QR -> R.string.challenge_qr_desc
                    ChallengeType.AUDIO -> R.string.challenge_audio_desc
                },
            ),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        if (draft.challengeType == ChallengeType.QR) {
            QrRegistration(draft.qrCode, onScan = openScanner, onDelete = { vm.update { it.copy(qrCode = null) } })
        }

        if (draft.challengeType == ChallengeType.PHOTO || draft.challengeType == ChallengeType.BOTH) {
            ReferencePhoto(draft.referencePhoto, onTake = openCamera, onDelete = vm::removeReferencePhoto)
            Text(stringResource(R.string.strictness_title), style = MaterialTheme.typography.titleMedium)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                PhotoStrictness.entries.forEach { s ->
                    AppChip(selected = draft.photoStrictness == s, onClick = { vm.update { it.copy(photoStrictness = s) } }, label = stringResource(s.labelRes()))
                }
            }
            Text(
                stringResource(R.string.photo_fallback_note),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }

    if (scanning) {
        CodeRegistrationDialog(onDismiss = { scanning = false }) { code ->
            vm.update { it.copy(qrCode = code.take(MAX_CODE_LENGTH)) }
            scanning = false
        }
    }

    if (capturing) {
        ReferenceCaptureDialog(onDismiss = { capturing = false }) { bitmap ->
            vm.setReferencePhoto(bitmap)
            capturing = false
        }
    }
}

@Composable
private fun ReferencePhoto(name: String?, onTake: () -> Unit, onDelete: () -> Unit) {
    val context = LocalContext.current
    val bitmap by produceState<Bitmap?>(null, name) {
        value = withContext(Dispatchers.IO) { context.container.photos.load(name) }
    }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        val current = bitmap
        if (current != null) {
            Image(
                bitmap = current.asImageBitmap(),
                contentDescription = stringResource(R.string.cd_reference_photo),
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxWidth().heightIn(max = 220.dp).clip(RoundedCornerShape(20.dp)),
            )
        } else {
            Text(stringResource(R.string.photo_reference_missing), style = MaterialTheme.typography.bodyLarge)
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = onTake, modifier = Modifier.heightIn(min = 48.dp)) {
                AppIcon(R.drawable.ic_camera, null, Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text(stringResource(if (current == null) R.string.photo_reference_take else R.string.photo_reference_retake))
            }
            if (name != null) {
                TextButton(onClick = onDelete, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text(stringResource(R.string.photo_reference_delete))
                }
            }
        }
        Text(
            stringResource(R.string.photo_private_note),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** Full-screen camera to take the reference photo. Photos without enough detail are refused. */
@Composable
private fun ReferenceCaptureDialog(onDismiss: () -> Unit, onSaved: suspend (Bitmap) -> Unit) {
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }
    var tooPlain by remember { mutableStateOf(false) }
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            Column(
                Modifier.verticalScroll(rememberScrollState()).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(stringResource(R.string.photo_reference_title), style = MaterialTheme.typography.headlineMedium)
                Text(stringResource(R.string.photo_reference_tip), style = MaterialTheme.typography.bodyLarge)
                CameraCapture(
                    captureLabel = stringResource(R.string.photo_take),
                    busy = busy,
                    onError = onDismiss,
                    onCaptured = { bitmap ->
                        busy = true
                        scope.launch {
                            val detailed = withContext(Dispatchers.Default) {
                                ImageComparator.hasEnoughDetail(BitmapFingerprints.fingerprint(bitmap))
                            }
                            if (detailed) {
                                onSaved(bitmap)
                            } else {
                                tooPlain = true
                            }
                            bitmap.recycle()
                            busy = false
                        }
                    },
                )
                if (tooPlain) {
                    Text(stringResource(R.string.photo_reference_too_plain), color = MaterialTheme.colorScheme.primary)
                }
                TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        }
    }
}

private const val MAX_CODE_LENGTH = 512

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun QrRegistration(code: String?, onScan: () -> Unit, onDelete: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            if (code == null) stringResource(R.string.qr_none) else stringResource(R.string.qr_registered, code.takeLast(8)),
            style = MaterialTheme.typography.bodyLarge,
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = onScan, modifier = Modifier.heightIn(min = 48.dp)) {
                AppIcon(R.drawable.ic_qr, null, Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text(stringResource(if (code == null) R.string.qr_register else R.string.qr_register_again))
            }
            if (code != null) {
                TextButton(onClick = onDelete, modifier = Modifier.heightIn(min = 48.dp)) { Text(stringResource(R.string.qr_delete)) }
            }
        }
        Text(stringResource(R.string.qr_tip), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** Full-screen scanner that registers the first code it sees. */
@Composable
private fun CodeRegistrationDialog(onDismiss: () -> Unit, onCode: (String) -> Unit) {
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            Column(Modifier.verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(stringResource(R.string.qr_register), style = MaterialTheme.typography.headlineMedium)
                Text(stringResource(R.string.qr_register_tip), style = MaterialTheme.typography.bodyLarge)
                CodeScanView(onCode = onCode, onError = onDismiss)
                TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) { Text(stringResource(R.string.action_cancel)) }
            }
        }
    }
}
