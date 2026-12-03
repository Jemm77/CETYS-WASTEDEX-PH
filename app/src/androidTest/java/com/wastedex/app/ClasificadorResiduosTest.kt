package com.wastedex.app

import android.graphics.BitmapFactory
import android.util.Log
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/** Pasa por el modelo las 13 ilustraciones de la app y revisa que la mayoría se clasifiquen bien. */
@RunWith(AndroidJUnit4::class)
class ClasificadorResiduosTest {
    @Test
    fun clasificaLasIlustracionesDeCadaCategoria() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val clasificador = ClasificadorResiduos.get(context)
        var aciertos = 0
        for (cat in Categorias.todas) {
            val bmp = BitmapFactory.decodeResource(context.resources, cat.imagen)
            val r = clasificador.clasificar(bmp)
            val ok = r.categoria == cat.nombre
            if (ok) aciertos++
            Log.i("ClasificadorTest", "${cat.nombre} -> ${r.categoria} (${"%.2f".format(r.confianza)}) ${if (ok) "OK" else "FALLO"}")
        }
        Log.i("ClasificadorTest", "Aciertos: $aciertos/${Categorias.todas.size}")
        assertTrue("Solo $aciertos de ${Categorias.todas.size} correctas", aciertos >= Categorias.todas.size / 2)
    }
}
