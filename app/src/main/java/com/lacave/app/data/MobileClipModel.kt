
package com.lacave.app.data

import android.content.Context
import ai.onnxruntime.OrtEnvironment
import ai.onnxruntime.OrtSession
import ai.onnxruntime.TensorInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

object MobileClipModel {

    suspend fun inspect(context: Context): String =
        withContext(Dispatchers.IO) {

            val modelFile = File(
                context.filesDir,
                "mobileclip2_s0_vision.onnx"
            )

            if (!modelFile.exists()) {
                context.assets
                    .open("models/vision_model.onnx")
                    .use { input ->
                        modelFile.outputStream().use { output ->
                            input.copyTo(output)
                        }
                    }
            }

            val environment = OrtEnvironment.getEnvironment()

            OrtSession.SessionOptions().use { options ->

                environment.createSession(
                    modelFile.absolutePath,
                    options
                ).use { session ->

                    val inputs = session.inputInfo.map {
                        (name, node) ->
                        val info = node.info as TensorInfo

                        "$name: ${info.shape.contentToString()}"
                    }

                    val outputs = session.outputInfo.map {
                        (name, node) ->
                        val info = node.info as TensorInfo

                        "$name: ${info.shape.contentToString()}"
                    }

                    """
                    MODEL CARICATO CORRETTAMENTE

                    INPUT:
                    ${inputs.joinToString("\n")}

                    OUTPUT:
                    ${outputs.joinToString("\n")}
                    """.trimIndent()
                }
            }
        }
}
