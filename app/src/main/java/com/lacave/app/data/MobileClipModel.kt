
package com.lacave.app.data

import android.content.Context
import android.graphics.Bitmap
import ai.onnxruntime.OnnxTensor
import ai.onnxruntime.OrtEnvironment
import ai.onnxruntime.OrtSession
import java.io.File
import java.nio.FloatBuffer
import kotlin.math.sqrt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object MobileClipModel {

    private const val MODEL_NAME = "vision_model.onnx"
    private const val IMAGE_SIZE = 256
    private const val EMBEDDING_SIZE = 512

    private val environment by lazy {
        OrtEnvironment.getEnvironment()
    }

    @Volatile
    private var cachedSession: OrtSession? = null

    private fun getSession(context: Context): OrtSession {

        cachedSession?.let { return it }

        synchronized(this) {
            cachedSession?.let { return it }

            val modelFile = File(
                context.filesDir,
                MODEL_NAME
            )

            if (!modelFile.exists()) {
                context.assets
                    .open("models/$MODEL_NAME")
                    .use { input ->
                        modelFile.outputStream().use { output ->
                            input.copyTo(output)
                        }
                    }
            }

            val options = OrtSession.SessionOptions()

            val session = try {
                environment.createSession(
                    modelFile.absolutePath,
                    options
                )
            } finally {
                options.close()
            }

            cachedSession = session
            return session
        }
    }

    suspend fun inspect(context: Context): String =
        withContext(Dispatchers.IO) {

            val session = getSession(context)

            val inputs = session.inputInfo.map {
                (name, node) ->
                "$name: ${
                    (node.info as ai.onnxruntime.TensorInfo)
                        .shape.contentToString()
                }"
            }

            val outputs = session.outputInfo.map {
                (name, node) ->
                "$name: ${
                    (node.info as ai.onnxruntime.TensorInfo)
                        .shape.contentToString()
                }"
            }

            """
            MODEL CARICATO CORRETTAMENTE

            INPUT:
            ${inputs.joinToString("\n")}

            OUTPUT:
            ${outputs.joinToString("\n")}
            """.trimIndent()
        }

    suspend fun generateEmbedding(
        context: Context,
        bitmap: Bitmap
    ): FloatArray = withContext(Dispatchers.IO) {

        require(bitmap.width > 0 && bitmap.height > 0) {
            "Immagine non valida"
        }

        val session = getSession(context)

        // Resize mantenendo le proporzioni:
        // il lato più corto diventa 256 pixel.
        val scale = IMAGE_SIZE.toFloat() /
            minOf(bitmap.width, bitmap.height)

        val resizedWidth = (bitmap.width * scale).toInt()
        val resizedHeight = (bitmap.height * scale).toInt()

        val resized = Bitmap.createScaledBitmap(
            bitmap,
            resizedWidth,
            resizedHeight,
            true
        )

        // Center crop 256 x 256.
        val left = (resizedWidth - IMAGE_SIZE) / 2
        val top = (resizedHeight - IMAGE_SIZE) / 2

        val cropped = Bitmap.createBitmap(
            resized,
            left,
            top,
            IMAGE_SIZE,
            IMAGE_SIZE
        )

        val pixels = IntArray(IMAGE_SIZE * IMAGE_SIZE)

        cropped.getPixels(
            pixels,
            0,
            IMAGE_SIZE,
            0,
            0,
            IMAGE_SIZE,
            IMAGE_SIZE
        )

        // Formato NCHW: [1, 3, 256, 256]
        val input = FloatArray(
            3 * IMAGE_SIZE * IMAGE_SIZE
        )

        val planeSize = IMAGE_SIZE * IMAGE_SIZE

        for (i in pixels.indices) {
            val pixel = pixels[i]

            val red = (pixel shr 16) and 0xFF
            val green = (pixel shr 8) and 0xFF
            val blue = pixel and 0xFF

            // MobileCLIP2 S0:
            // mean = [0,0,0], std = [1,1,1]
            input[i] = red / 255f
            input[planeSize + i] = green / 255f
            input[2 * planeSize + i] = blue / 255f
        }

        val shape = longArrayOf(
            1,
            3,
            IMAGE_SIZE.toLong(),
            IMAGE_SIZE.toLong()
        )

        val inputTensor = OnnxTensor.createTensor(
            environment,
            FloatBuffer.wrap(input),
            shape
        )

        try {
            val results = session.run(
                mapOf("pixel_values" to inputTensor)
            )

            try {
                val output = results
                    .get("image_embeds")
                    .orElseThrow {
                        IllegalStateException(
                            "Output image_embeds non trovato"
                        )
                    } as OnnxTensor

                val buffer = output.floatBuffer
                buffer.rewind()

                val embedding = FloatArray(EMBEDDING_SIZE)

                require(buffer.remaining() >= EMBEDDING_SIZE) {
                    "Embedding con dimensione non valida"
                }

                for (i in embedding.indices) {
                    embedding[i] = buffer.get()
                }

                // Normalizzazione L2.
                val norm = sqrt(
                    embedding.sumOf {
                        it.toDouble() * it.toDouble()
                    }
                ).toFloat()

                require(norm > 0f) {
                    "Embedding non valido: norma zero"
                }

                for (i in embedding.indices) {
                    embedding[i] /= norm
                }

                embedding

            } finally {
                results.close()
            }

        } finally {
            inputTensor.close()

            if (cropped !== resized) {
                cropped.recycle()
            }

            if (resized !== bitmap) {
                resized.recycle()
            }
        }
    }
}
