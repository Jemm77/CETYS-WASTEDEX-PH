package com.wastedex.app

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import java.io.File

/** Comunicación con otras apps (WhatsApp, correo, Instagram, etc.) mediante Intent.ACTION_SEND. */
object Compartir {

    /** Comparte una foto de la WasteDex con su clasificación. */
    fun foto(context: Context, file: File, categoria: String) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "Mi WasteDex: $categoria")
            putExtra(
                Intent.EXTRA_TEXT,
                "¡Clasifiqué este residuo como $categoria con WasteDex! ♻️ Separa tu basura y ayuda al planeta."
            )
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Compartir foto"))
    }

    /** Comparte el puntaje obtenido en un minijuego. */
    fun puntaje(context: Context, juego: String, puntaje: Int) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "Mi puntaje en WasteDex")
            putExtra(
                Intent.EXTRA_TEXT,
                "¡Hice $puntaje puntos en \"$juego\" de WasteDex! ♻️ ¿Puedes superarme?"
            )
        }
        context.startActivity(Intent.createChooser(intent, "Compartir puntaje"))
    }
}
