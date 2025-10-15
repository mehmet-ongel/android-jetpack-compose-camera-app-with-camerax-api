package com.oakacademy.takephotowithcamerax

import android.content.ContentUris
import android.content.Context
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import androidx.compose.runtime.mutableStateListOf
import androidx.lifecycle.ViewModel

class CameraXViewModel : ViewModel() {

    private val _photoUris = mutableStateListOf<Uri>()
    val photoUris : List<Uri> get() = _photoUris

    fun loadPhotosFromMediaStore(context: Context){

        val contentResolver = context.contentResolver
        val images = mutableListOf<Uri>()

        val isQPlus = Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q
        val mediaLocation = MediaStore.Images.Media.EXTERNAL_CONTENT_URI

        val projection = if (isQPlus){
            arrayOf(
                MediaStore.Images.Media._ID,
                MediaStore.Images.Media.RELATIVE_PATH, //Pictures/CameraApp
                //MediaStore.Images.Media.DISPLAY_NAME, //IMG_132.jpg
                //MediaStore.Images.Media.DATE_ADDED
            )
        }else{

            arrayOf(
                MediaStore.Images.Media._ID,
                MediaStore.Images.Media.DATA, //storage/emulated/0/Pictures/CameraApp/IMG_123.jpg
                //MediaStore.Images.Media.DISPLAY_NAME,
                //MediaStore.Images.Media.DATE_ADDED
            )

        }

        val selection : String?
        val selectionArgs : Array<String>?

        if (isQPlus){
            selection = "${MediaStore.Images.Media.RELATIVE_PATH} = ?"
            selectionArgs = arrayOf("Pictures/CameraXApp/")
        }else{
            selection = "${MediaStore.Images.Media.DATA} LIKE ?"
            selectionArgs = arrayOf("%/Pictures/CameraXApp/%")
        }

        val sortOrder = "${MediaStore.Images.Media.DATE_ADDED} DESC"

        contentResolver.query(
            mediaLocation,
            projection,
            selection,
            selectionArgs,
            sortOrder
        )?.use { cursor ->

            val idColumn = cursor.getColumnIndexOrThrow(MediaStore.Images.Media._ID)

            while (cursor.moveToNext()){

                val imageId = cursor.getLong(idColumn)
                val imageUri = ContentUris.withAppendedId(mediaLocation,imageId)

                images.add(imageUri)

            }

        }

        _photoUris.apply {
            clear()
            addAll(images)
        }

    }

}