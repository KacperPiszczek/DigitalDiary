package com.example.digitaldiary

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.SeekBar
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.digitaldiary.customview.PhotoEditorView
import java.io.ByteArrayOutputStream
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class PhotoEditorActivity : AppCompatActivity() {

    companion object {
        const val EXTRA_IMAGE_URI = "image_uri"
        const val EXTRA_EDITED_PHOTO = "edited_photo"

        private const val MAX_IMAGE_DIMENSION = 1280
        private const val MAX_PHOTO_BYTES = 700 * 1024
    }

    private lateinit var photoEditorView: PhotoEditorView
    private lateinit var overlayTextInput: EditText

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_photo_editor)

        photoEditorView = findViewById(R.id.photoEditorView)
        overlayTextInput = findViewById(R.id.etPhotoOverlayText)

        val imageUriString = intent.getStringExtra(EXTRA_IMAGE_URI)

        if (imageUriString == null) {
            finish()
            return
        }

        loadImage(Uri.parse(imageUriString))

        overlayTextInput.addTextChangedListener(
            object : android.text.TextWatcher {
                override fun beforeTextChanged(
                    s: CharSequence?,
                    start: Int,
                    count: Int,
                    after: Int
                ) {}

                override fun onTextChanged(
                    s: CharSequence?,
                    start: Int,
                    before: Int,
                    count: Int
                ) {
                    photoEditorView.setOverlayText(s.toString())
                }

                override fun afterTextChanged(s: android.text.Editable?) {}
            }
        )

        findViewById<SeekBar>(R.id.seekTextSize).setOnSeekBarChangeListener(
            object : SeekBar.OnSeekBarChangeListener {

                override fun onProgressChanged(
                    seekBar: SeekBar?,
                    progress: Int,
                    fromUser: Boolean
                ) {
                    photoEditorView.setOverlayTextSize(
                        20f + progress
                    )
                }

                override fun onStartTrackingTouch(seekBar: SeekBar?) {}

                override fun onStopTrackingTouch(seekBar: SeekBar?) {}
            }
        )

        findViewById<Button>(R.id.btnCancelPhotoEdit).setOnClickListener {
            finish()
        }

        findViewById<Button>(R.id.btnSaveEditedPhoto).setOnClickListener {

            val bitmap = photoEditorView.createEditedBitmap()

            if (bitmap == null) {
                Toast.makeText(
                    this,
                    R.string.photo_load_failed,
                    Toast.LENGTH_SHORT
                ).show()
                return@setOnClickListener
            }

            lifecycleScope.launch {

                val photoBytes = withContext(Dispatchers.IO) {

                    var quality = 85
                    var bytes: ByteArray

                    do {
                        val output = ByteArrayOutputStream()

                        bitmap.compress(
                            Bitmap.CompressFormat.JPEG,
                            quality,
                            output
                        )

                        bytes = output.toByteArray()
                        quality -= 10

                    } while (
                        bytes.size > MAX_PHOTO_BYTES &&
                        quality >= 45
                    )

                    bytes
                }

                if (photoBytes.size > MAX_PHOTO_BYTES) {
                    Toast.makeText(
                        this@PhotoEditorActivity,
                        R.string.photo_too_large,
                        Toast.LENGTH_SHORT
                    ).show()
                    return@launch
                }

                val resultIntent = Intent().apply {
                    putExtra(EXTRA_EDITED_PHOTO, photoBytes)
                }

                setResult(RESULT_OK, resultIntent)
                finish()
            }
        }
    }

    private fun loadImage(uri: Uri) {
        try {
            val bounds = BitmapFactory.Options().apply {
                inJustDecodeBounds = true
            }

            contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, bounds)
            }

            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
                showImageError()
                return
            }

            var sampleSize = 1

            while (
                bounds.outWidth / sampleSize > MAX_IMAGE_DIMENSION ||
                bounds.outHeight / sampleSize > MAX_IMAGE_DIMENSION
            ) {
                sampleSize *= 2
            }

            val options = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }

            val bitmap = contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, options)
            }

            if (bitmap == null) {
                showImageError()
                return
            }

            photoEditorView.setPhoto(bitmap)

        } catch (exception: Exception) {
            showImageError()
        }
    }

    private fun showImageError() {
        Toast.makeText(
            this,
            R.string.photo_load_failed,
            Toast.LENGTH_LONG
        ).show()

        finish()
    }
}