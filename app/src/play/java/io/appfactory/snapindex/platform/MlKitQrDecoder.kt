package io.appfactory.snapindex.platform

import android.graphics.Bitmap
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.common.InputImage
import kotlinx.coroutines.tasks.await

/** Bundled Google ML Kit Barcode Scanning. */
class MlKitQrDecoder : QrDecoder {
    override suspend fun decode(bitmap: Bitmap): List<String> {
        val scanner = BarcodeScanning.getClient()
        return try {
            scanner.process(InputImage.fromBitmap(bitmap, 0)).await().mapNotNull { it.rawValue }
        } finally {
            scanner.close()
        }
    }
}
