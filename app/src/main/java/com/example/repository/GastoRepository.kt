package com.example.repository

import android.content.Context
import android.util.Log
import com.example.database.*
import com.example.network.SupabaseClient
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

class GastoRepository(private val db: AppDatabase) {
    private val TAG = "GastoRepository"
    private val moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()

    // Room DAOs
    private val comercialDao = db.comercialDao()
    private val proyectoDao = db.proyectoDao()
    private val tipoGastoDao = db.tipoGastoDao()
    private val gastoDao = db.gastoDao()

    // Flows for UI
    val comercialesFlow: Flow<List<ComercialEntity>> = comercialDao.getAllFlow()
    val proyectosFlow: Flow<List<ProyectoEntity>> = proyectoDao.getAllFlow()
    val tiposGastoFlow: Flow<List<TipoGastoEntity>> = tipoGastoDao.getAllFlow()
    val gastosFlow: Flow<List<GastoEntity>> = gastoDao.getAllFlow()

    // --- Local DB CRUD Ops ---
    
    // Comerciales
    suspend fun getComercialByUsuario(usuario: String): ComercialEntity? = withContext(Dispatchers.IO) {
        comercialDao.getByUsuario(usuario)
    }
    suspend fun insertComercial(comercial: ComercialEntity) = withContext(Dispatchers.IO) {
        comercialDao.insert(comercial)
    }
    suspend fun updateComercial(comercial: ComercialEntity) = withContext(Dispatchers.IO) {
        comercialDao.update(comercial)
    }
    suspend fun deleteComercial(comercial: ComercialEntity) = withContext(Dispatchers.IO) {
        comercialDao.delete(comercial)
    }

    // Proyectos
    suspend fun insertProyecto(proyecto: ProyectoEntity) = withContext(Dispatchers.IO) {
        proyectoDao.insert(proyecto)
    }
    suspend fun updateProyecto(proyecto: ProyectoEntity) = withContext(Dispatchers.IO) {
        proyectoDao.update(proyecto)
    }
    suspend fun deleteProyecto(proyecto: ProyectoEntity) = withContext(Dispatchers.IO) {
        proyectoDao.delete(proyecto)
    }

    // Tipos de Gasto
    suspend fun insertTipoGasto(tipoGasto: TipoGastoEntity) = withContext(Dispatchers.IO) {
        tipoGastoDao.insert(tipoGasto)
    }
    suspend fun updateTipoGasto(tipoGasto: TipoGastoEntity) = withContext(Dispatchers.IO) {
        tipoGastoDao.update(tipoGasto)
    }
    suspend fun deleteTipoGasto(tipoGasto: TipoGastoEntity) = withContext(Dispatchers.IO) {
        tipoGastoDao.delete(tipoGasto)
    }

    // Gastos
    suspend fun insertGasto(gasto: GastoEntity) = withContext(Dispatchers.IO) {
        gastoDao.insert(gasto)
    }
    suspend fun updateGasto(gasto: GastoEntity) = withContext(Dispatchers.IO) {
        gastoDao.update(gasto)
    }
    suspend fun deleteGasto(gasto: GastoEntity) = withContext(Dispatchers.IO) {
        gastoDao.delete(gasto)
    }

    // --- Supabase Sync Ops ---

    // Option A: Upload local SQLite tables to Supabase
    suspend fun uploadToSupabase(context: Context): Result<String> = withContext(Dispatchers.IO) {
        if (!SupabaseClient.isConfigured(context)) {
            return@withContext Result.failure(Exception("Supabase no está configurado. Por favor, especifica la URL y Anon Key."))
        }

        try {
            // 1. Sync Comerciales
            val localesCom = comercialDao.getAllList()
            if (localesCom.isNotEmpty()) {
                val arrayJson = localesCom.joinToString(separator = ",", prefix = "[", postfix = "]") { c ->
                    // Escape JSON strings safely
                    val cleanNombre = escapeJson(c.nombre)
                    val cleanUsuario = escapeJson(c.usuario)
                    val cleanClave = escapeJson(c.clave)
                    val cleanEmail = escapeJson(c.email)
                    val cleanTelefono = escapeJson(c.telefono)
                    val cleanAvatar = escapeJson(c.avatar)
                    """{"id": ${c.id}, "nombre": "$cleanNombre", "usuario": "$cleanUsuario", "clave": "$cleanClave", "admin": ${c.admin}, "email": "$cleanEmail", "telefono": "$cleanTelefono", "avatar": "$cleanAvatar"}"""
                }
                SupabaseClient.upsert(context, "comerciales", arrayJson)
                    ?: throw Exception("Error al subir comerciales a Supabase")
            }

            // 2. Sync Proyectos
            val localesPro = proyectoDao.getAllList()
            if (localesPro.isNotEmpty()) {
                val arrayJson = localesPro.joinToString(separator = ",", prefix = "[", postfix = "]") { p ->
                    val cleanNombre = escapeJson(p.nombre)
                    val cleanFecha = escapeJson(p.fechaComienzo)
                    """{"id": ${p.id}, "nombre": "$cleanNombre", "fecha_comienzo": "$cleanFecha", "presupuesto": ${p.presupuesto}}"""
                }
                SupabaseClient.upsert(context, "proyectos", arrayJson)
                    ?: throw Exception("Error al subir proyectos a Supabase")
            }

            // 3. Sync Tipos Gasto
            val localesTip = tipoGastoDao.getAllList()
            if (localesTip.isNotEmpty()) {
                val arrayJson = localesTip.joinToString(separator = ",", prefix = "[", postfix = "]") { t ->
                    val cleanNombre = escapeJson(t.nombre)
                    """{"id": ${t.id}, "nombre": "$cleanNombre"}"""
                }
                SupabaseClient.upsert(context, "tipos_gasto", arrayJson)
                    ?: throw Exception("Error al subir tipos de gasto a Supabase")
            }

            // 4. Sync Gastos
            val localesGas = gastoDao.getAllList()
            if (localesGas.isNotEmpty()) {
                val arrayJson = localesGas.joinToString(separator = ",", prefix = "[", postfix = "]") { g ->
                    val cleanProj = escapeJson(g.proyecto)
                    val cleanImg = escapeJson(g.imagenTicket)
                    val cleanFecha = escapeJson(g.fecha)
                    val cleanAcree = escapeJson(g.acreedor)
                    val cleanComer = escapeJson(g.comercial)
                    val cleanTipo = escapeJson(g.tipoGasto)
                    val cleanObs = escapeJson(g.observaciones)
                    """{"id": ${g.id}, "proyecto": "$cleanProj", "imagen_ticket": "$cleanImg", "fecha": "$cleanFecha", "acreedor": "$cleanAcree", "comercial": "$cleanComer", "tipo_gasto": "$cleanTipo", "importe": ${g.importe}, "observaciones": "$cleanObs"}"""
                }
                SupabaseClient.upsert(context, "gastos", arrayJson)
                    ?: throw Exception("Error al subir gastos a Supabase")
            }

            Result.success("¡Datos locales subidos con éxito a Supabase!")
        } catch (e: Exception) {
            Log.e(TAG, "Error in uploadToSupabase: ${e.message}", e)
            Result.failure(e)
        }
    }

    // Option B: Download Supabase tables into local SQLite Room DB
    suspend fun downloadFromSupabase(context: Context): Result<String> = withContext(Dispatchers.IO) {
        if (!SupabaseClient.isConfigured(context)) {
            return@withContext Result.failure(Exception("Supabase no está configurado. Por favor, especifica la URL y Anon Key."))
        }

        try {
            // 1. Sync Comerciales
            val resCom = SupabaseClient.select(context, "comerciales")
            if (resCom != null) {
                val type = Types.newParameterizedType(List::class.java, Map::class.java)
                val adapter = moshi.adapter<List<Map<String, Any>>>(type)
                val list = adapter.fromJson(resCom)
                list?.forEach { map ->
                    val id = (map["id"] as? Double)?.toInt() ?: 0
                    val nombre = map["nombre"] as? String ?: ""
                    val usuario = map["usuario"] as? String ?: ""
                    val clave = map["clave"] as? String ?: ""
                    val admin = map["admin"] as? Boolean ?: false
                    val email = map["email"] as? String ?: ""
                    val telefono = map["telefono"] as? String ?: ""
                    val avatar = map["avatar"] as? String ?: ""

                    if (usuario.isNotEmpty()) {
                        comercialDao.insert(ComercialEntity(id, nombre, usuario, clave, admin, email, telefono, avatar))
                    }
                }
            }

            // 2. Sync Proyectos
            val resPro = SupabaseClient.select(context, "proyectos")
            if (resPro != null) {
                val type = Types.newParameterizedType(List::class.java, Map::class.java)
                val adapter = moshi.adapter<List<Map<String, Any>>>(type)
                val list = adapter.fromJson(resPro)
                list?.forEach { map ->
                    val id = (map["id"] as? Double)?.toInt() ?: 0
                    val nombre = map["nombre"] as? String ?: ""
                    val fechaComienzo = map["fecha_comienzo"] as? String ?: ""
                    val presupuesto = map["presupuesto"] as? Double ?: 0.0

                    if (nombre.isNotEmpty()) {
                        proyectoDao.insert(ProyectoEntity(id, nombre, fechaComienzo, presupuesto))
                    }
                }
            }

            // 3. Sync Tipos de Gasto
            val resTip = SupabaseClient.select(context, "tipos_gasto")
            if (resTip != null) {
                val type = Types.newParameterizedType(List::class.java, Map::class.java)
                val adapter = moshi.adapter<List<Map<String, Any>>>(type)
                val list = adapter.fromJson(resTip)
                list?.forEach { map ->
                    val id = (map["id"] as? Double)?.toInt() ?: 0
                    val nombre = map["nombre"] as? String ?: ""

                    if (nombre.isNotEmpty()) {
                        tipoGastoDao.insert(TipoGastoEntity(id, nombre))
                    }
                }
            }

            // 4. Sync Gastos
            val resGas = SupabaseClient.select(context, "gastos")
            if (resGas != null) {
                val type = Types.newParameterizedType(List::class.java, Map::class.java)
                val adapter = moshi.adapter<List<Map<String, Any>>>(type)
                val list = adapter.fromJson(resGas)
                list?.forEach { map ->
                    val id = (map["id"] as? Double)?.toInt() ?: 0
                    val proyecto = map["proyecto"] as? String ?: ""
                    val imagenTicket = map["imagen_ticket"] as? String ?: ""
                    val fecha = map["fecha"] as? String ?: ""
                    val acreedor = map["acreedor"] as? String ?: ""
                    val comercial = map["comercial"] as? String ?: ""
                    val tipoGasto = map["tipo_gasto"] as? String ?: ""
                    val importe = map["importe"] as? Double ?: 0.0
                    val observaciones = map["observaciones"] as? String ?: ""

                    if (proyecto.isNotEmpty() && comercial.isNotEmpty()) {
                        gastoDao.insert(GastoEntity(id, proyecto, imagenTicket, fecha, acreedor, comercial, tipoGasto, importe, observaciones))
                    }
                }
            }

            Result.success("¡Datos descargados con éxito de Supabase!")
        } catch (e: Exception) {
            Log.e(TAG, "Error in downloadFromSupabase: ${e.message}", e)
            Result.failure(e)
        }
    }

    // Escape helper to prevent invalid JSON payloads
    private fun escapeJson(str: String): String {
        return str.replace("\\", "\\\\")
            .replace("\"", "\\\"")
            .replace("\n", "\\n")
            .replace("\r", "\\r")
            .replace("\t", "\\t")
    }
}
