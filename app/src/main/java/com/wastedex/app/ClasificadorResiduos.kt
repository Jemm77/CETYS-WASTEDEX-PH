package com.wastedex.app

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import org.tensorflow.lite.Interpreter
import java.io.FileInputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.channels.FileChannel

/**
 * Equivalente a clasificadorDeResiduo.mlmodel de iOS, con el modelo TensorFlow Lite de assets/.
 *
 * model.tflite (MobileNetV2 entrenado con Keras):
 *  - entrada: [1, 224, 224, 3] float32, RGB en 0–255 (el modelo ya incluye la capa Rescaling a [-1, 1]).
 *  - salida:  [1, 13] float32 con softmax, en el orden de labels.txt.
 */
class ClasificadorResiduos private constructor(context: Context) {

    data class Resultado(val categoria: String, val confianza: Float)

    private val interpreter: Interpreter
    private val etiquetas: List<String>
    private val ancho: Int
    private val alto: Int

    init {
        val fd = context.assets.openFd("model.tflite")
        val modelo = FileInputStream(fd.fileDescriptor).channel
            .map(FileChannel.MapMode.READ_ONLY, fd.startOffset, fd.declaredLength)
        interpreter = Interpreter(modelo, Interpreter.Options().setNumThreads(4))
        val forma = interpreter.getInputTensor(0).shape() // [1, alto, ancho, 3]
        alto = forma[1]
        ancho = forma[2]
        etiquetas = context.assets.open("labels.txt").bufferedReader().readLines()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
    }

    /** Clasifica la foto. Llamar fuera del hilo principal. */
    @Synchronized
    fun clasificar(foto: Bitmap): Resultado {
        // Igual que en iOS (resized): se estira la imagen al tamaño de entrada del modelo.
        // Se dibuja sobre fondo blanco: en un PNG transparente los píxeles vacíos llegarían como negro.
        val fuente = if (foto.config == Bitmap.Config.HARDWARE) foto.copy(Bitmap.Config.ARGB_8888, false) else foto
        val img = Bitmap.createBitmap(ancho, alto, Bitmap.Config.ARGB_8888)
        Canvas(img).apply {
            drawColor(Color.WHITE)
            drawBitmap(fuente, null, Rect(0, 0, ancho, alto), Paint(Paint.FILTER_BITMAP_FLAG))
        }
        val pixeles = IntArray(ancho * alto)
        img.getPixels(pixeles, 0, ancho, 0, 0, ancho, alto)

        val entrada = ByteBuffer.allocateDirect(4 * ancho * alto * 3).order(ByteOrder.nativeOrder())
        for (p in pixeles) {
            entrada.putFloat(((p shr 16) and 0xFF).toFloat()) // R
            entrada.putFloat(((p shr 8) and 0xFF).toFloat())  // G
            entrada.putFloat((p and 0xFF).toFloat())          // B
        }
        entrada.rewind()

        val salida = Array(1) { FloatArray(etiquetas.size) }
        interpreter.run(entrada, salida)

        val probs = salida[0]
        val mejor = probs.indices.maxBy { probs[it] }
        // labels.txt no tiene acentos ("Baterias"); se usa el nombre con acentos de la app si existe.
        val nombre = Categorias.porNombre(etiquetas[mejor])?.nombre ?: etiquetas[mejor]
        return Resultado(nombre, probs[mejor])
    }

    companion object {
        @Volatile private var instancia: ClasificadorResiduos? = null

        fun get(context: Context): ClasificadorResiduos =
            instancia ?: synchronized(this) {
                instancia ?: ClasificadorResiduos(context.applicationContext).also { instancia = it }
            }
    }
}
