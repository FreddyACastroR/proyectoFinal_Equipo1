package mx.itson.hogarea

import android.app.Application
import mx.itson.hogarea.datos.Repositorio

class HogareaApp : Application() {
    override fun onCreate() {
        super.onCreate()
        Repositorio.iniciar(this)
    }
}