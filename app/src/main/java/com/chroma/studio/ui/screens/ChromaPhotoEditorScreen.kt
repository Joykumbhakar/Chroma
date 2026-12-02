package com.chroma.studio.ui.screens

import android.net.Uri
import androidx.compose.runtime.Composable

/**
 * Backward-compatible delegator forwarding any legacy ChromaPhotoEditorScreen calls
 * to the upgraded unified [PostStudioScreen].
 */
@Composable
fun ChromaPhotoEditorScreen(
    photoUri: Uri = Uri.EMPTY,
    photoUris: List<Uri> = listOfNotNull(photoUri.takeIf { it != Uri.EMPTY }),
    initialIndex: Int = 0,
    exportButtonLabel: String = "Export",
    onExportSuccess: ((Uri) -> Unit)? = null,
    onExportAllSuccess: ((List<Uri>) -> Unit)? = null,
    onExportUri: ((Uri) -> Unit)? = null,
    onBack: () -> Unit = {}
) {
    PostStudioScreen(
        initialPhotoUri = photoUri,
        initialPhotoUris = photoUris,
        initialIndex = initialIndex,
        exportButtonLabel = exportButtonLabel,
        onExportSuccess = { uri ->
            onExportUri?.invoke(uri)
            onExportSuccess?.invoke(uri)
        },
        onExportAllSuccess = onExportAllSuccess,
        onBack = onBack
    )
}
