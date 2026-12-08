package mx.itson.hogarea.datos.huella

import android.content.Context
import android.os.Build
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyPermanentlyInvalidatedException
import android.security.keystore.KeyProperties
import android.util.Base64
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_STRONG
import java.security.KeyStore
import java.security.UnrecoverableKeyException
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

data class Vinculacion(val uid: String, val nombre: String, val correo: String)

data class Credenciales(val correo: String, val contrasena: String)

interface AlmacenHuella {
    val vinculada: Vinculacion?

    fun disponible(): Boolean

    fun cifradorParaGuardar(): Cipher

    fun guardar(cifrador: Cipher, uid: String, nombre: String, correo: String, contrasena: String)

    fun cifradorParaLeer(): Cipher?

    fun leer(cifrador: Cipher): Credenciales

    fun borrar()
}

class BovedaHuella(context: Context) : AlmacenHuella {
    private val contexto = context.applicationContext
    private val preferencias = contexto.getSharedPreferences(ARCHIVO, Context.MODE_PRIVATE)
    private var aliasNuevo = ALIAS

    private val aliasEnUso: String get() = preferencias.getString(LLAVE, null) ?: ALIAS

    override val vinculada: Vinculacion?
        get() {
            val uid = preferencias.getString(UID, null) ?: return null
            if (preferencias.getString(CIFRADO, null) == null) return null
            return Vinculacion(uid, preferencias.getString(NOMBRE, null).orEmpty(), preferencias.getString(CORREO, null).orEmpty())
        }

    override fun disponible(): Boolean =
        BiometricManager.from(contexto).canAuthenticate(BIOMETRIC_STRONG) == BiometricManager.BIOMETRIC_SUCCESS

    override fun cifradorParaGuardar(): Cipher {
        aliasNuevo = if (vinculada != null && aliasEnUso == ALIAS) ALIAS_ALTERNO else ALIAS
        quitarLlave(aliasNuevo)
        val generador = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ALMACEN)
        val reglas = KeyGenParameterSpec.Builder(aliasNuevo, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .setUserAuthenticationRequired(true)
            .setInvalidatedByBiometricEnrollment(true)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            reglas.setUserAuthenticationParameters(0, KeyProperties.AUTH_BIOMETRIC_STRONG)
        }
        generador.init(reglas.build())
        return Cipher.getInstance(TRANSFORMACION).apply { init(Cipher.ENCRYPT_MODE, generador.generateKey()) }
    }

    override fun guardar(cifrador: Cipher, uid: String, nombre: String, correo: String, contrasena: String) {
        val cifrado = cifrador.doFinal("$correo$SEPARADOR$contrasena".toByteArray(Charsets.UTF_8))
        val anterior = if (aliasNuevo == ALIAS) ALIAS_ALTERNO else ALIAS
        preferencias.edit()
            .putString(LLAVE, aliasNuevo)
            .putString(UID, uid)
            .putString(NOMBRE, nombre)
            .putString(CORREO, correo)
            .putString(IV, Base64.encodeToString(cifrador.iv, Base64.NO_WRAP))
            .putString(CIFRADO, Base64.encodeToString(cifrado, Base64.NO_WRAP))
            .apply()
        quitarLlave(anterior)
    }

    override fun cifradorParaLeer(): Cipher? {
        val iv = preferencias.getString(IV, null)
        if (vinculada == null || iv == null) return null
        return try {
            val llave = almacen().getKey(aliasEnUso, null) as? SecretKey
            if (llave == null) {
                borrar()
                null
            } else {
                Cipher.getInstance(TRANSFORMACION).apply {
                    init(Cipher.DECRYPT_MODE, llave, GCMParameterSpec(BITS_ETIQUETA, Base64.decode(iv, Base64.NO_WRAP)))
                }
            }
        } catch (e: KeyPermanentlyInvalidatedException) {
            borrar()
            null
        } catch (e: UnrecoverableKeyException) {
            borrar()
            null
        }
    }

    override fun leer(cifrador: Cipher): Credenciales {
        val cifrado = Base64.decode(preferencias.getString(CIFRADO, null).orEmpty(), Base64.NO_WRAP)
        val texto = String(cifrador.doFinal(cifrado), Charsets.UTF_8)
        return Credenciales(texto.substringBefore(SEPARADOR), texto.substringAfter(SEPARADOR))
    }

    override fun borrar() {
        preferencias.edit().clear().apply()
        quitarLlave(ALIAS)
        quitarLlave(ALIAS_ALTERNO)
    }

    private fun quitarLlave(alias: String) {
        try {
            almacen().deleteEntry(alias)
        } catch (e: Exception) {
            return
        }
    }

    private fun almacen(): KeyStore = KeyStore.getInstance(ALMACEN).apply { load(null) }

    private companion object {
        const val ARCHIVO = "huella"
        const val ALMACEN = "AndroidKeyStore"
        const val ALIAS = "hogarea_huella"
        const val ALIAS_ALTERNO = "hogarea_huella_2"
        const val LLAVE = "llave"
        const val TRANSFORMACION = "AES/GCM/NoPadding"
        const val BITS_ETIQUETA = 128
        const val SEPARADOR = "\n"
        const val UID = "uid"
        const val NOMBRE = "nombre"
        const val CORREO = "correo"
        const val IV = "iv"
        const val CIFRADO = "cifrado"
    }
}
