package com.example.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(
    entities = [
        ComercialEntity::class,
        ProyectoEntity::class,
        TipoGastoEntity::class,
        GastoEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun comercialDao(): ComercialDao
    abstract fun proyectoDao(): ProyectoDao
    abstract fun tipoGastoDao(): TipoGastoDao
    abstract fun gastoDao(): GastoDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context, scope: CoroutineScope): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "gestor_gastos_database"
                )
                .addCallback(DatabaseCallback(scope))
                .build()
                INSTANCE = instance
                instance
            }
        }
    }

    private class DatabaseCallback(
        private val scope: CoroutineScope
    ) : RoomDatabase.Callback() {
        override fun onCreate(db: SupportSQLiteDatabase) {
            super.onCreate(db)
            INSTANCE?.let { database ->
                scope.launch(Dispatchers.IO) {
                    prepopulateDatabase(database)
                }
            }
        }

        suspend fun prepopulateDatabase(db: AppDatabase) {
            val comercialDao = db.comercialDao()
            val tipoGastoDao = db.tipoGastoDao()
            val proyectoDao = db.proyectoDao()

            // Pre-populate admin account
            comercialDao.insert(
                ComercialEntity(
                    nombre = "Administrador",
                    usuario = "admin",
                    clave = "admin",
                    admin = true,
                    email = "admin@empresa.com",
                    telefono = "123456789",
                    avatar = "" // empty string means default avatar
                )
            )

            // Pre-populate test user/commercial
            comercialDao.insert(
                ComercialEntity(
                    nombre = "Juan Pérez",
                    usuario = "juan",
                    clave = "1234",
                    admin = false,
                    email = "juan@empresa.com",
                    telefono = "654321098",
                    avatar = ""
                )
            )

            // Pre-populate standard expense types
            tipoGastoDao.insert(TipoGastoEntity(nombre = "Desplazamientos"))
            tipoGastoDao.insert(TipoGastoEntity(nombre = "Comidas"))
            tipoGastoDao.insert(TipoGastoEntity(nombre = "Otros gastos"))
            tipoGastoDao.insert(TipoGastoEntity(nombre = "Alojamiento"))

            // Pre-populate some projects
            proyectoDao.insert(
                ProyectoEntity(
                    nombre = "Proyecto Alfa",
                    fechaComienzo = "2026-01-15",
                    presupuesto = 15000.0
                )
            )
            proyectoDao.insert(
                ProyectoEntity(
                    nombre = "Expansión Regional",
                    fechaComienzo = "2026-03-01",
                    presupuesto = 50000.0
                )
            )
        }
    }
}
