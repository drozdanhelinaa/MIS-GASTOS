package com.example.ui

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.database.*
import com.example.network.GeminiClient
import com.example.network.TicketOcrResult
import com.example.repository.GastoRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class GastoViewModel(private val repository: GastoRepository) : ViewModel() {

    // Active session
    val currentUser = MutableStateFlow<ComercialEntity?>(null)

    // UI state flows
    val comerciales: StateFlow<List<ComercialEntity>> = repository.comercialesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val proyectos: StateFlow<List<ProyectoEntity>> = repository.proyectosFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val tiposGasto: StateFlow<List<TipoGastoEntity>> = repository.tiposGastoFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val gastos: StateFlow<List<GastoEntity>> = repository.gastosFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // UI Status indicators
    val isLoggingIn = MutableStateFlow(false)
    val loginError = MutableStateFlow<String?>(null)

    val isOcrLoading = MutableStateFlow(false)
    val isSyncing = MutableStateFlow(false)
    val syncResult = MutableStateFlow<String?>(null)

    init {
        // Automatically check/load default admin into currentUser for easier testing if requested
    }

    // Login action
    fun login(usuario: String, clave: String, onComplete: (Boolean) -> Unit) {
        viewModelScope.launch {
            isLoggingIn.value = true
            loginError.value = null
            try {
                // Special default: admin / admin
                if (usuario.equals("admin", ignoreCase = true) && clave == "admin") {
                    val existingAdmin = repository.getComercialByUsuario("admin")
                    if (existingAdmin != null) {
                        currentUser.value = existingAdmin
                    } else {
                        // Create default admin if missing
                        val defaultAdmin = ComercialEntity(
                            nombre = "Administrador",
                            usuario = "admin",
                            clave = "admin",
                            admin = true,
                            email = "admin@empresa.com",
                            telefono = "123456789",
                            avatar = ""
                        )
                        repository.insertComercial(defaultAdmin)
                        currentUser.value = defaultAdmin
                    }
                    onComplete(true)
                    return@launch
                }

                // Check standard database
                val comercial = repository.getComercialByUsuario(usuario)
                if (comercial != null && comercial.clave == clave) {
                    currentUser.value = comercial
                    onComplete(true)
                } else {
                    loginError.value = "Usuario o contraseña incorrectos"
                    onComplete(false)
                }
            } catch (e: Exception) {
                loginError.value = "Error al iniciar sesión: ${e.message}"
                onComplete(false)
            } finally {
                isLoggingIn.value = false
            }
        }
    }

    fun logout() {
        currentUser.value = null
    }

    // --- CRUD Actions ---

    // Comerciales
    fun saveComercial(comercial: ComercialEntity) {
        viewModelScope.launch {
            if (comercial.id == 0) {
                repository.insertComercial(comercial)
            } else {
                repository.updateComercial(comercial)
            }
        }
    }

    fun deleteComercial(comercial: ComercialEntity) {
        viewModelScope.launch {
            repository.deleteComercial(comercial)
        }
    }

    // Proyectos
    fun saveProyecto(proyecto: ProyectoEntity) {
        viewModelScope.launch {
            if (proyecto.id == 0) {
                repository.insertProyecto(proyecto)
            } else {
                repository.updateProyecto(proyecto)
            }
        }
    }

    fun deleteProyecto(proyecto: ProyectoEntity) {
        viewModelScope.launch {
            repository.deleteProyecto(proyecto)
        }
    }

    // Tipos de Gasto
    fun saveTipoGasto(tipoGasto: TipoGastoEntity) {
        viewModelScope.launch {
            if (tipoGasto.id == 0) {
                repository.insertTipoGasto(tipoGasto)
            } else {
                repository.updateTipoGasto(tipoGasto)
            }
        }
    }

    fun deleteTipoGasto(tipoGasto: TipoGastoEntity) {
        viewModelScope.launch {
            repository.deleteTipoGasto(tipoGasto)
        }
    }

    // Gastos
    fun saveGasto(gasto: GastoEntity) {
        viewModelScope.launch {
            if (gasto.id == 0) {
                repository.insertGasto(gasto)
            } else {
                repository.updateGasto(gasto)
            }
        }
    }

    fun deleteGasto(gasto: GastoEntity) {
        viewModelScope.launch {
            repository.deleteGasto(gasto)
        }
    }

    // --- Gemini OCR Ticket scanning ---
    fun analyzeTicket(context: Context, imageUri: String, onResult: (TicketOcrResult) -> Unit) {
        viewModelScope.launch {
            isOcrLoading.value = true
            try {
                val ocrResult = GeminiClient.analyzeTicket(context, imageUri)
                if (ocrResult != null) {
                    onResult(ocrResult)
                }
            } catch (e: Exception) {
                // Fallback / log
            } finally {
                isOcrLoading.value = false
            }
        }
    }

    // --- Supabase Cloud Sync ---
    fun syncUpload(context: Context) {
        viewModelScope.launch {
            isSyncing.value = true
            syncResult.value = null
            repository.uploadToSupabase(context)
                .onSuccess { msg ->
                    syncResult.value = msg
                }
                .onFailure { err ->
                    syncResult.value = "Error al subir datos: ${err.message}"
                }
            isSyncing.value = false
        }
    }

    fun syncDownload(context: Context) {
        viewModelScope.launch {
            isSyncing.value = true
            syncResult.value = null
            repository.downloadFromSupabase(context)
                .onSuccess { msg ->
                    syncResult.value = msg
                }
                .onFailure { err ->
                    syncResult.value = "Error al descargar datos: ${err.message}"
                }
            isSyncing.value = false
        }
    }

    fun clearSyncMessage() {
        syncResult.value = null
    }
}

class GastoViewModelFactory(private val repository: GastoRepository) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(GastoViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return GastoViewModel(repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
