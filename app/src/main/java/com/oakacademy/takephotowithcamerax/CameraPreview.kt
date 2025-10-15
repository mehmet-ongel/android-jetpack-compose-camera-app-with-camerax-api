package com.oakacademy.takephotowithcamerax

import androidx.camera.view.LifecycleCameraController
import androidx.camera.view.PreviewView
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.LocalLifecycleOwner

@Composable
fun CameraPreview(
    lifecycleCameraController : LifecycleCameraController,
    modifier: Modifier = Modifier
){

    val lifecycleOwner = LocalLifecycleOwner.current

    AndroidView(
        factory = { ctx ->
            PreviewView(ctx).apply {
                controller = lifecycleCameraController
                lifecycleCameraController.bindToLifecycle(lifecycleOwner)
            }
        },
        modifier = modifier,
        update = { previewView ->
            previewView.controller = lifecycleCameraController
            lifecycleCameraController.bindToLifecycle(lifecycleOwner)
        }
    )

}