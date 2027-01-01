package com.fantasticefive.calma.navigation

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fantasticefive.calma.feature.student.*
import com.fantasticefive.calma.feature.auth.ui.demoMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
internal fun StudentIdentity(actions: Actions) {
    val session by actions.model.session.collectAsStateWithLifecycle()
    if (demoMode) {
        val name = homeDisplayName(session, true) { null }
        actions.studentJournal?.avatar?.let { Image(it.asImageBitmap(), "Foto profil demo", Modifier.size(80.dp)) }
        Text(actions.studentJournal?.displayName ?: name ?: "Mahasiswa")
        return
    }
    val active = session as? com.fantasticefive.calma.feature.auth.data.Session.Active ?: return
    key(active.instance) {
        var attempt by remember { mutableIntStateOf(0) }
        var failed by remember { mutableStateOf(false) }
        var loading by remember { mutableStateOf(true) }
        var name by remember { mutableStateOf<String?>(null) }
        LaunchedEffect(attempt) {
            loading = true
            failed = false
            try {
                val profile = actions.model.foundation?.me()
                if (profile != null && profile.id == active.account && profile.role == "student") name = profile.display_name
                else failed = true
            } catch (_: com.fantasticefive.calma.feature.auth.data.AuthFailure) {
                failed = true
            } finally {
                loading = false
            }
        }
        when {
            loading -> CircularProgressIndicator()
            failed -> {
                Text("Profil belum dapat dimuat.")
                TextButton({ attempt++ }) { Text("Coba lagi") }
            }
            else -> Text(name?.takeIf { it.isNotBlank() } ?: "Mahasiswa")
        }
    }
}

@Composable
internal fun DemoAvatar(store: StudentJournal) {
    val resolver = LocalContext.current.contentResolver
    var uri by remember { mutableStateOf<android.net.Uri?>(null) }
    var preview by remember { mutableStateOf<Bitmap?>(null) }
    var error by remember { mutableStateOf(false) }
    var remove by remember { mutableStateOf(false) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) {
        preview = null
        uri = it
        error = false
    }
    LaunchedEffect(uri) {
        val selected = uri ?: return@LaunchedEffect
        preview = withContext(Dispatchers.IO) {
            try {
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                resolver.openInputStream(selected)?.use { BitmapFactory.decodeStream(it, null, bounds) }
                if (bounds.outMimeType !in listOf("image/jpeg", "image/png") ||
                    bounds.outWidth !in 1..8192 || bounds.outHeight !in 1..8192) return@withContext null
                val options = BitmapFactory.Options()
                while (maxOf(bounds.outWidth, bounds.outHeight) / options.inSampleSize.coerceAtLeast(1) > 512)
                    options.inSampleSize = options.inSampleSize.coerceAtLeast(1) * 2
                resolver.openInputStream(selected)?.use { BitmapFactory.decodeStream(it, null, options) }
            } catch (_: java.io.IOException) { null } catch (_: SecurityException) { null }
        }
        error = preview == null
    }
    Text("Avatar demo · Gunakan gambar sintetis PNG atau JPEG.")
    Button({ picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }) { Text("Pilih gambar") }
    if (error) Text("Gambar tidak dapat dibuka. Pilih gambar lain.")
    preview?.let { image ->
        Image(image.asImageBitmap(), "Pratinjau avatar", Modifier.size(96.dp))
        TextButton({ store.avatar = image; preview = null; uri = null }) { Text("Gunakan dalam sesi demo") }
        TextButton({ preview = null; uri = null }) { Text("Batalkan") }
    }
    store.avatar?.let {
        Image(it.asImageBitmap(), "Avatar sesi demo", Modifier.size(96.dp))
        TextButton({ remove = true }) { Text("Hapus avatar") }
    }
    if (remove) com.fantasticefive.calma.core.designsystem.CalmaDialog("Hapus avatar?", "Foto akan dihapus dari profil demo.", "Hapus",
        { store.avatar = null; remove = false }, { remove = false })
}
