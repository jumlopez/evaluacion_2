package com.rinconsur.conteo.data.remoto

import android.os.Build
import com.google.gson.Gson
import okhttp3.OkHttpClient
import retrofit2.HttpException
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.io.IOException
import java.util.concurrent.TimeUnit

/**
 * Resultado de una llamada al backend. [Error.mensaje] trae el texto que envió el
 * servidor (o null si no hubo respuesta, por ejemplo sin conexión); en ese caso la
 * UI muestra su propio mensaje traducido.
 */
sealed interface ResultadoRemoto<out T> {

    data class Ok<T>(val datos: T) : ResultadoRemoto<T>

    data class Error(val mensaje: String? = null, val codigo: Int? = null) :
        ResultadoRemoto<Nothing>
}

/** Datos si la llamada salió bien, o null si falló. */
fun <T> ResultadoRemoto<T>.datosONull(): T? = (this as? ResultadoRemoto.Ok)?.datos

/**
 * Crea el cliente Retrofit que habla con el backend Spring Boot.
 *
 * La URL base se puede cambiar en caliente desde Perfil (ver [com.rinconsur.conteo.data.ServidorPreferido]),
 * así que la app funciona igual en el emulador y en un teléfono físico sin
 * recompilar: basta escribir la IP del PC donde corre Spring Boot.
 */
object ClienteRemoto {

    /** `localhost` del PC visto desde el emulador de Android Studio. */
    const val URL_EMULADOR = "http://10.0.2.2:8080/"

    /**
     * Valor de arranque en un teléfono físico: la IPv4 del PC que corre Spring
     * Boot en la misma red Wi-Fi. Cambia según la red, por eso la app permite
     * reescribirla desde Perfil sin recompilar.
     */
    const val URL_TELEFONO = "http://192.168.1.104:8080/"

    private const val SEGUNDOS_ESPERA = 15L

    private val gson = Gson()

    /**
     * URL de arranque: `10.0.2.2` en el emulador y la IP de [URL_TELEFONO] en un
     * teléfono. [emulador] se puede pasar en los tests, donde no hay `Build`.
     */
    fun urlPorDefecto(emulador: Boolean = esEmulador()): String =
        if (emulador) URL_EMULADOR else URL_TELEFONO

    private fun esEmulador(): Boolean =
        Build.FINGERPRINT.startsWith("generic") ||
            Build.FINGERPRINT.contains("emulator") ||
            Build.MODEL.contains("sdk", ignoreCase = true) ||
            Build.PRODUCT.contains("sdk", ignoreCase = true)

    /**
     * Deja la URL en la forma que exige Retrofit: esquema `http`/`https`, un host
     * y barra final. Devuelve null si el texto no sirve.
     *
     * "192.168.1.10"        -> "http://192.168.1.10:8080/"
     * "http://pc:8080"      -> "http://pc:8080/"
     */
    fun normalizarBase(texto: String): String? {
        val limpio = texto.trim()
        if (limpio.isEmpty()) return null
        val conEsquema = when {
            limpio.startsWith("http://", ignoreCase = true) -> limpio
            limpio.startsWith("https://", ignoreCase = true) -> limpio
            else -> "http://$limpio"
        }
        val conPuerto = when {
            Regex(":[0-9]+").containsMatchIn(conEsquema) -> conEsquema
            conEsquema.startsWith("https://", ignoreCase = true) -> conEsquema
            else -> {
                val corte = conEsquema.indexOf("://") + 3
                val host = conEsquema.substring(corte).trimEnd('/')
                if (host.isEmpty()) return null else conEsquema.substring(0, corte) + host + ":8080"
            }
        }
        val conBarra = if (conPuerto.endsWith("/")) conPuerto else "$conPuerto/"
        val host = conBarra.substringAfter("://").substringBefore("/")
        return conBarra.takeIf { host.isNotBlank() && !host.contains(" ") }
    }

    /**
     * [token] se consulta en cada petición, así el cliente sirve antes y después
     * del login y se actualiza solo cuando cambia la sesión.
     */
    fun crear(
        baseUrl: String = urlPorDefecto(),
        token: () -> String? = { null }
    ): ApiRincon {
        require(baseUrl.endsWith("/")) { "La URL base debe terminar en /" }
        val cliente = OkHttpClient.Builder()
            .connectTimeout(SEGUNDOS_ESPERA, TimeUnit.SECONDS)
            .readTimeout(SEGUNDOS_ESPERA, TimeUnit.SECONDS)
            .addInterceptor { cadena ->
                val actual = token()?.takeIf { it.isNotBlank() }
                val peticion = if (actual == null) {
                    cadena.request()
                } else {
                    cadena.request().newBuilder()
                        .header("Authorization", "Bearer $actual")
                        .build()
                }
                cadena.proceed(peticion)
            }
            .build()
        return Retrofit.Builder()
            .baseUrl(baseUrl)
            .client(cliente)
            .addConverterFactory(GsonConverterFactory.create(gson))
            .build()
            .create(ApiRincon::class.java)
    }

    /**
     * Convierte una excepción de Retrofit en [ResultadoRemoto.Error]. Si el servidor
     * respondió con `{status, message}` se conserva ese mensaje y el código HTTP.
     */
    fun errorDe(error: Throwable): ResultadoRemoto.Error = when (error) {
        is HttpException -> ResultadoRemoto.Error(
            mensaje = leerMensaje(error.response()?.errorBody()?.string()),
            codigo = error.code()
        )
        is IOException -> ResultadoRemoto.Error()
        else -> ResultadoRemoto.Error(mensaje = error.message)
    }

    internal fun leerMensaje(cuerpo: String?): String? {
        if (cuerpo.isNullOrBlank()) return null
        return runCatching { gson.fromJson(cuerpo, ErrorRemoto::class.java)?.message }
            .getOrNull()
            ?.takeIf { it.isNotBlank() }
    }
}
