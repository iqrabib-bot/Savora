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
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.DownloadDone
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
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
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalAnimationApi::class)
@Composable
fun MemoryRestorerScreen(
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

    fun triggerRestore() {
        val uri = selectedImageUri ?: return
        isLoading = true
        errorState = null
        restoredImageUrl = null
        revealTarget = 0f

        scope.launch {
            try {
                val resultUrl = DeepAiService.restoreImage(context, uri, apiKey)
                restoredImageUrl = resultUrl
                isLoading = false
                revealTarget = 1f // trigger curtain wipe reveal
            } catch (e: Exception) {
                e.printStackTrace()
                isLoading = false
                errorState = e.localizedMessage ?: "Failed to process photo. Please check your network connection & API key."
            }
        }
    }

    fun triggerSave() {
        val url = restoredImageUrl ?: return
        saveImageToGallery(context, url) { success, msg ->
            if (success) {
                showConfetti = true
                scope.launch {
                    snackbarHostState.showSnackbar("Saved! Photo added to LuxeRestore gallery. ✨")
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
                text = "Memory Restorer",
                fontFamily = Exo2FontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 24.sp,
                color = Color.White
            )

            Text(
                text = "Revive scratched, torn or damaged old photos",
                fontFamily = NunitoFontFamily,
                fontWeight = FontWeight.Medium,
                fontSize = 12.sp,
                color = AuroraPrimary,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 4.dp, bottom = 28.dp)
            )

            // UPLOAD / PREVIEW CONTAINER
            if (selectedImageUri == null) {
                // Large Rounded Rectangle Upload Box with Marching Dashed Border
                MarchingDashBorder(
                    color = AuroraPrimary,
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
                            tint = AuroraPrimary,
                            modifier = Modifier.size(52.dp)
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = "Upload Damaged Memory",
                            fontFamily = Exo2FontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            color = Color.White
                        )
                        Text(
                            text = "Supports old, scratched, or torn photos",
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
                            .border(1.dp, AuroraPrimary.copy(alpha = 0.4f), RoundedCornerShape(16.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        AsyncImage(
                            model = selectedImageUri,
                            contentDescription = "Before processing",
                            modifier = Modifier.fillMaxSize(),
                            contentScale = androidx.compose.ui.layout.ContentScale.Crop
                        )
                        
                        // Small replace handle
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
                                color = AuroraPrimary
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(28.dp))

                    // Transform Button
                    GlowButton(
                        text = "Restore with AI",
                        onClick = { triggerRestore() },
                        modifier = Modifier.fillMaxWidth()
                    )
                } else {
                    // Restored image is loaded, show before/after slider with curtain reveal first
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(350.dp)
                            .clip(RoundedCornerShape(16.dp))
                    ) {
                        if (revealProgress < 1.0f) {
                            // Curtain Wipe Reveal Animation Layer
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
                                    contentDescription = "Restoring...",
                                    modifier = Modifier.fillMaxSize(),
                                    contentScale = androidx.compose.ui.layout.ContentScale.Crop
                                )
                            }
                        } else {
                            // Interactive Before/After Comparison Slider once curtain wipe finishes
                            BeforeAfterSlider(
                                beforeImage = selectedImageUri!!,
                                afterImage = restoredImageUrl!!,
                                modifier = Modifier.fillMaxSize()
                            )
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
                            Icon(Icons.Default.Refresh, "Upload another", tint = AuroraPrimary)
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
                                    text = "Restoration Failed",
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
                                    onClick = { triggerRestore() },
                                    colors = ButtonDefaults.buttonColors(containerColor = AuroraPrimary),
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text("Retry", fontFamily = Exo2FontFamily, fontWeight = FontWeight.Bold, color = AuroraBackground)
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

// MediaStore Downloader implementation helper
fun saveImageToGallery(context: Context, imageUrl: String, onResult: (Boolean, String?) -> Unit) {
    CoroutineScope(Dispatchers.IO).launch {
        try {
            val client = okhttp3.OkHttpClient()
            val request = okhttp3.Request.Builder().url(imageUrl).build()
            val response = client.newCall(request).execute()
            if (!response.isSuccessful) {
                withContext(Dispatchers.Main) {
                    onResult(false, "Network download failed")
                }
                return@launch
            }
            val bytes = response.body?.bytes()
            if (bytes == null) {
                withContext(Dispatchers.Main) {
                    onResult(false, "Empty image stream")
                }
                return@launch
            }
            val bitmap = android.graphics.BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
            if (bitmap == null) {
                withContext(Dispatchers.Main) {
                    onResult(false, "Decoding downloaded image bytes failed")
                }
                return@launch
            }

            val filename = "LuxeRestore_${System.currentTimeMillis()}.jpg"
            val contentValues = android.content.ContentValues().apply {
                put(android.provider.MediaStore.MediaColumns.DISPLAY_NAME, filename)
                put(android.provider.MediaStore.MediaColumns.MIME_TYPE, "image/jpeg")
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(android.provider.MediaStore.MediaColumns.RELATIVE_PATH, android.os.Environment.DIRECTORY_PICTURES + "/LuxeRestore")
                    put(android.provider.MediaStore.MediaColumns.IS_PENDING, 1)
                }
            }

            val resolver = context.contentResolver
            val uri = resolver.insert(android.provider.MediaStore.Images.Media.EXTERNAL_CONTENT_URI, contentValues)
            if (uri == null) {
                withContext(Dispatchers.Main) {
                    onResult(false, "Failed to insert entry in MediaStore")
                }
                return@launch
            }

            resolver.openOutputStream(uri)?.use { outputStream ->
                bitmap.compress(android.graphics.Bitmap.CompressFormat.JPEG, 100, outputStream)
            }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                contentValues.clear()
                contentValues.put(android.provider.MediaStore.MediaColumns.IS_PENDING, 0)
                resolver.update(uri, contentValues, null, null)
            }

            withContext(Dispatchers.Main) {
                onResult(true, "Successfully saved to gallery")
            }
        } catch (e: Exception) {
            e.printStackTrace()
            withContext(Dispatchers.Main) {
                onResult(false, e.localizedMessage ?: "Unknown saving error")
            }
        }
    }
}
