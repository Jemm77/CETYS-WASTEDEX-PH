package com.wastedex.app

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import com.wastedex.app.ui.CollectionScreen
import com.wastedex.app.ui.HomeScreen
import com.wastedex.app.ui.SplashScreen

private enum class Destino { SPLASH, HOME, COLECCION }

/** Actividad 1: pantalla de carga, inicio y colección (clasificación de fotos con la cámara/galería). */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val store = CategoriesStore.get(this)
        setContent {
            MaterialTheme {
                // rememberSaveable: la pantalla actual sobrevive a la rotación y a que Android cierre la app en segundo plano.
                var destino by rememberSaveable { mutableStateOf(Destino.SPLASH) }
                when (destino) {
                    Destino.SPLASH -> SplashScreen(onFinish = { destino = Destino.HOME })
                    Destino.HOME -> HomeScreen(
                        onColeccion = { destino = Destino.COLECCION },
                        onMinijuegos = { startActivity(Intent(this, MinijuegosActivity::class.java)) }
                    )
                    Destino.COLECCION -> CollectionScreen(store, onBack = { destino = Destino.HOME })
                }
            }
        }
    }
}
