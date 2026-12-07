package mx.itson.hogarea

import android.app.Application
import mx.itson.hogarea.datos.Repositorio

class HogareaApp : Application() {
    lateinit var contenedor: Contenedor
        private set

    override fun onCreate() {
        super.onCreate()
        contenedor = Contenedor(this)
        Repositorio.iniciar(contenedor)
    }
}
