package com.wastedex.app

import android.content.Context
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.snapshots.SnapshotStateList
import com.wastedex.app.data.WasteDexDb

/**
 * Equivalente a CategoriesStore de Swift. Ahora guarda todo en SQLite (WasteDexDb).
 * Es único para toda la app, así MainActivity y MinijuegosActivity ven los mismos datos.
 */
class CategoriesStore private constructor(private val db: WasteDexDb) {

    val unlocked: SnapshotStateList<String> = mutableStateListOf<String>().apply {
        addAll(db.categoriasDesbloqueadas())
    }

    fun unlock(categoria: String) {
        if (categoria !in unlocked) {
            unlocked.add(categoria)
            db.desbloquear(categoria)
        }
    }

    fun reset() {
        unlocked.clear()
        db.borrarCategorias()
    }

    fun highScore(juego: Int): Int = db.mejorPuntaje(juego)

    /** Registra la partida en el historial; el récord es el puntaje máximo registrado. */
    fun updateHighScore(juego: Int, score: Int) {
        if (score > 0) db.registrarPuntaje(juego, score)
    }

    companion object {
        @Volatile private var instancia: CategoriesStore? = null

        fun get(context: Context): CategoriesStore =
            instancia ?: synchronized(this) {
                instancia ?: CategoriesStore(WasteDexDb.get(context)).also { instancia = it }
            }
    }
}
