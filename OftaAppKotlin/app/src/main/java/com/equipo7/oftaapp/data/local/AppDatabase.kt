package com.equipo7.oftaapp.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.equipo7.oftaapp.data.local.dao.DocumentoDao
import com.equipo7.oftaapp.data.local.dao.ExamenDao
import com.equipo7.oftaapp.data.local.dao.PacienteDao
import com.equipo7.oftaapp.data.local.dao.UsuarioDao
import com.equipo7.oftaapp.data.local.entity.DocumentoExamenEntity
import com.equipo7.oftaapp.data.local.entity.ExamenEntity
import com.equipo7.oftaapp.data.local.entity.PacienteEntity
import com.equipo7.oftaapp.data.local.entity.UsuarioEntity

@Database(
    entities = [
        PacienteEntity::class,
        UsuarioEntity::class,
        ExamenEntity::class,
        DocumentoExamenEntity::class
    ],
    version = 3,
    exportSchema = true
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun pacienteDao(): PacienteDao
    abstract fun usuarioDao(): UsuarioDao
    abstract fun examenDao(): ExamenDao
    abstract fun documentoDao(): DocumentoDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun obtener(context: Context): AppDatabase = INSTANCE ?: synchronized(this) {
            INSTANCE ?: Room.databaseBuilder(
                context.applicationContext,
                AppDatabase::class.java,
                "ofta_app.db"
            )
                .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                .build()
                .also { INSTANCE = it }
        }

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE usuarios_ofta_migration (
                        id TEXT NOT NULL PRIMARY KEY,
                        username TEXT NOT NULL,
                        passwordHash TEXT NOT NULL,
                        passwordSalt TEXT NOT NULL,
                        nombreCompleto TEXT NOT NULL,
                        correo TEXT NOT NULL,
                        rol TEXT NOT NULL,
                        pacienteId TEXT,
                        activo INTEGER NOT NULL,
                        FOREIGN KEY(pacienteId) REFERENCES pacientes(id) ON UPDATE NO ACTION ON DELETE SET NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    INSERT INTO usuarios_ofta_migration
                    SELECT id, username, passwordHash, '', nombreCompleto, correo, rol, pacienteId, activo
                    FROM usuarios
                    """.trimIndent()
                )
                db.execSQL("DROP TABLE usuarios")
                db.execSQL("ALTER TABLE usuarios_ofta_migration RENAME TO usuarios")
                db.execSQL("CREATE UNIQUE INDEX index_usuarios_username ON usuarios(username)")
                db.execSQL("CREATE INDEX index_usuarios_pacienteId ON usuarios(pacienteId)")
            }
        }

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE pacientes ADD COLUMN nombres TEXT")
                db.execSQL("ALTER TABLE pacientes ADD COLUMN apellidos TEXT")
                listOf(
                    "conclusion",
                    "agudezaVisualDerecha",
                    "agudezaVisualIzquierda",
                    "presionIntraocularDerecha",
                    "presionIntraocularIzquierda",
                    "refraccionEsferica",
                    "longitudAxial",
                    "detalleSincronizacion"
                ).forEach { columna ->
                    db.execSQL("ALTER TABLE examenes ADD COLUMN $columna TEXT NOT NULL DEFAULT ''")
                }
                db.execSQL("ALTER TABLE examenes ADD COLUMN sincronizacion TEXT NOT NULL DEFAULT 'PENDIENTE'")
                db.execSQL("ALTER TABLE examenes ADD COLUMN driveFileId TEXT")
            }
        }
    }
}
