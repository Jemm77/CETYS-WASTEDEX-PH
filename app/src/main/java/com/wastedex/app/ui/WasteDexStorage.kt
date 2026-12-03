package com.wastedex.app.ui

import android.content.Context
import android.graphics.Bitmap
import com.wastedex.app.data.WasteDexDb
import java.io.File

/**
 * WasteDex.swift: guarda las fotos clasificadas.
 * El PNG se escribe en filesDir/WasteDex y su registro (ruta, categoría, fecha) en SQLite.
 */
object WasteDexStorage {
    private fun dir(context: Context) = File(context.filesDir, "WasteDex").apply { mkdirs() }

    fun save(context: Context, bitmap: Bitmap, label: String): File {
        val ahora = System.currentTimeMillis()
        val file = File(dir(context), "WasteDex_${label}_${ahora}.png")
        file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        WasteDexDb.get(context).insertarFoto(file.absolutePath, label, ahora)
        return file
    }

    /** Todas las fotos guardadas (para Minijuego2). */
    fun all(context: Context): List<WasteDexDb.Foto> =
        WasteDexDb.get(context).fotos().filter { it.file.exists() }

    fun gallery(context: Context, label: String): List<WasteDexDb.Foto> =
        WasteDexDb.get(context).fotos(label).filter { it.file.exists() }

    fun delete(context: Context, foto: WasteDexDb.Foto) {
        foto.file.delete()
        WasteDexDb.get(context).borrarFoto(foto.id)
    }
}
