package com.rinconsur.conteo.data.remoto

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
 * `10.0.2.2` es el `localhost` del PC visto desde el emulador de Android. En un
 * teléfono físico hay que pasar la IP de la red local, por ejemplo
 * `http://192.168.1.10:8080/`, y esa IP debe estar permitida en
 * `res/xml/network_security_config.xml`.
 */
object ClienteRemoto {

    const val URL_EMULADOR = "http://10.0.2.2:8080/"

    private const val SEGUNDOS_ESPERA = 15L

    private val gson = Gson()

    fun crear(baseUrl: String = URL_EMULADOR): ApiRincon {
        require(baseUrl.endsWith("/")) { "La URL base debe terminar en /" }
        val cliente = OkHttpClient.Builder()
            .connectTimeout(SEGUNDOS_ESPERA, TimeUnit.SECONDS)
            .readTimeout(SEGUNDOS_ESPERA, TimeUnit.SECONDS)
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
     * respondió con `{codigo, mensaje}` se conserva ese mensaje y el código HTTP.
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
        return runCatching { gson.fromJson(cuerpo, ErrorRemoto::class.java)?.mensaje }
            .getOrNull()
            ?.takeIf { it.isNotBlank() }
    }
}
