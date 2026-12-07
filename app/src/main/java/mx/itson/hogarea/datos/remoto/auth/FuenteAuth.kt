package mx.itson.hogarea.datos.remoto.auth

import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.EmailAuthProvider
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.tasks.await
import mx.itson.hogarea.dominio.repositorio.CODIGO_CORREO_USADO
import mx.itson.hogarea.dominio.repositorio.CODIGO_CREDENCIALES
import mx.itson.hogarea.dominio.repositorio.Resultado

class FuenteAuth(private val auth: FirebaseAuth) {
    private val _usuarioId = MutableStateFlow(auth.currentUser?.uid)
    val usuarioId: StateFlow<String?> = _usuarioId

    val correo: String get() = auth.currentUser?.email.orEmpty()

    init {
        auth.addAuthStateListener { _usuarioId.value = it.currentUser?.uid }
    }

    suspend fun iniciar(correo: String, contrasena: String): Resultado<String> = intentar {
        auth.signInWithEmailAndPassword(correo.trim().lowercase(), contrasena).await().user?.uid.orEmpty()
    }

    suspend fun registrar(correo: String, contrasena: String): Resultado<String> = intentar {
        auth.createUserWithEmailAndPassword(correo.trim().lowercase(), contrasena).await().user?.uid.orEmpty()
    }

    suspend fun enviarRecuperacion(correo: String): Resultado<Unit> = intentar {
        auth.setLanguageCode("es")
        auth.sendPasswordResetEmail(correo.trim().lowercase()).await()
    }

    suspend fun verificarContrasena(contrasena: String): Resultado<Unit> = intentar {
        val usuario = checkNotNull(auth.currentUser)
        usuario.reauthenticate(EmailAuthProvider.getCredential(usuario.email.orEmpty(), contrasena)).await()
    }

    suspend fun token(): String? = try {
        auth.currentUser?.getIdToken(false)?.await()?.token
    } catch (e: Exception) {
        null
    }

    fun salir() {
        auth.signOut()
        _usuarioId.value = null
    }

    private suspend fun <T> intentar(bloque: suspend () -> T): Resultado<T> = try {
        Resultado.Exito(bloque())
    } catch (e: FirebaseNetworkException) {
        Resultado.SinConexion
    } catch (e: FirebaseAuthUserCollisionException) {
        Resultado.Error("Ya hay una cuenta con ese correo. Inicia sesión o usa otro.", CODIGO_CORREO_USADO)
    } catch (e: FirebaseAuthWeakPasswordException) {
        Resultado.Error("La contraseña es muy débil. Usa al menos 8 caracteres y un número.")
    } catch (e: FirebaseAuthInvalidUserException) {
        Resultado.Error("Correo o contraseña incorrectos. Revisa e inténtalo de nuevo.", CODIGO_CREDENCIALES)
    } catch (e: FirebaseAuthInvalidCredentialsException) {
        Resultado.Error("Correo o contraseña incorrectos. Revisa e inténtalo de nuevo.", CODIGO_CREDENCIALES)
    } catch (e: Exception) {
        Resultado.Error("No se pudo completar la operación. Inténtalo de nuevo.")
    }
}
