package mx.itson.hogarea.datos.repositorio

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import mx.itson.hogarea.datos.local.dao.PerfilDao
import mx.itson.hogarea.datos.local.mapeo.aAviso
import mx.itson.hogarea.datos.local.mapeo.aPersona
import mx.itson.hogarea.datos.remoto.api.HogareaApi
import mx.itson.hogarea.datos.remoto.api.dto.PerfilPeticion
import mx.itson.hogarea.datos.remoto.api.mapeo.Llamador
import mx.itson.hogarea.datos.remoto.auth.FuenteAuth
import mx.itson.hogarea.datos.remoto.firestore.FuenteFirestore
import mx.itson.hogarea.dominio.modelo.Aviso
import mx.itson.hogarea.dominio.modelo.Persona
import mx.itson.hogarea.dominio.repositorio.RepositorioAvisos
import mx.itson.hogarea.dominio.repositorio.RepositorioPerfil
import mx.itson.hogarea.dominio.repositorio.Resultado
import java.time.LocalDate

class RepositorioPerfilImpl(
    private val dao: PerfilDao,
    private val auth: FuenteAuth,
    private val firestore: FuenteFirestore,
    private val api: HogareaApi,
    private val llamador: Llamador,
) : RepositorioPerfil, RepositorioAvisos {
    override val perfil: Flow<Persona?> = dao.observar().map { it?.aPersona() }.distinctUntilChanged()
    override val temaOscuro: Flow<Boolean?> = dao.observar().map { it?.temaOscuro }.distinctUntilChanged()
    override val hogarActivoId: Flow<String?> = dao.observar().map { it?.hogarActivoId }.distinctUntilChanged()
    override val avisos: Flow<List<Aviso>> = dao.avisos().map { filas -> filas.map { it.aAviso() } }

    override fun cambiarTema(oscuro: Boolean) = actualizarCampo("temaOscuro", oscuro)

    override fun elegirHogar(hogarId: String) = actualizarCampo("hogarActivoId", hogarId)

    override fun guardarRecordatorios(encendidos: Boolean) = actualizarCampo("recordatorios", encendidos)

    override suspend fun actualizar(nombre: String, genero: String, nacimiento: LocalDate?): Resultado<Unit> =
        llamador.llamar { api.actualizarPerfil(PerfilPeticion(nombre.trim(), genero, nacimiento?.toString())) }

    private fun actualizarCampo(campo: String, valor: Any?) {
        val uid = auth.usuarioId.value ?: return
        firestore.actualizarPerfil(uid, mapOf(campo to valor))
    }
}
