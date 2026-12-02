package com.equipo7.oftaapp.network.googledrive

import com.equipo7.oftaapp.util.RutChileno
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
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import java.io.File
import java.io.IOException
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/**
 * Cliente testeable de Drive API v3.
 *
 * Crea y reutiliza: Ofta App/Pacientes/Apellidos Nombres - RUT/Examen_fecha_hora.pdf.
 * [carpetaRaizId] es solamente el contenedor opcional de "Ofta App"; "root" es Mi unidad.
 */
class GoogleDriveService(
    private val auth: ProveedorTokenGoogleDrive,
    private val client: OkHttpClient = crearCliente(),
    private val apiBase: String = API_BASE,
    private val uploadBase: String = UPLOAD_BASE,
    private val carpetaRaizId: String = "root"
) {
    private val gson = Gson()
    private val mutexGuardado = Mutex()

    val configurado: Boolean get() = auth.configurado

    suspend fun guardarExamen(
        examenId: String,
        rut: String,
        pacienteNombre: String,
        pdf: File,
        nombreArchivo: String,
        driveFileId: String? = null
    ): Result<ResultadoGoogleDrive> = mutexGuardado.withLock {
        withContext(Dispatchers.IO) {
            runCatching {
                require(examenId.isNotBlank()) { "El examen no tiene un identificador válido." }
                require(rut.isNotBlank()) { "El paciente debe tener un RUT para crear su carpeta." }
                require(pdf.isFile && pdf.length() > 0L) { "No se pudo generar el PDF del examen." }

                val token = auth.tokenValido()
                    ?: throw TokenDriveInvalidoException(
                        "Conecta tu cuenta de Google Drive desde Mi perfil antes de sincronizar."
                    )
                val rutCanonico = RutChileno.canonico(rut)
                val rutNormalizado = RutChileno.normalizado(rutCanonico)
                val carpeta = DriveNombres.carpetaPaciente(pacienteNombre, rutCanonico)
                val archivo = DriveNombres.archivoPdf(nombreArchivo)

                val contenedor = carpetaRaizId.trim().ifBlank { "root" }
                val idRaiz = obtenerOCrearCarpetaGeneral(token, NOMBRE_RAIZ, contenedor).idRequerido()
                val idPacientes = obtenerOCrearCarpetaGeneral(token, NOMBRE_PACIENTES, idRaiz)
                    .idRequerido()
                val idCarpeta = obtenerOCrearCarpetaPaciente(
                    token = token,
                    idPacientes = idPacientes,
                    rutNormalizado = rutNormalizado,
                    nombre = carpeta
                )
                val idArchivoPrevio = buscarArchivo(
                    token = token,
                    idCarpeta = idCarpeta,
                    examenId = examenId,
                    nombreArchivo = archivo
                )?.id ?: driveFileId?.takeIf { it.isNotBlank() }
                val subido = subirPdf(
                    token = token,
                    pdf = pdf,
                    nombreArchivo = archivo,
                    examenId = examenId,
                    idCarpeta = idCarpeta,
                    idArchivoPrevio = idArchivoPrevio
                )
                val idSubido = subido.id ?: idArchivoPrevio
                if (idSubido.isNullOrBlank()) {
                    throw OperacionDriveException(
                        "Google Drive no confirmó el identificador del informe subido."
                    )
                }
                ResultadoGoogleDrive(
                    modo = ModoGoogleDrive.GOOGLE_DRIVE,
                    carpeta = carpeta,
                    archivo = subido.name ?: archivo,
                    detalle = "Informe sincronizado en Google Drive.",
                    webUrl = subido.webViewLink,
                    driveFileId = idSubido
                )
            }.onFailure { fallo ->
                if (fallo is CancellationException) throw fallo
            }
        }
    }

    /** Compatibilidad de firma: sin RUT y examenId no es seguro crear ni buscar carpetas. */
    @Deprecated("Usa la sobrecarga con examenId, RUT y driveFileId.")
    suspend fun guardarExamen(
        pacienteId: String,
        pacienteNombre: String,
        pdf: File,
        nombreArchivo: String
    ): Result<ResultadoGoogleDrive> = Result.failure(
        ConfiguracionDriveException(
            "La sincronización requiere el identificador del examen y el RUT del paciente."
        )
    )

    private suspend fun obtenerOCrearCarpetaGeneral(
        token: String,
        nombre: String,
        idPadre: String
    ): DriveFile {
        buscarCarpetaPorNombre(token, nombre, idPadre)?.let { return it }
        return crearCarpeta(token, nombre, idPadre, appProperties = null)
    }

    private suspend fun obtenerOCrearCarpetaPaciente(
        token: String,
        idPacientes: String,
        rutNormalizado: String,
        nombre: String
    ): String {
        val existente = buscarCarpetaPaciente(token, idPacientes, rutNormalizado)
        if (existente != null) {
            val id = existente.idRequerido()
            if (existente.name != nombre) actualizarNombreCarpeta(token, id, nombre)
            return id
        }
        return crearCarpeta(
            token = token,
            nombre = nombre,
            idPadre = idPacientes,
            appProperties = mapOf(PROPIEDAD_RUT to rutNormalizado)
        ).idRequerido()
    }

    private suspend fun crearCarpeta(
        token: String,
        nombre: String,
        idPadre: String,
        appProperties: Map<String, String>?
    ): DriveFile {
        val metadata = mutableMapOf<String, Any>(
            "name" to nombre,
            "mimeType" to MIME_CARPETA,
            "parents" to listOf(idPadre)
        )
        if (appProperties != null) metadata["appProperties"] = appProperties
        val peticion = Request.Builder()
            .url(url(apiBase, "files", mapOf("fields" to CAMPOS_ARCHIVO)))
            .header("Authorization", "Bearer $token")
            .post(gson.toJson(metadata).toRequestBody(MEDIA_JSON))
            .build()
        client.newCall(peticion).await().use { respuesta ->
            val cuerpo = respuesta.body?.string().orEmpty()
            if (!respuesta.isSuccessful) falloDrive(cuerpo, respuesta.code)
            return gson.fromJson(cuerpo, DriveFile::class.java)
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

    private suspend fun buscarCarpetaPorNombre(
        token: String,
        nombre: String,
        idPadre: String
    ): DriveFile? {
        val consulta = listOf(
            "name = '${escaparConsulta(nombre)}'",
            "mimeType = '$MIME_CARPETA'",
            "trashed = false",
            "'${escaparConsulta(idPadre)}' in parents"
        ).joinToString(" and ")
        return buscarUno(token, consulta)
    }

    private suspend fun buscarCarpetaPaciente(
        token: String,
        idPacientes: String,
        rutNormalizado: String
    ): DriveFile? {
        val consulta = listOf(
            "appProperties has { key='$PROPIEDAD_RUT' and " +
                "value='${escaparConsulta(rutNormalizado)}' }",
            "mimeType = '$MIME_CARPETA'",
            "trashed = false",
            "'${escaparConsulta(idPacientes)}' in parents"
        ).joinToString(" and ")
        return buscarUno(token, consulta)
    }

    private suspend fun buscarArchivo(
        token: String,
        idCarpeta: String,
        examenId: String,
        nombreArchivo: String
    ): DriveFile? {
        val porExamen = "appProperties has { key='$PROPIEDAD_EXAMEN' and " +
            "value='${escaparConsulta(examenId)}' }"
        val porNombre = "name = '${escaparConsulta(nombreArchivo)}'"
        val consulta = listOf(
            "($porExamen or $porNombre)",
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

    /** PATCH para un archivo existente; POST solamente cuando no hay ninguno reutilizable. */
    private suspend fun subirPdf(
        token: String,
        pdf: File,
        nombreArchivo: String,
        examenId: String,
        idCarpeta: String,
        idArchivoPrevio: String?
    ): DriveFile {
        val metadata = mutableMapOf<String, Any>(
            "name" to nombreArchivo,
            "mimeType" to MIME_PDF,
            "appProperties" to mapOf(PROPIEDAD_EXAMEN to examenId)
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
                ?: throw OperacionDriveException(
                    "Google Drive no entregó una sesión para subir el informe."
                )
        }

        val subida = Request.Builder()
            .url(urlSesion)
            .put(pdf.asRequestBody(MEDIA_PDF))
            .build()
        client.newCall(subida).await().use { respuesta ->
            val cuerpo = respuesta.body?.string().orEmpty()
            if (!respuesta.isSuccessful) falloDrive(cuerpo, respuesta.code)
            if (cuerpo.isBlank()) return DriveFile(id = idArchivoPrevio, name = nombreArchivo)
            return gson.fromJson(cuerpo, DriveFile::class.java)
        }
    }

    private fun url(base: String, segmento: String, parametros: Map<String, String>): HttpUrl {
        val builder = base.toHttpUrl().newBuilder()
        segmento.split('/').forEach(builder::addPathSegment)
        parametros.forEach(builder::addQueryParameter)
        return builder.build()
    }

    private fun escaparConsulta(valor: String): String =
        valor.replace("\\", "\\\\").replace("'", "\\'")

    private fun falloDrive(cuerpo: String, codigo: Int): Nothing {
        if (codigo == 401) throw TokenDriveInvalidoException()
        val razones = razonesDrive(cuerpo)
        if (codigo == 403) {
            if (razones.any { it in RAZONES_RED_TEMPORAL }) {
                throw RedDriveException(
                    "Google Drive está limitando temporalmente las solicitudes. Se reintentará después."
                )
            }
            if (razones.any { it in RAZONES_CUOTA }) {
                val mensaje = if ("storageQuotaExceeded" in razones) {
                    "No hay espacio suficiente en Google Drive. Libera espacio y vuelve a intentarlo."
                } else {
                    "Se superó una cuota de Google Drive. Revisa los límites antes de reintentar."
                }
                throw CuotaDriveException(mensaje)
            }
        }
        if (codigo == 429 || codigo == 408 || codigo in 500..599) throw RedDriveException()
        throw OperacionDriveException(
            "Google Drive rechazó la operación (HTTP $codigo). Revisa la configuración y los permisos."
        )
    }

    private fun razonesDrive(cuerpo: String): Set<String> = runCatching {
        JsonParser.parseString(cuerpo).asJsonObject
            .getAsJsonObject("error")
            ?.getAsJsonArray("errors")
            ?.mapNotNull { elemento ->
                runCatching { elemento.asJsonObject.get("reason")?.asString }.getOrNull()
            }
            ?.toSet()
            .orEmpty()
    }.getOrDefault(emptySet())

    private data class DriveList(val files: List<DriveFile> = emptyList())

    private data class DriveFile(
        val id: String? = null,
        val name: String? = null,
        val webViewLink: String? = null
    ) {
        fun idRequerido(): String = id?.takeIf { it.isNotBlank() }
            ?: throw OperacionDriveException("Google Drive no devolvió el identificador de una carpeta.")
    }

    /** Ejecuta OkHttp sin bloquear un hilo y clasifica IOException como fallo temporal de red. */
    private suspend fun Call.await(): Response = suspendCancellableCoroutine { continuacion ->
        continuacion.invokeOnCancellation { cancel() }
        enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) {
                if (continuacion.isActive) {
                    val error = if (e is RedDriveException) e else RedDriveException(causa = e)
                    continuacion.resumeWithException(error)
                }
            }

            override fun onResponse(call: Call, response: Response) {
                continuacion.resume(response) { _, respuesta, _ -> respuesta.close() }
            }
        })
    }

    companion object {
        private const val API_BASE = "https://www.googleapis.com/drive/v3/"
        private const val UPLOAD_BASE = "https://www.googleapis.com/upload/drive/v3/"
        private const val NOMBRE_RAIZ = "Ofta App"
        private const val NOMBRE_PACIENTES = "Pacientes"
        private const val MIME_CARPETA = "application/vnd.google-apps.folder"
        private const val MIME_PDF = "application/pdf"
        private const val PROPIEDAD_RUT = "rutNormalizado"
        private const val PROPIEDAD_EXAMEN = "examenId"
        private const val CAMPOS_ARCHIVO = "id,name,webViewLink"
        private val RAZONES_CUOTA = setOf(
            "storageQuotaExceeded",
            "dailyLimitExceeded",
            "dailyLimitExceededUnreg",
            "teamDriveFileLimitExceeded"
        )
        private val RAZONES_RED_TEMPORAL = setOf("rateLimitExceeded", "userRateLimitExceeded")
        private val MEDIA_JSON = "application/json; charset=UTF-8".toMediaType()
        private val MEDIA_PDF = MIME_PDF.toMediaType()

        fun crearCliente(): OkHttpClient = OkHttpClient.Builder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .writeTimeout(60, TimeUnit.SECONDS)
            .build()
    }
}
