package com.example.paidal_stepcounterapp

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.view.View
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStream
import java.time.LocalDate
import java.time.format.DateTimeFormatter

@Composable
fun LeafBadgeDialog(
    userName: String = "Eco Warrior",
    steps: Int,
    date: String,
    onDismiss: () -> Unit,
    onShare: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var isSharing by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color.Transparent),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Badge Card
            LeafBadgeCard(
                userName = userName,
                steps = steps,
                date = date
            )

            // Error message
            errorMessage?.let { error ->
                Card(
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = Color(0xFFDC2626).copy(alpha = 0.2f)
                    ),
                    border = BorderStroke(1.dp, Color(0xFFDC2626))
                ) {
                    Text(
                        text = error,
                        modifier = Modifier.padding(12.dp),
                        color = Color(0xFFFCA5A5),
                        fontSize = 13.sp
                    )
                }
            }

            // Action Buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .weight(1f)
                        .height(56.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = Color.White
                    ),
                    border = BorderStroke(2.dp, Color.White.copy(alpha = 0.5f))
                ) {
                    Text("Close", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                }

                Button(
                    onClick = {
                        scope.launch {
                            try {
                                isSharing = true
                                errorMessage = null

                                android.util.Log.d("LeafBadge", "Starting share process...")

                                val bitmap = captureBadgeAsBitmap(context, userName, steps, date)
                                if (bitmap == null) {
                                    errorMessage = "Failed to create badge image"
                                    android.util.Log.e("LeafBadge", "Bitmap is null")
                                    isSharing = false
                                    return@launch
                                }

                                android.util.Log.d("LeafBadge", "Bitmap created: ${bitmap.width}x${bitmap.height}")

                                val fileName = "paidal_leaf_badge_${System.currentTimeMillis()}.png"
                                val uri = saveBitmapToFile(context, bitmap, fileName)

                                if (uri == null) {
                                    errorMessage = "Failed to save badge image"
                                    android.util.Log.e("LeafBadge", "URI is null")
                                    isSharing = false
                                    return@launch
                                }

                                android.util.Log.d("LeafBadge", "Image saved, sharing...")

                                shareImage(context, uri)

                                kotlinx.coroutines.delay(500)
                                onShare()
                            } catch (e: Exception) {
                                android.util.Log.e("LeafBadge", "Share error", e)
                                errorMessage = "Error: ${e.message}"
                            } finally {
                                isSharing = false
                            }
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(56.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF10B981)
                    ),
                    enabled = !isSharing
                ) {
                    if (isSharing) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(24.dp),
                            color = Color.White,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.baseline_share_24),
                                contentDescription = null,
                                modifier = Modifier.size(20.dp)
                            )
                            Text("Share", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun LeafBadgeCard(
    userName: String,
    steps: Int,
    date: String
) {
    Card(
        modifier = Modifier
            .width(340.dp)
            .height(460.dp),
        shape = RoundedCornerShape(32.dp),
        colors = CardDefaults.cardColors(
            containerColor = Color(0xFF0F172A)
        ),
        elevation = CardDefaults.cardElevation(8.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0xFF064E3B),
                            Color(0xFF0F172A),
                            Color(0xFF020617)
                        )
                    )
                )
        ) {
            // Decorative circles
            Box(
                modifier = Modifier
                    .size(200.dp)
                    .offset(x = (-80).dp, y = (-80).dp)
                    .background(
                        Color(0xFF10B981).copy(alpha = 0.1f),
                        CircleShape
                    )
            )
            Box(
                modifier = Modifier
                    .size(150.dp)
                    .align(Alignment.BottomEnd)
                    .offset(x = 60.dp, y = 60.dp)
                    .background(
                        Color(0xFF34D399).copy(alpha = 0.08f),
                        CircleShape
                    )
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // Header
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "🎉 Achievement Unlocked! 🎉",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFFBBF24),
                        textAlign = TextAlign.Center
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.directionwalk),
                            contentDescription = null,
                            tint = Color(0xFF10B981),
                            modifier = Modifier.size(24.dp)
                        )
                        Text(
                            text = "Paidal",
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF10B981)
                        )
                    }
                }

                // Main Badge
                Box(
                    modifier = Modifier
                        .size(160.dp)
                        .background(
                            brush = Brush.linearGradient(
                                colors = listOf(Color(0xFF10B981), Color(0xFF34D399))
                            ),
                            shape = CircleShape
                        )
                        .border(
                            width = 4.dp,
                            brush = Brush.linearGradient(
                                colors = listOf(Color(0xFFFBBF24), Color(0xFFEAB308))
                            ),
                            shape = CircleShape
                        )
                        .padding(4.dp)
                        .background(
                            Color(0xFF064E3B).copy(alpha = 0.9f),
                            CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.leaves),
                            contentDescription = null,
                            modifier = Modifier.size(64.dp)
                        )
                        Text(
                            text = "Green Leaf",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Text(
                            text = "Badge",
                            fontSize = 14.sp,
                            color = Color(0xFF6EE7B7)
                        )
                    }
                }

                // Achievement Details
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = Color(0xFF1E293B).copy(alpha = 0.7f)
                        ),
                        border = BorderStroke(1.dp, Color(0xFF10B981).copy(alpha = 0.3f))
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Day One Eco Starter",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                textAlign = TextAlign.Center
                            )

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(16.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = String.format("%,d", steps),
                                        fontSize = 24.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF10B981)
                                    )
                                    Text(
                                        text = "steps",
                                        fontSize = 12.sp,
                                        color = Color(0xFF6EE7B7)
                                    )
                                }

                                Box(
                                    modifier = Modifier
                                        .size(4.dp)
                                        .background(Color(0xFF475569), CircleShape)
                                )

                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = date,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = Color.White
                                    )
                                    Text(
                                        text = "completed",
                                        fontSize = 12.sp,
                                        color = Color(0xFF6EE7B7)
                                    )
                                }
                            }
                        }
                    }

                    // User Name
                    Text(
                        text = userName,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF10B981),
                        textAlign = TextAlign.Center
                    )

                    // Footer Message
                    Text(
                        text = "Every step plants trees 🌱",
                        fontSize = 13.sp,
                        color = Color(0xFF6EE7B7),
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

// Capture the badge as a bitmap
suspend fun captureBadgeAsBitmap(
    context: Context,
    userName: String,
    steps: Int,
    date: String
): Bitmap? = withContext(Dispatchers.Main) {
    try {
        android.util.Log.d("LeafBadge", "Creating ComposeView...")

        val density = context.resources.displayMetrics.density
        val width = (340 * density).toInt()
        val height = (460 * density).toInt()

        android.util.Log.d("LeafBadge", "Target size: ${width}x${height}, density: $density")

        // Create a frame layout to host the compose view
        val frameLayout = android.widget.FrameLayout(context).apply {
            layoutParams = android.widget.FrameLayout.LayoutParams(width, height)
        }

        val composeView = ComposeView(context).apply {
            layoutParams = android.widget.FrameLayout.LayoutParams(
                android.widget.FrameLayout.LayoutParams.MATCH_PARENT,
                android.widget.FrameLayout.LayoutParams.MATCH_PARENT
            )
            setContent {
                LeafBadgeCard(
                    userName = userName,
                    steps = steps,
                    date = date
                )
            }
        }

        frameLayout.addView(composeView)

        android.util.Log.d("LeafBadge", "Measuring and laying out view...")

        // Measure and layout
        val widthSpec = View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY)
        val heightSpec = View.MeasureSpec.makeMeasureSpec(height, View.MeasureSpec.EXACTLY)

        frameLayout.measure(widthSpec, heightSpec)
        frameLayout.layout(0, 0, width, height)

        // Force compose to settle
        kotlinx.coroutines.delay(100)

        android.util.Log.d("LeafBadge", "Creating bitmap...")

        // Create bitmap and draw
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        // Draw a background to ensure visibility
        canvas.drawColor(android.graphics.Color.parseColor("#0F172A"))

        frameLayout.draw(canvas)

        android.util.Log.d("LeafBadge", "Bitmap created successfully: ${bitmap.width}x${bitmap.height}")

        bitmap
    } catch (e: Exception) {
        android.util.Log.e("LeafBadge", "Error capturing bitmap: ${e.message}", e)
        e.printStackTrace()
        null
    }
}

// Save bitmap to file
suspend fun saveBitmapToFile(context: Context, bitmap: Bitmap, fileName: String): Uri? =
    withContext(Dispatchers.IO) {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                // Use MediaStore for Android 10+
                val contentValues = ContentValues().apply {
                    put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
                    put(MediaStore.MediaColumns.MIME_TYPE, "image/png")
                    put(MediaStore.MediaColumns.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/Paidal")
                    put(MediaStore.MediaColumns.IS_PENDING, 1)
                }

                val uri = context.contentResolver.insert(
                    MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                    contentValues
                )

                uri?.let {
                    context.contentResolver.openOutputStream(it)?.use { outputStream ->
                        bitmap.compress(Bitmap.CompressFormat.PNG, 100, outputStream)
                        outputStream.flush()
                    }

                    // Mark as not pending anymore
                    contentValues.clear()
                    contentValues.put(MediaStore.MediaColumns.IS_PENDING, 0)
                    context.contentResolver.update(it, contentValues, null, null)
                }

                android.util.Log.d("LeafBadge", "Image saved to MediaStore: $uri")
                uri
            } else {
                // Use cache directory for older Android versions
                val directory = File(context.cacheDir, "shared_images")
                if (!directory.exists()) {
                    directory.mkdirs()
                }

                val file = File(directory, fileName)
                FileOutputStream(file).use { outputStream ->
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, outputStream)
                    outputStream.flush()
                }

                val uri = FileProvider.getUriForFile(
                    context,
                    "${context.packageName}.fileprovider",
                    file
                )

                android.util.Log.d("LeafBadge", "Image saved to cache: $uri")
                uri
            }
        } catch (e: Exception) {
            android.util.Log.e("LeafBadge", "Error saving bitmap", e)
            null
        }
    }

// Share the image
fun shareImage(context: Context, uri: Uri) {
    try {
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(
                Intent.EXTRA_TEXT,
                "I just earned my Green Leaf Badge on Paidal! 🌱 Every step plants trees! #Paidal #EcoWarrior #EveryStepCounts"
            )
            putExtra(Intent.EXTRA_SUBJECT, "My Paidal Achievement 🌱")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }

        val chooser = Intent.createChooser(shareIntent, "Share your Green Leaf Badge")
        chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(chooser)

        android.util.Log.d("LeafBadge", "Share intent launched successfully")
    } catch (e: Exception) {
        android.util.Log.e("LeafBadge", "Error sharing image", e)
        android.widget.Toast.makeText(
            context,
            "Unable to share image. Please try again.",
            android.widget.Toast.LENGTH_SHORT
        ).show()
    }
}

// Add this to your AndroidManifest.xml:
/*
<provider
    android:name="androidx.core.content.FileProvider"
    android:authorities="${applicationId}.fileprovider"
    android:exported="false"
    android:grantUriPermissions="true">
    <meta-data
        android:name="android.support.FILE_PROVIDER_PATHS"
        android:resource="@xml/file_paths" />
</provider>

<!-- Also add these permissions -->
<uses-permission android:name="android.permission.READ_EXTERNAL_STORAGE" />
<uses-permission android:name="android.permission.WRITE_EXTERNAL_STORAGE"
    android:maxSdkVersion="28" />
*/

// Create res/xml/file_paths.xml:
/*
<?xml version="1.0" encoding="utf-8"?>
<paths>
    <external-path name="external_files" path="." />
    <external-files-path name="my_images" path="Pictures" />
</paths>
*/