package com.equipo7.oftaapp

import android.app.Application
import com.equipo7.oftaapp.data.local.AppDatabase
import com.equipo7.oftaapp.network.ExternaRemoteService
import com.equipo7.oftaapp.network.FhirRemoteService
import com.equipo7.oftaapp.network.googledrive.GoogleDriveAuth
import com.equipo7.oftaapp.network.googledrive.GoogleDriveLocalService
import com.equipo7.oftaapp.network.googledrive.GoogleDriveService
import com.equipo7.oftaapp.repository.AutenticacionRepository
import com.equipo7.oftaapp.repository.DatosDemo
import com.equipo7.oftaapp.repository.DocumentoRepository
import com.equipo7.oftaapp.repository.ExamenRepository
import com.equipo7.oftaapp.repository.GoogleDriveRepository
import com.equipo7.oftaapp.repository.PacienteRepository
import com.equipo7.oftaapp.repository.PreferenciasRepository
import com.equipo7.oftaapp.repository.UsuarioRepository

class OftaApplication : Application() {
    val database: AppDatabase by lazy { AppDatabase.obtener(this) }
    val fhirRemoteService: FhirRemoteService by lazy { FhirRemoteService() }
    val externaRemoteService: ExternaRemoteService by lazy { ExternaRemoteService() }
    val documentoRepository: DocumentoRepository by lazy { DocumentoRepository(this) }
    val autenticacionRepository: AutenticacionRepository by lazy {
        AutenticacionRepository(database)
    }
    val pacienteRepository: PacienteRepository by lazy { PacienteRepository(database, fhirRemoteService) }
    val usuarioRepository: UsuarioRepository by lazy { UsuarioRepository(database) }
    private val googleDriveAuth: GoogleDriveAuth by lazy { GoogleDriveAuth(this) }
    val googleDriveRepository: GoogleDriveRepository by lazy {
        GoogleDriveRepository(
            auth = googleDriveAuth,
            drive = GoogleDriveService(
                auth = googleDriveAuth,
                carpetaRaizId = BuildConfig.GOOGLE_DRIVE_PARENT_FOLDER_ID
            ),
            local = GoogleDriveLocalService(this)
        )
    }
    val examenRepository: ExamenRepository by lazy {
        ExamenRepository(database, documentoRepository, this, fhirRemoteService, googleDriveRepository)
    }
    val preferenciasRepository: PreferenciasRepository by lazy { PreferenciasRepository(this) }
    val datosDemo: DatosDemo by lazy { DatosDemo(database, this) }

    override fun onCreate() {
        super.onCreate()
        instance = this
    }

    companion object {
        lateinit var instance: OftaApplication
            private set
    }
}
