package com.oakacademy.takephotowithcamerax

import android.Manifest
import android.app.Activity
import android.content.ContentValues
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Matrix
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.provider.MediaStore
import android.util.Log
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import androidx.camera.view.CameraController
import androidx.camera.view.LifecycleCameraController
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBackIosNew
import androidx.compose.material.icons.filled.Camera
import androidx.compose.material.icons.filled.Cameraswitch
import androidx.compose.material.icons.filled.Photo
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.rememberAsyncImagePainter
import com.oakacademy.takephotowithcamerax.ui.theme.TakePhotoWithCameraXTheme
import java.io.File
import java.util.concurrent.Executors

const val CAMERA_PERMISSION = Manifest.permission.CAMERA
const val WRITE_STORAGE_PERMISSION = Manifest.permission.WRITE_EXTERNAL_STORAGE
const val READ_STORAGE_PERMISSION = Manifest.permission.READ_EXTERNAL_STORAGE

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            TakePhotoWithCameraXTheme {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->

                    MainScreen(
                        paddingValues = innerPadding,
                        this
                    )

                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(
    paddingValues: PaddingValues,
    context: Activity,
    cameraXViewModel: CameraXViewModel = viewModel()
){
    var isUIVisible by remember { mutableStateOf(false) }
    var isPreviewVisible by remember { mutableStateOf(false) }
    //var capturedPhoto by remember { mutableStateOf< Bitmap?>(null) }
    var capturedPhoto by remember { mutableStateOf< Uri?>(null) }

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var showSheet by remember { mutableStateOf(false) }

    val controller = remember {
        LifecycleCameraController(context).apply {

            setEnabledUseCases(
                CameraController.IMAGE_CAPTURE,
                //CameraController.IMAGE_ANALYSIS,
                //CameraController.VIDEO_CAPTURE
            )

        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { permissionResultMap ->

        val cameraPermissionResult = permissionResultMap[CAMERA_PERMISSION] == true
        val writeStoragePermissionResult = permissionResultMap[WRITE_STORAGE_PERMISSION] == true
        val readStoragePermissionResult = permissionResultMap[READ_STORAGE_PERMISSION] == true

        isUIVisible = if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q){
            cameraPermissionResult && writeStoragePermissionResult && readStoragePermissionResult
        }else{
            cameraPermissionResult
        }

    }

    LaunchedEffect(Unit) {

        isUIVisible = hasCameraPermission(
            context,
            permissionLauncher
        )

    }

    if (isUIVisible){

        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            if (!isPreviewVisible){

                Column(
                    modifier = Modifier
                        .fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    TextButton(
                        onClick = {
                            isPreviewVisible = true
                        }
                    ) { Text("Take Photo", fontSize = 18.sp)}

                    capturedPhoto?.let {
                        Image(
                            painter = rememberAsyncImagePainter(model = it),
                            contentDescription = "Captured Photo"
                        )
                    }
                }

            }else{
                //Create Camera UI
                CameraPreview(
                    lifecycleCameraController = controller,
                    modifier = Modifier.fillMaxSize()
                )

                IconButton(
                    onClick = {
                        isPreviewVisible = false
                    },
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .offset(x = 16.dp, y = 16.dp)
                ) {

                    Icon(
                        imageVector = Icons.Default.ArrowBackIosNew,
                        contentDescription = "Go Back",
                        tint = MaterialTheme.colorScheme.onPrimary
                    )
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomCenter)
                        .padding(16.dp)
                ) {

                    IconButton(
                        onClick = {

                            cameraXViewModel.loadPhotosFromMediaStore(context)
                            showSheet = true

                        },
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Photo,
                            contentDescription = "Show Photos",
                            tint = MaterialTheme.colorScheme.onPrimary,
                        )
                    }

                    IconButton(
                        onClick = {

                            takePhoto(
                                controller = controller,
                                context = context,
                                onPhotoCaptured = { uri ->

                                    capturedPhoto = uri
                                    //isPreviewVisible = false

                                }
                            )

                        },
                        modifier = Modifier
                            .size(48.dp)
                            .align(Alignment.Center)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Camera,
                            contentDescription = "Take Photo",
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(48.dp)
                        )
                    }

                    IconButton(
                        onClick = {

                            controller.cameraSelector = if (controller.cameraSelector == CameraSelector.DEFAULT_BACK_CAMERA){
                                CameraSelector.DEFAULT_FRONT_CAMERA
                            }else{
                                CameraSelector.DEFAULT_BACK_CAMERA
                            }

                        },
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Cameraswitch,
                            contentDescription = "Switch camera",
                            tint = MaterialTheme.colorScheme.onPrimary,
                        )
                    }

                }

            }
        }

    }

    if (showSheet){

        ModalBottomSheet(

            onDismissRequest = {showSheet = false},
            sheetState = sheetState

        ) {

            if (cameraXViewModel.photoUris.isEmpty()){
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) { Text("There is no photo.") }
            }else{

                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(all = 8.dp)
                        .heightIn(
                            max = LocalConfiguration.current.screenHeightDp.dp / 2
                        )
                ) {

                    items(cameraXViewModel.photoUris){ uri ->

                        Image(
                            painter = rememberAsyncImagePainter(model = uri),
                            contentDescription = null,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(150.dp)
                                .padding(3.dp),
                            contentScale = ContentScale.Crop
                        )

                    }

                }

            }

        }

    }


}

private fun hasCameraPermission(
    context : Activity,
    cameraPermissionLauncher : ActivityResultLauncher<Array<String>>
) : Boolean{

    if (!context.packageManager.hasSystemFeature(PackageManager.FEATURE_CAMERA_ANY)){
        Toast.makeText(
            context,
            "Your device doesn't support camera",
            Toast.LENGTH_SHORT
        ).show()
        return false
    }

    val permissions = arrayOf(
        CAMERA_PERMISSION,
        WRITE_STORAGE_PERMISSION,
        READ_STORAGE_PERMISSION
    )

    return if (permissions.all { ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED }){

        true

    }else{
        cameraPermissionLauncher.launch(permissions)
        false
    }

}

private fun createOutputOptions(
    context: Activity
) : ImageCapture.OutputFileOptions{

    val fileName = "IMG_${System.currentTimeMillis()}.jpg"

    val contentValues = ContentValues().apply {

        put(MediaStore.Images.Media.DISPLAY_NAME,fileName)
        put(MediaStore.Images.Media.MIME_TYPE,"image/jpeg")

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q){
            put(MediaStore.Images.Media.RELATIVE_PATH,"Pictures/CameraXApp")
        }else{

            val pictureDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES)
            val targetDir = File(pictureDir,"CameraXApp").apply {
                if (!exists()){
                    mkdirs()
                }
            }
            val imageFile = File(targetDir,fileName)
            put(MediaStore.Images.Media.DATA,imageFile.absolutePath)

        }

    }

    val outputFileOptions = ImageCapture.OutputFileOptions.Builder(
        context.contentResolver,
        MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
        contentValues
    ).build()

    return outputFileOptions

}

private fun takePhoto(
    controller : LifecycleCameraController,
    context: Activity,
    onPhotoCaptured:(Uri?)-> Unit
){

    controller.takePicture(
        createOutputOptions(context),
        ContextCompat.getMainExecutor(context),
        object : ImageCapture.OnImageSavedCallback{
            override fun onImageSaved(outputFileResults: ImageCapture.OutputFileResults) {

                onPhotoCaptured(outputFileResults.savedUri)
                Toast.makeText(
                    context,
                    "Photo captured",
                    Toast.LENGTH_SHORT
                ).show()

            }

            override fun onError(exception: ImageCaptureException) {

                Toast.makeText(
                    context,
                    exception.localizedMessage,
                    Toast.LENGTH_SHORT
                ).show()

            }

        }
    )

    /*
    controller.takePicture(
        ContextCompat.getMainExecutor(context),
        object : ImageCapture.OnImageCapturedCallback(){

            override fun onCaptureSuccess(image: ImageProxy) {
                super.onCaptureSuccess(image)

                val rotationDegrees = image.imageInfo.rotationDegrees
                Log.d("DeviceRotationDegrees:",rotationDegrees.toString())

                val matrix = Matrix().apply {
                    postRotate(rotationDegrees.toFloat())
                }

                val rotatedBitmap = Bitmap.createBitmap(
                    image.toBitmap(),
                    0,
                    0,
                    image.toBitmap().width,
                    image.toBitmap().height,
                    matrix,
                    true
                )

                onPhotoCaptured(rotatedBitmap)
                Toast.makeText(
                    context,
                    "Photo captured",
                    Toast.LENGTH_SHORT
                ).show()

            }

            override fun onError(exception: ImageCaptureException) {
                super.onError(exception)

                Toast.makeText(
                    context,
                    exception.localizedMessage,
                    Toast.LENGTH_SHORT
                ).show()

            }

        }
    )*/

}




















