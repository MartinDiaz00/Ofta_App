package com.equipo7.oftaapp.network.googledrive

import com.google.gson.Gson
import com.google.gson.JsonParser
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.Call
import okhttp3.Callback
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.File
import java.io.IOException
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/**
 * Integración con Google Drive API v3.
 *
 * Estructura creada dentro de la carpeta principal configurada:
 *   /<Carpeta OftaApp>/<Nombre completo del paciente>/informe_<id>.pdf
 *
 * La carpeta se reutiliza y el PDF se actualiza al editar el mismo examen.
 */
class GoogleDriveService(
    private val auth: GoogleDriveAuth,
    private val client: OkHttpClient = crearCliente(),
    private val apiBase: String = API_BASE,
    private val uploadBase: String = UPLOAD_BASE,
    private val carpetaRaizId: String = "root"
) {
    private val gson = Gson()
    private val mutexGuardado = Mutex()

    val configurado: Boolean get() = auth.configurado

    suspend fun guardarExamen(
        pacienteId: String,
        pacienteNombre: String,
        pdf: File,
        nombreArchivo: String
    ): Result<ResultadoGoogleDrive> = mutexGuardado.withLock {
        withContext(Dispatchers.IO) {
            runCatching {
                require(pacienteId.isNotBlank()) { "El examen debe tener un paciente asignado." }
                require(pdf.isFile && pdf.length() > 0L) {
                    "No se pudo generar el PDF del examen."
                }
                val token = auth.tokenValido()
                    ?: error("Conecta tu cuenta de Google Drive desde Mi perfil.")
                val carpeta = sanitizarNombre(pacienteNombre, "Paciente")
                val archivo = sanitizarNombre(nombreArchivo, "informe.pdf")
                val idCarpeta = obtenerOCrearCarpeta(token, pacienteId, carpeta)
                val idArchivoPrevio = buscarArchivo(token, idCarpeta, archivo)?.id
                val subido = subirPdf(
                    token = token,
                    pdf = pdf,
                    nombreArchivo = archivo,
                    idCarpeta = idCarpeta,
                    idArchivoPrevio = idArchivoPrevio
                )
                ResultadoGoogleDrive(
                    modo = ModoGoogleDrive.GOOGLE_DRIVE,
                    carpeta = carpeta,
                    archivo = archivo,
                    detalle = "Informe guardado en Google Drive",
                    webUrl = subido.webViewLink
                )
            }.onFailure { fallo ->
                if (fallo is CancellationException) throw fallo
            }
        }
    }

    private suspend fun obtenerOCrearCarpeta(token: String, pacienteId: String, nombre: String): String {
        val existente = buscarCarpeta(token, pacienteId)
        if (existente?.id != null) {
            if (existente.name != nombre) {
                actualizarNombreCarpeta(token, existente.id, nombre)
            }
            return existente.id
        }

        val metadata = mapOf(
            "name" to nombre,
            "mimeType" to MIME_CARPETA,
            "parents" to listOf(padrePacientes()),
            "appProperties" to mapOf(PROPIEDAD_PACIENTE to pacienteId)
        )
        val peticion = Request.Builder()
            .url(url(apiBase, "files", mapOf("fields" to CAMPOS_ARCHIVO)))
            .header("Authorization", "Bearer $token")
            .post(gson.toJson(metadata).toRequestBody(MEDIA_JSON))
            .build()
        client.newCall(peticion).await().use { respuesta ->
            val cuerpo = respuesta.body?.string().orEmpty()
            if (!respuesta.isSuccessful) falloDrive(cuerpo, respuesta.code)
            return gson.fromJson(cuerpo, DriveFile::class.java).id
                ?: error("Google Drive no devolvió el identificador de la carpeta.")
        }
    }

    private suspend fun actualizarNombreCarpeta(token: String, id: String, nombre: String) {
        val peticion = Request.Builder()
            .url(url(apiBase, "files/$id", mapOf("fields" to CAMPOS_ARCHIVO)))
            .header("Authorization", "Bearer $token")
            .patch(gson.toJson(mapOf("name" to nombre)).toRequestBody(MEDIA_JSON))
            .build()
        client.newCall(peticion).await().use { respuesta ->
            val cuerpo = respuesta.body?.string().orEmpty()
            if (!respuesta.isSuccessful) falloDrive(cuerpo, respuesta.code)
        }
    }

    private suspend fun buscarCarpeta(token: String, pacienteId: String): DriveFile? {
        val consulta = listOf(
            "appProperties has { key='$PROPIEDAD_PACIENTE' and " +
                "value='${escaparConsulta(pacienteId)}' }",
            "mimeType = '$MIME_CARPETA'",
            "trashed = false",
            "'${escaparConsulta(padrePacientes())}' in parents"
        ).joinToString(" and ")
        return buscarUno(token, consulta)
    }

    private suspend fun buscarArchivo(token: String, idCarpeta: String, nombre: String): DriveFile? {
        val consulta = listOf(
            "name = '${escaparConsulta(nombre)}'",
            "mimeType = '$MIME_PDF'",
            "trashed = false",
            "'${escaparConsulta(idCarpeta)}' in parents"
        ).joinToString(" and ")
        return buscarUno(token, consulta)
    }

    private suspend fun buscarUno(token: String, consulta: String): DriveFile? {
        val direccion = url(
            apiBase,
            "files",
            mapOf(
                "q" to consulta,
                "pageSize" to "1",
                "spaces" to "drive",
                "fields" to "files($CAMPOS_ARCHIVO)"
            )
        )
        val peticion = Request.Builder()
            .url(direccion)
            .header("Authorization", "Bearer $token")
            .get()
            .build()
        client.newCall(peticion).await().use { respuesta ->
            val cuerpo = respuesta.body?.string().orEmpty()
            if (!respuesta.isSuccessful) falloDrive(cuerpo, respuesta.code)
            val lista = gson.fromJson(cuerpo, DriveList::class.java)
            return lista.files.firstOrNull()
        }
    }

    /** Inicia una subida reanudable y envía el PDF completo en la segunda petición. */
    private suspend fun subirPdf(
        token: String,
        pdf: File,
        nombreArchivo: String,
        idCarpeta: String,
        idArchivoPrevio: String?
    ): DriveFile {
        val metadata = mutableMapOf<String, Any>(
            "name" to nombreArchivo,
            "mimeType" to MIME_PDF
        )
        if (idArchivoPrevio == null) metadata["parents"] = listOf(idCarpeta)

        val segmento = if (idArchivoPrevio == null) "files" else "files/$idArchivoPrevio"
        val inicio = Request.Builder()
            .url(
                url(
                    uploadBase,
                    segmento,
                    mapOf("uploadType" to "resumable", "fields" to CAMPOS_ARCHIVO)
                )
            )
            .header("Authorization", "Bearer $token")
            .header("X-Upload-Content-Type", MIME_PDF)
            .header("X-Upload-Content-Length", pdf.length().toString())
            .method(
                if (idArchivoPrevio == null) "POST" else "PATCH",
                gson.toJson(metadata).toRequestBody(MEDIA_JSON)
            )
            .build()

        val urlSesion = client.newCall(inicio).await().use { respuesta ->
            val cuerpo = respuesta.body?.string().orEmpty()
            if (!respuesta.isSuccessful) falloDrive(cuerpo, respuesta.code)
            respuesta.header("Location")?.takeIf { it.isNotBlank() }
                ?: error("Google Drive no entregó la sesión de subida del PDF.")
        }

        val subida = Request.Builder()
            .url(urlSesion)
            .put(pdf.asRequestBody(MEDIA_PDF))
            .build()
        client.newCall(subida).await().use { respuesta ->
            val cuerpo = respuesta.body?.string().orEmpty()
            if (!respuesta.isSuccessful) falloDrive(cuerpo, respuesta.code)
            if (cuerpo.isBlank()) {
                return DriveFile(id = idArchivoPrevio, name = nombreArchivo)
            }
            return gson.fromJson(cuerpo, DriveFile::class.java)
        }
    }

    private fun url(base: String, segmento: String, parametros: Map<String, String>): HttpUrl {
        val builder = base.toHttpUrl().newBuilder()
        segmento.split('/').forEach(builder::addPathSegment)
        parametros.forEach(builder::addQueryParameter)
        return builder.build()
    }

    private fun padrePacientes(): String = carpetaRaizId.trim().ifBlank { "root" }

    private fun escaparConsulta(valor: String): String =
        valor.replace("\\", "\\\\").replace("'", "\\'")

    private fun sanitizarNombre(valor: String, alternativo: String): String {
        val limpio = valor
            .replace(Regex("[\\\\/:*?\"<>|\\u0000-\\u001F]"), "_")
            .trim()
            .trimEnd('.', ' ')
        return limpio.ifBlank { alternativo }.take(160)
    }

    private fun falloDrive(cuerpo: String, codigo: Int): Nothing {
        if (codigo == 401) throw TokenDriveInvalidoException()
        error(mensajeDrive(cuerpo, codigo))
    }

    private fun mensajeDrive(cuerpo: String, codigo: Int): String {
        val mensaje = runCatching {
            JsonParser.parseString(cuerpo).asJsonObject
                .getAsJsonObject("error")
                ?.get("message")?.asString
        }.getOrNull()
        return mensaje ?: "Google Drive respondió HTTP $codigo."
    }

    private data class DriveList(val files: List<DriveFile> = emptyList())

    private data class DriveFile(
        val id: String? = null,
        val name: String? = null,
        val webViewLink: String? = null
    )

    /** Ejecuta OkHttp sin bloquear un hilo y cancela la llamada junto con la corrutina. */
    private suspend fun Call.await(): Response = suspendCancellableCoroutine { continuacion ->
        continuacion.invokeOnCancellation { cancel() }
        enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) {
                if (continuacion.isActive) continuacion.resumeWithException(e)
            }

            override fun onResponse(call: Call, response: Response) {
                continuacion.resume(response) { _, respuesta, _ -> respuesta.close() }
            }
        })
    }

    companion object {
        private const val API_BASE = "https://www.googleapis.com/drive/v3/"
        private const val UPLOAD_BASE = "https://www.googleapis.com/upload/drive/v3/"
        private const val MIME_CARPETA = "application/vnd.google-apps.folder"
        private const val MIME_PDF = "application/pdf"
        private const val PROPIEDAD_PACIENTE = "pacienteId"
        private const val CAMPOS_ARCHIVO = "id,name,webViewLink"
        private val MEDIA_JSON = "application/json; charset=UTF-8".toMediaType()
        private val MEDIA_PDF = MIME_PDF.toMediaType()

        fun crearCliente(): OkHttpClient = OkHttpClient.Builder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .writeTimeout(60, TimeUnit.SECONDS)
            .build()
    }
}
