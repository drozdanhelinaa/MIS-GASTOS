package com.example.database

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface ComercialDao {
    @Query("SELECT * FROM comerciales ORDER BY id ASC")
    fun getAllFlow(): Flow<List<ComercialEntity>>

    @Query("SELECT * FROM comerciales ORDER BY id ASC")
    suspend fun getAllList(): List<ComercialEntity>

    @Query("SELECT * FROM comerciales WHERE usuario = :usuario LIMIT 1")
    suspend fun getByUsuario(usuario: String): ComercialEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(comercial: ComercialEntity)

    @Update
    suspend fun update(comercial: ComercialEntity)

    @Delete
    suspend fun delete(comercial: ComercialEntity)

    @Query("DELETE FROM comerciales WHERE id = :id")
    suspend fun deleteById(id: Int)
}

@Dao
interface ProyectoDao {
    @Query("SELECT * FROM proyectos ORDER BY id DESC")
    fun getAllFlow(): Flow<List<ProyectoEntity>>

    @Query("SELECT * FROM proyectos ORDER BY id DESC")
    suspend fun getAllList(): List<ProyectoEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(proyecto: ProyectoEntity)

    @Update
    suspend fun update(proyecto: ProyectoEntity)

    @Delete
    suspend fun delete(proyecto: ProyectoEntity)

    @Query("DELETE FROM proyectos WHERE id = :id")
    suspend fun deleteById(id: Int)
}

@Dao
interface TipoGastoDao {
    @Query("SELECT * FROM tipos_gasto ORDER BY id ASC")
    fun getAllFlow(): Flow<List<TipoGastoEntity>>

    @Query("SELECT * FROM tipos_gasto ORDER BY id ASC")
    suspend fun getAllList(): List<TipoGastoEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(tipoGasto: TipoGastoEntity)

    @Update
    suspend fun update(tipoGasto: TipoGastoEntity)

    @Delete
    suspend fun delete(tipoGasto: TipoGastoEntity)

    @Query("DELETE FROM tipos_gasto WHERE id = :id")
    suspend fun deleteById(id: Int)
}

@Dao
interface GastoDao {
    @Query("SELECT * FROM gastos ORDER BY id DESC")
    fun getAllFlow(): Flow<List<GastoEntity>>

    @Query("SELECT * FROM gastos ORDER BY id DESC")
    suspend fun getAllList(): List<GastoEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(gasto: GastoEntity)

    @Update
    suspend fun update(gasto: GastoEntity)

    @Delete
    suspend fun delete(gasto: GastoEntity)

    @Query("DELETE FROM gastos WHERE id = :id")
    suspend fun deleteById(id: Int)
}
