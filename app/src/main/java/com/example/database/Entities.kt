package com.example.database

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "comerciales")
data class ComercialEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val nombre: String,
    val usuario: String,
    val clave: String,
    val admin: Boolean,
    val email: String,
    val telefono: String,
    val avatar: String
)

@Entity(tableName = "proyectos")
data class ProyectoEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val nombre: String,
    val fechaComienzo: String,
    val presupuesto: Double
)

@Entity(tableName = "tipos_gasto")
data class TipoGastoEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val nombre: String
)

@Entity(tableName = "gastos")
data class GastoEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val proyecto: String,
    val imagenTicket: String, // String representation of URI or base64
    val fecha: String,
    val acreedor: String,
    val comercial: String,
    val tipoGasto: String,
    val importe: Double,
    val observaciones: String
)
