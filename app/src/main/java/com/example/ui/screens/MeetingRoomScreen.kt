package com.example.ui.screens

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.projection.MediaProjectionManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CallEnd
import androidx.compose.material.icons.filled.Cameraswitch
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.HeadsetMic
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.PresentToAll
import androidx.compose.material.icons.filled.StopScreenShare
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.VideocamOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.model.MeetingParticipant
import com.example.data.model.TeamMember
import com.example.ui.components.IkarusCard
import com.example.ui.components.MemberAvatar
import com.example.ui.theme.IkarusCream
import com.example.ui.theme.IkarusDanger
import com.example.ui.theme.IkarusInk
import com.example.ui.theme.IkarusMuted
import com.example.ui.theme.IkarusNavy
import com.example.ui.theme.IkarusNavySurface
import com.example.ui.theme.IkarusOrange
import com.example.ui.theme.IkarusOrangeSoft
import com.example.ui.theme.IkarusSlate
import com.example.ui.theme.IkarusSuccess

@Composable
fun MeetingRoomScreen(
    currentUser: TeamMember,
    participants: List<MeetingParticipant>,
    isInMeeting: Boolean,
    isMicActive: Boolean,
    micLevel: Float,
    isCameraOn: Boolean,
    isFrontCamera: Boolean,
    isScreenSharing: Boolean,
    screenFrame: ImageBitmap?,
    onJoinMeeting: (Boolean) -> Unit,
    onLeaveMeeting: () -> Unit,
    onToggleMic: (Boolean) -> Unit,
    onSetCameraEnabled: (Boolean) -> Unit,
    onFlipCamera: () -> Unit,
    onStartScreenShare: (Int, Intent) -> Unit,
    onStopScreenShare: () -> Unit
) {
    val context = LocalContext.current

    val audioPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            if (!isInMeeting) onJoinMeeting(true) else onToggleMic(true)
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            onSetCameraEnabled(true)
        }
    }

    val screenCaptureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK && result.data != null) {
            onStartScreenShare(result.resultCode, result.data!!)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(IkarusCream)
    ) {
        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Sesli & Görüntülü Oda",
                            style = MaterialTheme.typography.headlineMedium,
                            color = IkarusInk
                        )
                        Text(
                            text = "${participants.size} ekip üyesi odada",
                            style = MaterialTheme.typography.bodyMedium,
                            color = IkarusSlate
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (isInMeeting) Color(0xFFDCFCE7) else IkarusOrangeSoft
                    ) {
                        Text(
                            text = if (isInMeeting) "Bağlı" else "Beklemede",
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            style = MaterialTheme.typography.labelMedium,
                            color = if (isInMeeting) Color(0xFF15803D) else IkarusOrange
                        )
                    }
                }
            }

            // Live Screen Share Stage
            if (isScreenSharing) {
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        color = IkarusNavy,
                        border = BorderStroke(2.dp, IkarusOrange)
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(10.dp)
                                            .clip(CircleShape)
                                            .background(IkarusOrange)
                                    )
                                    Text(
                                        text = "Canlı Ekran Paylaşımı (${currentUser.fullName})",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = Color.White
                                    )
                                }
                                Button(
                                    onClick = onStopScreenShare,
                                    colors = ButtonDefaults.buttonColors(containerColor = IkarusDanger),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                ) {
                                    Text("Durdur", style = MaterialTheme.typography.labelMedium)
                                }
                            }

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(16f / 9f)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(IkarusNavySurface),
                                contentAlignment = Alignment.Center
                            ) {
                                if (screenFrame != null) {
                                    Image(
                                        bitmap = screenFrame,
                                        contentDescription = "Paylaşılan Ekran",
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else {
                                    Text(
                                        text = "Ekran görüntüsü yakalanıyor...",
                                        color = IkarusMuted,
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Self Video / Voice Card
            item {
                val animatedLevel by animateFloatAsState(
                    targetValue = if (isMicActive) micLevel else 0f,
                    label = "micLevel"
                )
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    color = IkarusNavy,
                    border = BorderStroke(
                        width = if (animatedLevel > 0.15f) 2.5.dp else 1.dp,
                        color = if (animatedLevel > 0.15f) IkarusSuccess else Color(0xFF233252)
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                MemberAvatar(fullName = currentUser.fullName, size = 40.dp)
                                Column {
                                    Text(
                                        text = "${currentUser.fullName} (Sen)",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = Color.White
                                    )
                                    Text(
                                        text = currentUser.roleTitle,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = IkarusMuted
                                    )
                                }
                            }
                            if (isCameraOn) {
                                FilledIconButton(
                                    onClick = onFlipCamera,
                                    colors = IconButtonDefaults.filledIconButtonColors(
                                        containerColor = IkarusNavySurface,
                                        contentColor = Color.White
                                    )
                                ) {
                                    Icon(Icons.Default.Cameraswitch, contentDescription = "Kamerayı Çevir")
                                }
                            }
                        }

                        if (isCameraOn) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(220.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(Color.Black)
                            ) {
                                LiveCameraPreview(
                                    useFrontCamera = isFrontCamera,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        } else {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(120.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(IkarusNavySurface),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = if (isMicActive) Icons.Default.GraphicEq else Icons.Default.HeadsetMic,
                                        contentDescription = null,
                                        tint = if (isMicActive) IkarusOrange else IkarusMuted,
                                        modifier = Modifier.size(34.dp)
                                    )
                                    Text(
                                        text = if (!isInMeeting) "Odaya katılmak için aşağıdaki kontrollere dokun"
                                        else if (isMicActive) "Sesli sohbet aktif • Mikrofon açık"
                                        else "Mikrofon kapalı • Kamera kapalı",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color(0xFFCBD5E1)
                                    )
                                }
                            }
                        }

                        if (isMicActive) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Mic,
                                    contentDescription = null,
                                    tint = IkarusSuccess,
                                    modifier = Modifier.size(16.dp)
                                )
                                LinearProgressIndicator(
                                    progress = { animatedLevel.coerceIn(0.05f, 1f) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(999.dp)),
                                    color = IkarusSuccess,
                                    trackColor = IkarusNavySurface,
                                    strokeCap = StrokeCap.Round
                                )
                            }
                        }
                    }
                }
            }

            // Other Active Participants
            item {
                Text(
                    text = "ODADAKİ EKİP ÜYELERİ",
                    style = MaterialTheme.typography.labelSmall,
                    color = IkarusSlate
                )
            }

            val others = participants.filter { it.memberId != currentUser.id }
            items(others, key = { it.memberId }) { person ->
                IkarusCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            MemberAvatar(
                                fullName = person.name,
                                size = 40.dp,
                                backgroundColor = IkarusNavy
                            )
                            Column {
                                Text(
                                    text = person.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = IkarusInk
                                )
                                Text(
                                    text = person.roleTitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = IkarusSlate
                                )
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (person.screenSharing) {
                                Icon(
                                    imageVector = Icons.Default.PresentToAll,
                                    contentDescription = "Ekran paylaşımı açık",
                                    tint = IkarusOrange
                                )
                            }
                            Icon(
                                imageVector = if (person.micOn) Icons.Default.Mic else Icons.Default.MicOff,
                                contentDescription = "Mikrofon durumu",
                                tint = if (person.micOn) IkarusSuccess else IkarusMuted
                            )
                            Icon(
                                imageVector = if (person.cameraOn) Icons.Default.Videocam else Icons.Default.VideocamOff,
                                contentDescription = "Kamera durumu",
                                tint = if (person.cameraOn) IkarusOrange else IkarusMuted
                            )
                        }
                    }
                }
            }
        }

        // Bottom Control Dock
        Surface(
            color = IkarusNavy,
            tonalElevation = 4.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Mic toggle
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    FilledIconButton(
                        onClick = {
                            val granted = ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.RECORD_AUDIO
                            ) == PackageManager.PERMISSION_GRANTED
                            if (granted) {
                                onToggleMic(true)
                            } else {
                                audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            }
                        },
                        colors = IconButtonDefaults.filledIconButtonColors(
                            containerColor = if (isMicActive) IkarusOrange else IkarusNavySurface,
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .size(52.dp)
                            .testTag("meeting_mic_button")
                    ) {
                        Icon(
                            imageVector = if (isMicActive) Icons.Default.Mic else Icons.Default.MicOff,
                            contentDescription = "Sesli Sohbet / Mikrofon"
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = if (isMicActive) "Mikrofon" else "Sessiz",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White
                    )
                }

                // Camera toggle
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    FilledIconButton(
                        onClick = {
                            if (isCameraOn) {
                                onSetCameraEnabled(false)
                            } else {
                                val granted = ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.CAMERA
                                ) == PackageManager.PERMISSION_GRANTED
                                if (granted) {
                                    onSetCameraEnabled(true)
                                } else {
                                    cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                                }
                            }
                        },
                        colors = IconButtonDefaults.filledIconButtonColors(
                            containerColor = if (isCameraOn) IkarusOrange else IkarusNavySurface,
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .size(52.dp)
                            .testTag("meeting_camera_button")
                    ) {
                        Icon(
                            imageVector = if (isCameraOn) Icons.Default.Videocam else Icons.Default.VideocamOff,
                            contentDescription = "Görüntü Aç / Kapat"
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = if (isCameraOn) "Görüntü Açık" else "Görüntü Aç",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White
                    )
                }

                // Screen share toggle
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    FilledIconButton(
                        onClick = {
                            if (isScreenSharing) {
                                onStopScreenShare()
                            } else {
                                val mgr = context.getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
                                screenCaptureLauncher.launch(mgr.createScreenCaptureIntent())
                            }
                        },
                        colors = IconButtonDefaults.filledIconButtonColors(
                            containerColor = if (isScreenSharing) IkarusOrange else IkarusNavySurface,
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .size(52.dp)
                            .testTag("meeting_screenshare_button")
                    ) {
                        Icon(
                            imageVector = if (isScreenSharing) Icons.Default.StopScreenShare else Icons.Default.PresentToAll,
                            contentDescription = "Ekran Paylaşımı"
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = if (isScreenSharing) "Paylaşılıyor" else "Ekran Paylaş",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White
                    )
                }

                // Join / Leave button
                if (isInMeeting) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        FilledIconButton(
                            onClick = onLeaveMeeting,
                            colors = IconButtonDefaults.filledIconButtonColors(
                                containerColor = IkarusDanger,
                                contentColor = Color.White
                            ),
                            modifier = Modifier
                                .size(52.dp)
                                .testTag("meeting_leave_button")
                        ) {
                            Icon(Icons.Default.CallEnd, contentDescription = "Odadan Ayrıl")
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Ayrıl",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White
                        )
                    }
                } else {
                    Button(
                        onClick = {
                            val granted = ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.RECORD_AUDIO
                            ) == PackageManager.PERMISSION_GRANTED
                            if (granted) onJoinMeeting(true)
                            else audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = IkarusSuccess),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .height(52.dp)
                            .testTag("meeting_join_button")
                    ) {
                        Text("Katıl", fontWeight = FontWeight.Bold, color = Color.White)
                    }
                }
            }
        }
    }
}

@Composable
private fun LiveCameraPreview(
    useFrontCamera: Boolean,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val previewView = remember { PreviewView(context) }

    DisposableEffect(useFrontCamera, lifecycleOwner) {
        val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
        val executor = ContextCompat.getMainExecutor(context)
        val listener = Runnable {
            try {
                val cameraProvider = cameraProviderFuture.get()
                val preview = Preview.Builder().build().also {
                    it.surfaceProvider = previewView.surfaceProvider
                }
                val selector = if (useFrontCamera) {
                    CameraSelector.DEFAULT_FRONT_CAMERA
                } else {
                    CameraSelector.DEFAULT_BACK_CAMERA
                }
                cameraProvider.unbindAll()
                cameraProvider.bindToLifecycle(lifecycleOwner, selector, preview)
            } catch (_: Exception) {
            }
        }
        cameraProviderFuture.addListener(listener, executor)

        onDispose {
            try {
                cameraProviderFuture.get().unbindAll()
            } catch (_: Exception) {
            }
        }
    }

    AndroidView(
        factory = { previewView },
        modifier = modifier
    )
}
