package com.example.ui.profile

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.util.UUID

// The only photo source is an image explicitly selected by the user.
private fun decodeProfilePhoto(context: Context, uri: Uri, limit: Int): Bitmap? {
    return if (Build.VERSION.SDK_INT >= 28) {
        val source = if (uri.scheme == "file") ImageDecoder.createSource(File(requireNotNull(uri.path)))
            else ImageDecoder.createSource(context.contentResolver, uri)
        ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            val largest = maxOf(info.size.width, info.size.height)
            if (largest > limit) {
                val ratio = limit.toFloat() / largest
                decoder.setTargetSize(maxOf(1, (info.size.width * ratio).toInt()),
                    maxOf(1, (info.size.height * ratio).toInt()))
            }
        }
    } else {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        var sample = 1
        while (maxOf(bounds.outWidth, bounds.outHeight) / sample > limit) sample *= 2
        val options = BitmapFactory.Options().apply { inSampleSize = sample }
        context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, options) }
    }
}

internal fun importProfilePhoto(context: Context, uri: Uri): String {
    val bitmap = decodeProfilePhoto(context, uri, 1024) ?: throw IOException("Invalid image")
    val file = File(context.filesDir, "profile_photo_" + UUID.randomUUID() + ".jpg")
    try {
        file.outputStream().use {
            if (!bitmap.compress(Bitmap.CompressFormat.JPEG, 92, it)) throw IOException("Photo encoding failed")
        }
        return Uri.fromFile(file).toString()
    } catch (error: Exception) {
        file.delete()
        throw error
    } finally {
        bitmap.recycle()
    }
}

internal fun deletePrivateProfilePhoto(context: Context, uri: String) {
    if (uri.isBlank()) return
    val parsed = Uri.parse(uri)
    if (parsed.scheme != "file") return
    val file = File(parsed.path ?: return)
    if (file.parentFile == context.filesDir && file.name.startsWith("profile_photo_")) file.delete()
}

@Composable
fun ProfilePhoto(
    photoUri: String,
    displayName: String,
    modifier: Modifier = Modifier,
    contentDescription: String = "Profile photo"
) {
    val context = LocalContext.current
    val bitmap by produceState<Bitmap?>(null, photoUri) {
        value = null
        if (photoUri.isNotBlank()) {
            value = withContext(Dispatchers.IO) {
                try { decodeProfilePhoto(context, Uri.parse(photoUri), 512) }
                catch (error: Exception) { null }
            }
        }
    }
    val initials = displayName.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
        .take(2).joinToString("") { it.take(1).uppercase() }.ifBlank { "T" }
    Box(modifier.clip(CircleShape).background(MaterialTheme.colorScheme.primaryContainer)
        .semantics { this.contentDescription = contentDescription },
        contentAlignment = Alignment.Center) {
        val image = bitmap
        if (image != null) Image(image.asImageBitmap(), contentDescription = null,
            modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        else Text(initials, color = MaterialTheme.colorScheme.onPrimaryContainer,
            style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
    }
}
