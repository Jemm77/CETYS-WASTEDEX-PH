package com.wastedex.app.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import java.io.File

/**
 * Base de datos SQLite de la app.
 *
 * Tablas:
 *  - fotos:       cada foto clasificada que el usuario guardó en su WasteDex.
 *  - categorias:  categorías desbloqueadas y cuándo se desbloquearon.
 *  - puntajes:    historial de partidas de los minijuegos (el récord es el MAX).
 */
class WasteDexDb private constructor(private val context: Context) :
    SQLiteOpenHelper(context, "wastedex.db", null, VERSION) {

    data class Foto(val id: Long, val ruta: String, val categoria: String, val fecha: Long) {
        val file: File get() = File(ruta)
    }

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """CREATE TABLE fotos (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                ruta TEXT NOT NULL UNIQUE,
                categoria TEXT NOT NULL,
                fecha INTEGER NOT NULL
            )"""
        )
        db.execSQL("CREATE INDEX idx_fotos_categoria ON fotos(categoria)")
        db.execSQL(
            """CREATE TABLE categorias (
                nombre TEXT PRIMARY KEY,
                fecha_desbloqueo INTEGER NOT NULL
            )"""
        )
        db.execSQL(
            """CREATE TABLE puntajes (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                juego INTEGER NOT NULL,
                puntaje INTEGER NOT NULL,
                fecha INTEGER NOT NULL
            )"""
        )
        migrarDatosAnteriores(db)
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        // Versión 1: no hay migraciones todavía.
    }

    /** Importa lo que versiones anteriores guardaban en SharedPreferences y en la caché, para no perderlo. */
    private fun migrarDatosAnteriores(db: SQLiteDatabase) {
        val prefs = context.getSharedPreferences("wastedex", Context.MODE_PRIVATE)
        val ahora = System.currentTimeMillis()
        prefs.getStringSet("unlockedCategories", emptySet())?.forEach { nombre ->
            db.insertWithOnConflict(
                "categorias", null,
                ContentValues().apply { put("nombre", nombre); put("fecha_desbloqueo", ahora) },
                SQLiteDatabase.CONFLICT_IGNORE
            )
        }
        for (juego in 1..3) {
            val score = prefs.getInt("minijuego${juego}_high_score", 0)
            if (score > 0) db.insert("puntajes", null, ContentValues().apply {
                put("juego", juego); put("puntaje", score); put("fecha", ahora)
            })
        }
        // Las fotos antes vivían en cacheDir (Android puede borrarlas); se mueven a filesDir.
        val viejas = File(context.cacheDir, "WasteDex").listFiles().orEmpty()
        val destino = File(context.filesDir, "WasteDex").apply { mkdirs() }
        for (f in viejas) {
            if (f.extension.lowercase() != "png" || !f.name.startsWith("WasteDex_")) continue
            val sinPrefijo = f.nameWithoutExtension.removePrefix("WasteDex_")
            val sep = sinPrefijo.lastIndexOf('_')
            if (sep <= 0) continue
            val nuevo = File(destino, f.name)
            if (f.renameTo(nuevo) || runCatching { f.copyTo(nuevo, overwrite = true); f.delete() }.isSuccess) {
                db.insertWithOnConflict("fotos", null, ContentValues().apply {
                    put("ruta", nuevo.absolutePath)
                    put("categoria", sinPrefijo.substring(0, sep))
                    put("fecha", f.lastModified())
                }, SQLiteDatabase.CONFLICT_IGNORE)
            }
        }
        prefs.edit().clear().apply()
    }

    // ---------- fotos ----------

    fun insertarFoto(ruta: String, categoria: String, fecha: Long = System.currentTimeMillis()): Long =
        writableDatabase.insert("fotos", null, ContentValues().apply {
            put("ruta", ruta); put("categoria", categoria); put("fecha", fecha)
        })

    fun fotos(categoria: String? = null): List<Foto> {
        val (where, args) = if (categoria != null) "categoria = ? COLLATE NOCASE" to arrayOf(categoria) else null to null
        return readableDatabase.query("fotos", null, where, args, null, null, "fecha DESC").use { c ->
            buildList {
                while (c.moveToNext()) add(
                    Foto(
                        c.getLong(c.getColumnIndexOrThrow("id")),
                        c.getString(c.getColumnIndexOrThrow("ruta")),
                        c.getString(c.getColumnIndexOrThrow("categoria")),
                        c.getLong(c.getColumnIndexOrThrow("fecha"))
                    )
                )
            }
        }
    }

    fun borrarFoto(id: Long) {
        writableDatabase.delete("fotos", "id = ?", arrayOf(id.toString()))
    }

    // ---------- categorías ----------

    fun categoriasDesbloqueadas(): List<String> =
        readableDatabase.rawQuery("SELECT nombre FROM categorias ORDER BY fecha_desbloqueo", null).use { c ->
            buildList { while (c.moveToNext()) add(c.getString(0)) }
        }

    fun desbloquear(nombre: String) {
        writableDatabase.insertWithOnConflict("categorias", null, ContentValues().apply {
            put("nombre", nombre); put("fecha_desbloqueo", System.currentTimeMillis())
        }, SQLiteDatabase.CONFLICT_IGNORE)
    }

    fun borrarCategorias() {
        writableDatabase.delete("categorias", null, null)
    }

    // ---------- puntajes ----------

    fun registrarPuntaje(juego: Int, puntaje: Int) {
        writableDatabase.insert("puntajes", null, ContentValues().apply {
            put("juego", juego); put("puntaje", puntaje); put("fecha", System.currentTimeMillis())
        })
    }

    fun mejorPuntaje(juego: Int): Int =
        readableDatabase.rawQuery("SELECT MAX(puntaje) FROM puntajes WHERE juego = ?", arrayOf(juego.toString())).use { c ->
            if (c.moveToFirst() && !c.isNull(0)) c.getInt(0) else 0
        }

    companion object {
        private const val VERSION = 1
        @Volatile private var instancia: WasteDexDb? = null

        fun get(context: Context): WasteDexDb =
            instancia ?: synchronized(this) {
                instancia ?: WasteDexDb(context.applicationContext).also { instancia = it }
            }
    }
}
