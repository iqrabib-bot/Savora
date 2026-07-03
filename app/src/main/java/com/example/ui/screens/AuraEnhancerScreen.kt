package com.example.ui.screens

import android.content.Context
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.foundation.BorderStroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import com.example.network.DeepAiService
import com.example.ui.components.*
import com.example.ui.theme.*
import kotlinx.coroutines.launch

@OptIn(ExperimentalAnimationApi::class)
@Composable
fun AuraEnhancerScreen(
    apiKey: String,
    snackbarHostState: SnackbarHostState
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var selectedImageUri by remember { mutableStateOf<Uri?>(null) }
    var restoredImageUrl by remember { mutableStateOf<String?>(null) }
    var isLoading by remember { mutableStateOf(false) }
    var errorState by remember { mutableStateOf<String?>(null) }

    // Save success confetti trigger
    var showConfetti by remember { mutableStateOf(false) }

    // Curtain reveal animation progress
    var revealTarget by remember { mutableStateOf(0f) }
    val revealProgress by animateFloatAsState(
        targetValue = revealTarget,
        animationSpec = tween(1500, easing = FastOutSlowInEasing),
        label = "CurtainReveal"
    )

    // Animated Badge Scale
    val badgeScale by animateFloatAsState(
        targetValue = if (restoredImageUrl != null && revealProgress >= 0.95f) 1.0f else 0.0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "BadgeScale"
    )

    // Image Picker launcher
    val pickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            selectedImageUri = uri
            restoredImageUrl = null
            revealTarget = 0f
            errorState = null
        }
    }

    // Permission launcher
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            pickerLauncher.launch("image/*")
        } else {
            errorState = "Gallery permission denied. Please allow access in settings to upload photos."
        }
    }

    fun requestUpload() {
        val permission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            android.Manifest.permission.READ_MEDIA_IMAGES
        } else {
            android.Manifest.permission.READ_EXTERNAL_STORAGE
        }

        val permissionCheck = ContextCompat.checkSelfPermission(context, permission)
        if (permissionCheck == android.content.pm.PackageManager.PERMISSION_GRANTED) {
            pickerLauncher.launch("image/*")
        } else {
            permissionLauncher.launch(permission)
        }
    }

    fun triggerEnhancement() {
        val uri = selectedImageUri ?: return
        isLoading = true
        errorState = null
        restoredImageUrl = null
        revealTarget = 0f

        scope.launch {
            try {
                val resultUrl = DeepAiService.enhanceImage(context, uri, apiKey)
                restoredImageUrl = resultUrl
                isLoading = false
                revealTarget = 1f // Trigger curtain reveal wipe
            } catch (e: Exception) {
                e.printStackTrace()
                isLoading = false
                errorState = e.localizedMessage ?: "Failed to upscale photo. Checking DeepAI connection..."
            }
        }
    }

    fun triggerSave() {
        val url = restoredImageUrl ?: return
        saveImageToGallery(context, url) { success, msg ->
            if (success) {
                showConfetti = true
                scope.launch {
                    snackbarHostState.showSnackbar("Saved! Enhanced photo saved in LuxeRestore gallery. ✨")
                }
            } else {
                scope.launch {
                    snackbarHostState.showSnackbar("Save Failed: $msg")
                }
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(AuroraBackground)
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(24.dp))

            // Screen Header
            Text(
                text = "Aura Enhancer",
                fontFamily = Exo2FontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 24.sp,
                color = Color.White
            )

            Text(
                text = "Transform blurry snapshots to crystal clear HD sharpness",
                fontFamily = NunitoFontFamily,
                fontWeight = FontWeight.Medium,
                fontSize = 12.sp,
                color = AuroraSecondary,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 4.dp, bottom = 28.dp)
            )

            // UPLOAD / PREVIEW CONTAINER
            if (selectedImageUri == null) {
                // Large Rounded Rectangle Upload Box with Marching Dashed Border (Violet)
                MarchingDashBorder(
                    color = AuroraSecondary,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(240.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(AuroraCardSurface.copy(alpha = 0.5f), RoundedCornerShape(16.dp))
                            .clickable { requestUpload() },
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.CloudUpload,
                            contentDescription = "Upload Photo",
                            tint = AuroraSecondary,
                            modifier = Modifier.size(52.dp)
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = "Upload Low Quality Image",
                            fontFamily = Exo2FontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            color = Color.White
                        )
                        Text(
                            text = "Supports blurry or pixelated snaps",
                            fontFamily = NunitoFontFamily,
                            fontSize = 11.sp,
                            color = AuroraTextSecondary,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                }
            } else {
                // Selected image is present but not yet processed
                if (restoredImageUrl == null) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(300.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .border(1.dp, AuroraSecondary.copy(alpha = 0.4f), RoundedCornerShape(16.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        AsyncImage(
                            model = selectedImageUri,
                            contentDescription = "Before processing",
                            modifier = Modifier.fillMaxSize(),
                            contentScale = androidx.compose.ui.layout.ContentScale.Crop
                        )
                        
                        // Replace button
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(12.dp)
                                .background(Color.Black.copy(alpha = 0.6f), RoundedCornerShape(8.dp))
                                .clickable { requestUpload() }
                                .padding(8.dp)
                        ) {
                            Text(
                                text = "Replace Photo",
                                fontFamily = Exo2FontFamily,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = AuroraSecondary
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(28.dp))

                    // Transform Button
                    GlowButton(
                        text = "Enhance with AI",
                        onClick = { triggerEnhancement() },
                        modifier = Modifier.fillMaxWidth()
                    )
                } else {
                    // Enhanced Image is ready, show compare slider + floating animated badge
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(350.dp)
                            .clip(RoundedCornerShape(16.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        if (revealProgress < 1.0f) {
                            // Curtain Wipe Reveal Animation
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .drawWithContent {
                                        clipRect(right = size.width * revealProgress) {
                                            this@drawWithContent.drawContent()
                                        }
                                    }
                            ) {
                                AsyncImage(
                                    model = restoredImageUrl,
                                    contentDescription = "Enhancing...",
                                    modifier = Modifier.fillMaxSize(),
                                    contentScale = androidx.compose.ui.layout.ContentScale.Crop
                                )
                            }
                        } else {
                            // Interactive Compare Slider
                            BeforeAfterSlider(
                                beforeImage = selectedImageUri!!,
                                afterImage = restoredImageUrl!!,
                                modifier = Modifier.fillMaxSize()
                            )
                        }

                        // Quality Upgraded floating badge flies in!
                        Box(
                            modifier = Modifier
                                .scale(badgeScale)
                                .align(Alignment.BottomCenter)
                                .padding(bottom = 20.dp)
                                .background(
                                    brush = Brush.horizontalGradient(
                                        colors = listOf(AuroraSecondary, AuroraPrimary)
                                    ),
                                    shape = RoundedCornerShape(50.dp)
                                )
                                .border(1.5.dp, AuroraHighlight, RoundedCornerShape(50.dp))
                                .padding(horizontal = 16.dp, vertical = 8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AutoAwesome,
                                    contentDescription = "Sparkles badge icon",
                                    tint = AuroraHighlight,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Quality Upgraded ✨",
                                    fontFamily = Exo2FontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp,
                                    color = Color.White
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(28.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        // Reset button
                        Button(
                            onClick = {
                                selectedImageUri = null
                                restoredImageUrl = null
                                revealTarget = 0f
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = AuroraCardSurface),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f).height(56.dp)
                        ) {
                            Icon(Icons.Default.Refresh, "Upload another", tint = AuroraSecondary)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("New", fontFamily = Exo2FontFamily, fontWeight = FontWeight.Bold, color = Color.White)
                        }

                        // Save to gallery button
                        Button(
                            onClick = { triggerSave() },
                            colors = ButtonDefaults.buttonColors(containerColor = AuroraHighlight),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f).height(56.dp)
                        ) {
                            Icon(Icons.Default.Save, "Save image", tint = AuroraBackground)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Save", fontFamily = Exo2FontFamily, fontWeight = FontWeight.Bold, color = AuroraBackground)
                        }
                    }
                }
            }

            // Beautiful error cards if operation fails
            AnimatedVisibility(
                visible = errorState != null,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                errorState?.let { error ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 28.dp),
                        colors = CardDefaults.cardColors(containerColor = AuroraCardSurface),
                        border = BorderStroke(1.dp, Color.Red.copy(alpha = 0.3f)),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(18.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(
                                imageVector = Icons.Default.ErrorOutline,
                                contentDescription = "Error icon",
                                tint = Color.Red,
                                modifier = Modifier.size(28.dp)
                            )
                            Spacer(modifier = Modifier.width(16.dp))
                            Column {
                                Text(
                                    text = "Enhancement Failed",
                                    fontFamily = Exo2FontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp,
                                    color = Color.White
                                )
                                Text(
                                    text = error,
                                    fontFamily = NunitoFontFamily,
                                    fontSize = 12.sp,
                                    color = AuroraTextSecondary,
                                    modifier = Modifier.padding(top = 4.dp, bottom = 12.dp)
                                )
                                Button(
                                    onClick = { triggerEnhancement() },
                                    colors = ButtonDefaults.buttonColors(containerColor = AuroraSecondary),
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text("Retry", fontFamily = Exo2FontFamily, fontWeight = FontWeight.Bold, color = Color.White)
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(48.dp))
        }

        // Shimmer Rotating Aurora arc Loading overlay
        if (isLoading) {
            AuroraLoadingOverlay(modifier = Modifier.align(Alignment.Center))
        }

        // Confetti effect overlay on Save
        ConfettiContainer(
            active = showConfetti,
            onFinished = { showConfetti = false },
            modifier = Modifier.fillMaxSize()
        )
    }
}
