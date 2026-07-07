package com.example.ui

import android.content.Context
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.database.*
import com.example.network.SupabaseClient
import java.io.File
import java.util.*

@Composable
fun MainAppContainer(viewModel: GastoViewModel) {
    val context = LocalContext.current
    val currentUserState by viewModel.currentUser.collectAsState()

    AnimatedContent(
        targetState = currentUserState,
        transitionSpec = {
            fadeIn(animationSpec = spring()) togetherWith fadeOut(animationSpec = spring())
        },
        label = "login_transition"
    ) { user ->
        if (user == null) {
            LoginScreen(viewModel = viewModel)
        } else {
            AppLayout(viewModel = viewModel, user = user)
        }
    }
}

// ----------------------------------------------------
// 1. PANTALLA DE INICIO (USUARIO Y CLAVE / LOGIN)
// ----------------------------------------------------
@Composable
fun LoginScreen(viewModel: GastoViewModel) {
    val context = LocalContext.current
    var usuario by remember { mutableStateOf("") }
    var clave by remember { mutableStateOf("") }

    val isLoggingIn by viewModel.isLoggingIn.collectAsState()
    val loginError by viewModel.loginError.collectAsState()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.Center
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth(0.9f)
                .padding(16.dp),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
        ) {
            Column(
                modifier = Modifier
                    .padding(24.dp)
                    .fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Header Icon / Branding
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = CircleShape,
                    modifier = Modifier.size(72.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.ReceiptLong,
                            contentDescription = "App Icon",
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(36.dp)
                        )
                    }
                }

                Text(
                    text = "Gestión de Gastos",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Text(
                    text = "Accede con tus credenciales de comercial\n(Por defecto: admin / admin)",
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                )

                Spacer(modifier = Modifier.height(8.dp))

                OutlinedTextField(
                    value = usuario,
                    onValueChange = { usuario = it },
                    label = { Text("Usuario") },
                    leadingIcon = { Icon(Icons.Default.Person, contentDescription = "User Icon") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("username_input")
                )

                OutlinedTextField(
                    value = clave,
                    onValueChange = { clave = it },
                    label = { Text("Contraseña") },
                    leadingIcon = { Icon(Icons.Default.Lock, contentDescription = "Password Icon") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("password_input")
                )

                if (loginError != null) {
                    Text(
                        text = loginError ?: "",
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center
                    )
                }

                Button(
                    onClick = {
                        viewModel.login(usuario.trim(), clave) { success ->
                            if (success) {
                                Toast.makeText(context, "Sesión Iniciada", Toast.LENGTH_SHORT).show()
                            }
                        }
                    },
                    enabled = usuario.isNotEmpty() && clave.isNotEmpty() && !isLoggingIn,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("login_button")
                ) {
                    if (isLoggingIn) {
                        CircularProgressIndicator(
                            color = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(24.dp)
                        )
                    } else {
                        Text("Iniciar Sesión", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

// ----------------------------------------------------
// MAIN LAYOUT (TABS & BOTTOM NAVIGATION)
// ----------------------------------------------------
@Composable
fun AppLayout(viewModel: GastoViewModel, user: ComercialEntity) {
    var selectedTab by remember { mutableStateOf(0) }

    // Admin-specific tabs config
    val tabs = if (user.admin) {
        listOf("Gastos", "Historial", "Proyectos", "Comerciales", "Ajustes")
    } else {
        listOf("Gastos", "Historial")
    }

    Scaffold(
        topBar = {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 0.dp,
                modifier = Modifier.statusBarsPadding()
            ) {
                Column {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            // Avatar initials circle matching Vibrant Palette (bg-[#D1E4FF] flex items-center justify-center text-[#001D36])
                            val initials = if (user.nombre.isNotBlank()) {
                                user.nombre.split(" ")
                                    .filter { it.isNotBlank() }
                                    .take(2)
                                    .joinToString("") { it.take(1).uppercase() }
                            } else {
                                "AD"
                            }
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primaryContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = initials,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                            Column {
                                Text(
                                    text = "Gestión de Gastos",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = if (user.admin) "Sesión: Admin" else "Sesión: ${user.nombre}",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        IconButton(
                            onClick = { viewModel.logout() },
                            modifier = Modifier
                                .size(40.dp)
                                .testTag("logout_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ExitToApp,
                                contentDescription = "Cerrar sesión",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                }
            }
        },
        bottomBar = {
            Column {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surface,
                    tonalElevation = 0.dp,
                    modifier = Modifier.navigationBarsPadding()
                ) {
                    tabs.forEachIndexed { index, title ->
                        val icon = when (title) {
                            "Gastos" -> Icons.Default.AddCard
                            "Historial" -> Icons.Default.History
                            "Proyectos" -> Icons.Default.Assignment
                            "Comerciales" -> Icons.Default.Group
                            else -> Icons.Default.Settings
                        }
                        NavigationBarItem(
                            selected = selectedTab == index,
                            onClick = { selectedTab = index },
                            icon = { Icon(icon, contentDescription = title) },
                            label = { Text(title) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                selectedTextColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                            ),
                            modifier = Modifier.testTag("tab_$title")
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (tabs[selectedTab]) {
                "Gastos" -> GastoScreen(viewModel = viewModel, user = user)
                "Historial" -> HistorialScreen(viewModel = viewModel, user = user)
                "Proyectos" -> ProyectosTiposScreen(viewModel = viewModel)
                "Comerciales" -> ComercialesScreen(viewModel = viewModel)
                "Ajustes" -> AdminSettingsScreen(viewModel = viewModel)
            }
        }
    }
}

// ----------------------------------------------------
// 2. PANTALLA GESTIÓN DE GASTOS
// ----------------------------------------------------
@Composable
fun GastoScreen(viewModel: GastoViewModel, user: ComercialEntity) {
    val context = LocalContext.current
    val proyectos by viewModel.proyectos.collectAsState()
    val tiposGasto by viewModel.tiposGasto.collectAsState()
    val gastos by viewModel.gastos.collectAsState()
    val isOcrLoading by viewModel.isOcrLoading.collectAsState()

    // Form fields
    var selectedProyecto by remember { mutableStateOf("") }
    var selectedTipoGasto by remember { mutableStateOf("") }
    var fecha by remember { mutableStateOf("") }
    var acreedor by remember { mutableStateOf("") }
    var importe by remember { mutableStateOf("") }
    var observaciones by remember { mutableStateOf("") }
    var imagenTicket by remember { mutableStateOf("") }

    // Dropdown States
    var projExpanded by remember { mutableStateOf(false) }
    var tipoExpanded by remember { mutableStateOf(false) }

    // Edit Mode State
    var editingGasto by remember { mutableStateOf<GastoEntity?>(null) }

    // Image Picker
    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let {
            imagenTicket = it.toString()
            // Automate Gemini API OCR extract directly on upload/pick!
            viewModel.analyzeTicket(context, it.toString()) { result ->
                fecha = result.fecha
                acreedor = result.acreedor
                if (result.tipoGasto.isNotEmpty()) {
                    selectedTipoGasto = result.tipoGasto
                }
                importe = result.importe.toString()
                observaciones = result.observaciones
                Toast.makeText(context, "¡Información del ticket leída con éxito!", Toast.LENGTH_SHORT).show()
            }
        }
    }

    // Function to clear form
    fun clearForm() {
        selectedProyecto = ""
        selectedTipoGasto = ""
        fecha = ""
        acreedor = ""
        importe = ""
        observaciones = ""
        imagenTicket = ""
        editingGasto = null
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Section A: Gasto Register/Edit Form
        item {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Text(
                        text = if (editingGasto == null) "Registrar Gasto" else "Modificar Gasto",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )

                    // Ticket Image Selector Card styled to exactly match the Vibrant Palette HTML theme
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { imagePickerLauncher.launch("image/*") }
                            .testTag("scan_ticket_card"),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                        shape = RoundedCornerShape(24.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxWidth().padding(24.dp)) {
                            if (imagenTicket.isNotEmpty()) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                                ) {
                                    AsyncImage(
                                        model = Uri.parse(imagenTicket),
                                        contentDescription = "Ticket",
                                        modifier = Modifier
                                            .size(72.dp)
                                            .clip(RoundedCornerShape(16.dp)),
                                        contentScale = ContentScale.Crop
                                    )
                                    Column(
                                        verticalArrangement = Arrangement.spacedBy(4.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text(
                                            "Ticket cargado",
                                            fontWeight = FontWeight.Bold,
                                            style = MaterialTheme.typography.bodyLarge,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer
                                        )
                                        Text(
                                            "Haz clic para cambiar de ticket",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f)
                                        )
                                    }
                                }
                            } else {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    // Circular/rounded container for the icon matching the HTML (bg-[#0061A4] text-white shadow-lg)
                                    Box(
                                        modifier = Modifier
                                            .size(56.dp)
                                            .clip(RoundedCornerShape(16.dp))
                                            .background(MaterialTheme.colorScheme.primary),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.QrCodeScanner,
                                            contentDescription = "Scan Icon",
                                            tint = MaterialTheme.colorScheme.onPrimary,
                                            modifier = Modifier.size(28.dp)
                                        )
                                    }
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            "Escanear Ticket",
                                            fontWeight = FontWeight.Bold,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer
                                        )
                                        Text(
                                            "Sube la imagen y el sistema reconocerá los datos automáticamente",
                                            style = MaterialTheme.typography.bodySmall,
                                            textAlign = TextAlign.Center,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f),
                                            modifier = Modifier.padding(horizontal = 8.dp)
                                        )
                                    }
                                }
                            }

                            if (isOcrLoading) {
                                Box(
                                    modifier = Modifier
                                        .matchParentSize()
                                        .background(Color.Black.copy(alpha = 0.4f))
                                        .clip(RoundedCornerShape(24.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        CircularProgressIndicator(color = Color.White)
                                        Text(
                                            "Gemini AI leyendo ticket...",
                                            color = Color.White,
                                            fontWeight = FontWeight.Bold,
                                            style = MaterialTheme.typography.bodyMedium
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Proyecto Selector Dropdown
                    Box(modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = selectedProyecto,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Selecciona Proyecto *") },
                            trailingIcon = {
                                IconButton(onClick = { projExpanded = true }) {
                                    Icon(Icons.Default.ArrowDropDown, contentDescription = "Dropdown")
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                        DropdownMenu(
                            expanded = projExpanded,
                            onDismissRequest = { projExpanded = false },
                            modifier = Modifier.fillMaxWidth(0.85f)
                        ) {
                            proyectos.forEach { p ->
                                DropdownMenuItem(
                                    text = { Text(p.nombre) },
                                    onClick = {
                                        selectedProyecto = p.nombre
                                        projExpanded = false
                                    }
                                )
                            }
                            if (proyectos.isEmpty()) {
                                DropdownMenuItem(
                                    text = { Text("Sin proyectos. Ve a pestaña Proyectos.") },
                                    onClick = { projExpanded = false }
                                )
                            }
                        }
                    }

                    // Tipo de Gasto Dropdown
                    Box(modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = selectedTipoGasto,
                            onValueChange = { selectedTipoGasto = it },
                            label = { Text("Tipo de Gasto *") },
                            trailingIcon = {
                                IconButton(onClick = { tipoExpanded = true }) {
                                    Icon(Icons.Default.ArrowDropDown, contentDescription = "Dropdown")
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                        DropdownMenu(
                            expanded = tipoExpanded,
                            onDismissRequest = { tipoExpanded = false },
                            modifier = Modifier.fillMaxWidth(0.85f)
                        ) {
                            tiposGasto.forEach { t ->
                                DropdownMenuItem(
                                    text = { Text(t.nombre) },
                                    onClick = {
                                        selectedTipoGasto = t.nombre
                                        tipoExpanded = false
                                    }
                                )
                            }
                        }
                    }

                    // Fecha & Acreedor
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        OutlinedTextField(
                            value = fecha,
                            onValueChange = { fecha = it },
                            label = { Text("Fecha (AAAA-MM-DD) *") },
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = acreedor,
                            onValueChange = { acreedor = it },
                            label = { Text("Acreedor *") },
                            modifier = Modifier.weight(1f)
                        )
                    }

                    // Importe & Observaciones
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        OutlinedTextField(
                            value = importe,
                            onValueChange = { importe = it },
                            label = { Text("Importe (€) *") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = observaciones,
                            onValueChange = { observaciones = it },
                            label = { Text("Observaciones") },
                            modifier = Modifier.weight(1.5f)
                        )
                    }

                    // Actions Row (Save, Cancel, Clear)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (editingGasto != null) {
                            OutlinedButton(
                                onClick = { clearForm() },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Cancelar")
                            }
                        }
                        Button(
                            onClick = {
                                val dImporte = importe.toDoubleOrNull() ?: 0.0
                                if (selectedProyecto.isEmpty() || selectedTipoGasto.isEmpty() || fecha.isEmpty() || acreedor.isEmpty() || dImporte <= 0) {
                                    Toast.makeText(context, "Por favor rellena todos los campos obligatorios (*)", Toast.LENGTH_LONG).show()
                                    return@Button
                                }

                                val gasto = GastoEntity(
                                    id = editingGasto?.id ?: 0,
                                    proyecto = selectedProyecto,
                                    imagenTicket = imagenTicket,
                                    fecha = fecha,
                                    acreedor = acreedor,
                                    comercial = user.nombre, // Registered by logged-in commercial
                                    tipoGasto = selectedTipoGasto,
                                    importe = dImporte,
                                    observaciones = observaciones
                                )
                                viewModel.saveGasto(gasto)
                                clearForm()
                                Toast.makeText(context, "Gasto guardado correctamente", Toast.LENGTH_SHORT).show()
                            },
                            modifier = Modifier.weight(1.5f),
                            enabled = !isOcrLoading
                        ) {
                            Icon(Icons.Default.Check, contentDescription = "Save")
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(if (editingGasto == null) "Guardar Gasto" else "Confirmar Modificación")
                        }
                    }
                }
            }
        }

        // Section B: List of Expenses (Only logged-in user if non-admin)
        val userGastos = if (user.admin) {
            gastos
        } else {
            gastos.filter { it.comercial.equals(user.nombre, ignoreCase = true) }
        }

        // Section B.1: Budget Progress Card for the Selected Project (Matches Vibrant Palette Design HTML)
        val activeProj = proyectos.firstOrNull { it.nombre.equals(selectedProyecto, ignoreCase = true) }
        if (activeProj != null) {
            val totalSpentOnProj = gastos.filter { it.proyecto.equals(activeProj.nombre, ignoreCase = true) }.sumOf { it.importe }
            val budget = activeProj.presupuesto
            val progressPercent = if (budget > 0) ((totalSpentOnProj / budget) * 100).toInt().coerceIn(0, 100) else 0

            item {
                Card(
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                        .testTag("budget_progress_card")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "PRESUPUESTO ${activeProj.nombre.uppercase()}",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Row(verticalAlignment = Alignment.Bottom) {
                                Text(
                                    text = "${String.format("%.2f", totalSpentOnProj)} €",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "/ ${String.format("%.0f", budget)} €",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        // Circular budget status indicator matching Vibrant Palette
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.size(48.dp)
                        ) {
                            CircularProgressIndicator(
                                progress = { progressPercent / 100f },
                                color = MaterialTheme.colorScheme.primary,
                                trackColor = MaterialTheme.colorScheme.primaryContainer,
                                strokeWidth = 4.dp,
                                modifier = Modifier.fillMaxSize()
                            )
                            Text(
                                text = "$progressPercent%",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }

        item {
            Text(
                text = if (user.admin) "Todos los Gastos Registrados" else "Mis Gastos Registrados",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(top = 8.dp)
            )
        }

        if (userGastos.isEmpty()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            Icons.Default.Receipt,
                            contentDescription = "Empty",
                            modifier = Modifier.size(48.dp),
                            tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                        )
                        Text(
                            "No hay gastos registrados",
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        } else {
            items(userGastos, key = { g -> g.id }) { g ->
                // Custom helper to decide category emoji
                val categoryEmoji = when {
                    g.tipoGasto.contains("comida", ignoreCase = true) || g.tipoGasto.contains("rest", ignoreCase = true) -> "🍔"
                    g.tipoGasto.contains("viaje", ignoreCase = true) || g.tipoGasto.contains("gasol", ignoreCase = true) || g.tipoGasto.contains("transp", ignoreCase = true) -> "🚗"
                    g.tipoGasto.contains("manten", ignoreCase = true) || g.tipoGasto.contains("hardw", ignoreCase = true) -> "🛠️"
                    g.tipoGasto.contains("hotel", ignoreCase = true) || g.tipoGasto.contains("aloj", ignoreCase = true) -> "🏨"
                    g.tipoGasto.contains("peaje", ignoreCase = true) -> "🛣️"
                    else -> "📄"
                }

                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("gasto_item_card_${g.id}"),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Category Badge Emoji Box (w-10 h-10 rounded-xl bg-[#F0F0F3] flex items-center justify-center text-xl)
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = categoryEmoji,
                                style = MaterialTheme.typography.titleMedium
                            )
                        }

                        // Detail Column
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = g.acreedor,
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                Text(
                                    text = "${String.format("%.2f", g.importe)} €",
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(start = 8.dp)
                                )
                            }

                            Spacer(modifier = Modifier.height(2.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${g.fecha} • ${g.proyecto}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = g.tipoGasto.uppercase(),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            if (g.observaciones.isNotEmpty()) {
                                Text(
                                    text = g.observaciones,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(top = 2.dp)
                                )
                            }

                            if (user.admin) {
                                Text(
                                    text = "Registrado por: ${g.comercial}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(top = 2.dp)
                                )
                            }
                        }

                        // Actions (Edit, Delete)
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(
                                onClick = {
                                    editingGasto = g
                                    selectedProyecto = g.proyecto
                                    selectedTipoGasto = g.tipoGasto
                                    fecha = g.fecha
                                    acreedor = g.acreedor
                                    importe = g.importe.toString()
                                    observaciones = g.observaciones
                                    imagenTicket = g.imagenTicket
                                },
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Edit,
                                    contentDescription = "Editar",
                                    tint = Color.Gray,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            IconButton(
                                onClick = {
                                    viewModel.deleteGasto(g)
                                    Toast.makeText(context, "Gasto eliminado", Toast.LENGTH_SHORT).show()
                                },
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Delete,
                                    contentDescription = "Eliminar",
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

// ----------------------------------------------------
// 3. PANTALLA HISTORIAL DE GASTOS
// ----------------------------------------------------
@Composable
fun HistorialScreen(viewModel: GastoViewModel, user: ComercialEntity) {
    val context = LocalContext.current
    val gastos by viewModel.gastos.collectAsState()
    val comerciales by viewModel.comerciales.collectAsState()
    val tiposGasto by viewModel.tiposGasto.collectAsState()
    val proyectos by viewModel.proyectos.collectAsState()

    // Filter states
    var filterComercial by remember { mutableStateOf("Todos") }
    var filterTipoGasto by remember { mutableStateOf("Todos") }
    var filterProyecto by remember { mutableStateOf("Todos") }
    var filterAnio by remember { mutableStateOf("Todos") }
    var filterMes by remember { mutableStateOf("Todos") }

    // Dropdown Expanded states
    var comExpanded by remember { mutableStateOf(false) }
    var tipExpanded by remember { mutableStateOf(false) }
    var proExpanded by remember { mutableStateOf(false) }
    var anioExpanded by remember { mutableStateOf(false) }
    var mesExpanded by remember { mutableStateOf(false) }

    // Selected image zoom state
    var selectedImageUriString by remember { mutableStateOf<String?>(null) }

    // Lock commercial to logged-in user if not admin
    LaunchedEffect(user) {
        if (!user.admin) {
            filterComercial = user.nombre
        }
    }

    // Process lists for filter options
    val availableYears = listOf("Todos", "2026", "2025", "2024")
    val availableMonths = listOf("Todos", "01", "02", "03", "04", "05", "06", "07", "08", "09", "10", "11", "12")

    // Filter logic
    val filteredGastos = gastos.filter { g ->
        val matchComercial = if (user.admin) {
            filterComercial == "Todos" || g.comercial.equals(filterComercial, ignoreCase = true)
        } else {
            g.comercial.equals(user.nombre, ignoreCase = true)
        }

        val matchTipo = filterTipoGasto == "Todos" || g.tipoGasto.equals(filterTipoGasto, ignoreCase = true)
        val matchProj = filterProyecto == "Todos" || g.proyecto.equals(filterProyecto, ignoreCase = true)

        val matchAnio = if (filterAnio == "Todos") {
            true
        } else {
            g.fecha.startsWith(filterAnio)
        }

        val matchMes = if (filterMes == "Todos") {
            true
        } else {
            // Match month - assuming date format is YYYY-MM-DD
            val parts = g.fecha.split("-")
            parts.size >= 2 && parts[1] == filterMes
        }

        matchComercial && matchTipo && matchProj && matchAnio && matchMes
    }

    val totalImporte = filteredGastos.sumOf { it.importe }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Filter Header / Expansion Panel
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "Filtros de Historial",
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    IconButton(onClick = {
                        filterComercial = if (user.admin) "Todos" else user.nombre
                        filterTipoGasto = "Todos"
                        filterProyecto = "Todos"
                        filterAnio = "Todos"
                        filterMes = "Todos"
                    }) {
                        Icon(Icons.Default.Refresh, contentDescription = "Resetear Filtros", tint = MaterialTheme.colorScheme.primary)
                    }
                }

                // Grid of 2-column or 3-column filters
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    // Commercial filter (Admin only)
                    if (user.admin) {
                        Box(modifier = Modifier.weight(1f)) {
                            OutlinedButton(
                                onClick = { comExpanded = true },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(filterComercial, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            DropdownMenu(
                                expanded = comExpanded,
                                onDismissRequest = { comExpanded = false }
                            ) {
                                DropdownMenuItem(text = { Text("Todos") }, onClick = { filterComercial = "Todos"; comExpanded = false })
                                comerciales.forEach { c ->
                                    DropdownMenuItem(text = { Text(c.nombre) }, onClick = { filterComercial = c.nombre; comExpanded = false })
                                }
                            }
                        }
                    }

                    // Tipo Gasto
                    Box(modifier = Modifier.weight(1f)) {
                        OutlinedButton(
                            onClick = { tipExpanded = true },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(filterTipoGasto, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        DropdownMenu(
                            expanded = tipExpanded,
                            onDismissRequest = { tipExpanded = false }
                        ) {
                            DropdownMenuItem(text = { Text("Todos") }, onClick = { filterTipoGasto = "Todos"; tipExpanded = false })
                            tiposGasto.forEach { t ->
                                DropdownMenuItem(text = { Text(t.nombre) }, onClick = { filterTipoGasto = t.nombre; tipExpanded = false })
                            }
                        }
                    }

                    // Proyecto
                    Box(modifier = Modifier.weight(1f)) {
                        OutlinedButton(
                            onClick = { proExpanded = true },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(filterProyecto, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        DropdownMenu(
                            expanded = proExpanded,
                            onDismissRequest = { proExpanded = false }
                        ) {
                            DropdownMenuItem(text = { Text("Todos") }, onClick = { filterProyecto = "Todos"; proExpanded = false })
                            proyectos.forEach { p ->
                                DropdownMenuItem(text = { Text(p.nombre) }, onClick = { filterProyecto = p.nombre; proExpanded = false })
                            }
                        }
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    // Año
                    Box(modifier = Modifier.weight(1f)) {
                        OutlinedButton(
                            onClick = { anioExpanded = true },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text("Año: $filterAnio")
                        }
                        DropdownMenu(
                            expanded = anioExpanded,
                            onDismissRequest = { anioExpanded = false }
                        ) {
                            availableYears.forEach { yr ->
                                DropdownMenuItem(text = { Text(yr) }, onClick = { filterAnio = yr; anioExpanded = false })
                            }
                        }
                    }

                    // Mes
                    Box(modifier = Modifier.weight(1f)) {
                        OutlinedButton(
                            onClick = { mesExpanded = true },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text("Mes: $filterMes")
                        }
                        DropdownMenu(
                            expanded = mesExpanded,
                            onDismissRequest = { mesExpanded = false }
                        ) {
                            availableMonths.forEach { m ->
                                DropdownMenuItem(text = { Text(m) }, onClick = { filterMes = m; mesExpanded = false })
                            }
                        }
                    }
                }
            }
        }

        // Summary Bar & Export Action
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    "Total Gastos Filtrados:",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                )
                Text(
                    "${String.format("%.2f", totalImporte)} €",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            Button(
                onClick = {
                    exportGastosToCsv(context, filteredGastos)
                },
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                modifier = Modifier.testTag("export_excel_button")
            ) {
                Icon(Icons.Default.FileDownload, contentDescription = "Excel")
                Spacer(modifier = Modifier.width(4.dp))
                Text("Exportar Excel (CSV)")
            }
        }

        // List of filtered expenses
        if (filteredGastos.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        Icons.Default.Receipt,
                        contentDescription = "Empty filter",
                        modifier = Modifier.size(64.dp),
                        tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)
                    )
                    Text(
                        "Ningún gasto coincide con los filtros",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(filteredGastos, key = { it.id }) { g ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Clickable Ticket Image
                            Box(
                                modifier = Modifier
                                    .size(64.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant)
                                    .clickable {
                                        if (g.imagenTicket.isNotEmpty()) {
                                            selectedImageUriString = g.imagenTicket
                                        } else {
                                            Toast
                                                .makeText(context, "No hay imagen adjunta para este ticket", Toast.LENGTH_SHORT)
                                                .show()
                                        }
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                if (g.imagenTicket.isNotEmpty()) {
                                    AsyncImage(
                                        model = Uri.parse(g.imagenTicket),
                                        contentDescription = "Click to View",
                                        modifier = Modifier.fillMaxSize(),
                                        contentScale = ContentScale.Crop
                                    )
                                    // Visual magnifying glass badge
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .background(Color.Black.copy(alpha = 0.2f)),
                                        contentAlignment = Alignment.BottomEnd
                                    ) {
                                        Icon(
                                            Icons.Default.ZoomIn,
                                            contentDescription = "Ver",
                                            tint = Color.White,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                } else {
                                    Icon(
                                        Icons.Default.Receipt,
                                        contentDescription = "Receipt",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            // Detail Info Column
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = g.acreedor,
                                        fontWeight = FontWeight.Bold,
                                        style = MaterialTheme.typography.bodyLarge,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = "${g.importe} €",
                                        fontWeight = FontWeight.Bold,
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.padding(start = 8.dp)
                                    )
                                }

                                Text(
                                    text = "Proyecto: ${g.proyecto} • Tipo: ${g.tipoGasto}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Comercial: ${g.comercial}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.secondary,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = g.fecha,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                                    )
                                }

                                if (g.observaciones.isNotEmpty()) {
                                    Text(
                                        text = g.observaciones,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f),
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.padding(top = 4.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Full-Screen Image Dialog Viewer
    selectedImageUriString?.let { uriStr ->
        Dialog(
            onDismissRequest = { selectedImageUriString = null },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Surface(
                modifier = Modifier.fillMaxSize(),
                color = Color.Black
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    AsyncImage(
                        model = Uri.parse(uriStr),
                        contentDescription = "Visualizador de Ticket",
                        modifier = Modifier
                            .fillMaxSize()
                            .align(Alignment.Center),
                        contentScale = ContentScale.Fit
                    )

                    // Close Overlay Button
                    IconButton(
                        onClick = { selectedImageUriString = null },
                        modifier = Modifier
                            .padding(24.dp)
                            .align(Alignment.TopEnd)
                            .background(Color.Black.copy(alpha = 0.6f), CircleShape)
                    ) {
                        Icon(Icons.Default.Close, contentDescription = "Cerrar", tint = Color.White)
                    }
                }
            }
        }
    }
}

// Share Excel (CSV) function helper
fun exportGastosToCsv(context: Context, list: List<GastoEntity>) {
    val csvContent = java.lang.StringBuilder()
    // Headers
    csvContent.append("ID;Proyecto;Fecha;Acreedor;Comercial;Tipo Gasto;Importe;Observaciones\n")
    list.forEach { g ->
        // Strip out semicolon or newline in strings to prevent broken parsing
        val cleanProj = g.proyecto.replace(";", " ").replace("\n", " ")
        val cleanAcree = g.acreedor.replace(";", " ").replace("\n", " ")
        val cleanComer = g.comercial.replace(";", " ").replace("\n", " ")
        val cleanTipo = g.tipoGasto.replace(";", " ").replace("\n", " ")
        val cleanObs = g.observaciones.replace(";", " ").replace("\n", " ")
        csvContent.append("${g.id};\"$cleanProj\";\"${g.fecha}\";\"$cleanAcree\";\"$cleanComer\";\"$cleanTipo\";${g.importe};\"$cleanObs\"\n")
    }

    try {
        val file = File(context.cacheDir, "Historial_Gastos_Excel.csv")
        file.writeText(csvContent.toString(), Charsets.UTF_8)

        val contentUri = androidx.core.content.FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )

        val intent = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
            type = "text/csv"
            putExtra(android.content.Intent.EXTRA_SUBJECT, "Exportación Historial de Gastos")
            putExtra(android.content.Intent.EXTRA_STREAM, contentUri)
            addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(android.content.Intent.createChooser(intent, "Exportar Gastos a Excel"))
    } catch (e: Exception) {
        Toast.makeText(context, "Error al generar archivo CSV: ${e.message}", Toast.LENGTH_SHORT).show()
    }
}

// ----------------------------------------------------
// 4. PANTALLA PROYECTOS Y TIPOS DE GASTOS (ADMIN ONLY)
// ----------------------------------------------------
@Composable
fun ProyectosTiposScreen(viewModel: GastoViewModel) {
    val context = LocalContext.current
    val proyectos by viewModel.proyectos.collectAsState()
    val tiposGasto by viewModel.tiposGasto.collectAsState()

    var activeSubTab by remember { mutableStateOf(0) } // 0 = Proyectos, 1 = Categorías

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Sub-tabs Selector
        TabRow(selectedTabIndex = activeSubTab) {
            Tab(selected = activeSubTab == 0, onClick = { activeSubTab = 0 }, text = { Text("Proyectos") })
            Tab(selected = activeSubTab == 1, onClick = { activeSubTab = 1 }, text = { Text("Tipos de Gasto") })
        }

        if (activeSubTab == 0) {
            // PROYECTOS CRUD
            var nombre by remember { mutableStateOf("") }
            var fechaComienzo by remember { mutableStateOf("") }
            var presupuesto by remember { mutableStateOf("") }
            var editingProj by remember { mutableStateOf<ProyectoEntity?>(null) }

            Card(
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        if (editingProj == null) "Nuevo Proyecto" else "Modificar Proyecto",
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    OutlinedTextField(
                        value = nombre,
                        onValueChange = { nombre = it },
                        label = { Text("Nombre del Proyecto *") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = fechaComienzo,
                            onValueChange = { fechaComienzo = it },
                            label = { Text("Comienzo (AAAA-MM-DD)") },
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = presupuesto,
                            onValueChange = { presupuesto = it },
                            label = { Text("Presupuesto (€)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (editingProj != null) {
                            OutlinedButton(onClick = {
                                nombre = ""
                                fechaComienzo = ""
                                presupuesto = ""
                                editingProj = null
                            }, modifier = Modifier.weight(1f)) {
                                Text("Cancelar")
                            }
                        }
                        Button(
                            onClick = {
                                val dPres = presupuesto.toDoubleOrNull() ?: 0.0
                                if (nombre.isEmpty()) {
                                    Toast.makeText(context, "Nombre del proyecto es obligatorio", Toast.LENGTH_SHORT).show()
                                    return@Button
                                }
                                val p = ProyectoEntity(
                                    id = editingProj?.id ?: 0,
                                    nombre = nombre,
                                    fechaComienzo = fechaComienzo,
                                    presupuesto = dPres
                                )
                                viewModel.saveProyecto(p)
                                nombre = ""
                                fechaComienzo = ""
                                presupuesto = ""
                                editingProj = null
                                Toast.makeText(context, "Proyecto guardado", Toast.LENGTH_SHORT).show()
                            },
                            modifier = Modifier.weight(1.5f)
                        ) {
                            Text(if (editingProj == null) "Añadir Proyecto" else "Modificar")
                        }
                    }
                }
            }

            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                items(proyectos) { p ->
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(p.nombre, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyLarge)
                                Text(
                                    "Comienzo: ${p.fechaComienzo} • Presupuesto: ${p.presupuesto} €",
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                            Row {
                                IconButton(onClick = {
                                    editingProj = p
                                    nombre = p.nombre
                                    fechaComienzo = p.fechaComienzo
                                    presupuesto = p.presupuesto.toString()
                                }) {
                                    Icon(Icons.Default.Edit, contentDescription = "Editar")
                                }
                                IconButton(onClick = {
                                    viewModel.deleteProyecto(p)
                                }) {
                                    Icon(Icons.Default.Delete, contentDescription = "Eliminar", tint = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                }
            }
        } else {
            // TIPOS GASTOS CRUD
            var nombreCategoria by remember { mutableStateOf("") }
            var editingTipo by remember { mutableStateOf<TipoGastoEntity?>(null) }

            Card(
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        if (editingTipo == null) "Nueva Categoría de Gasto" else "Modificar Categoría",
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    OutlinedTextField(
                        value = nombreCategoria,
                        onValueChange = { nombreCategoria = it },
                        label = { Text("Nombre de la categoría *") },
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (editingTipo != null) {
                            OutlinedButton(onClick = {
                                nombreCategoria = ""
                                editingTipo = null
                            }, modifier = Modifier.weight(1f)) {
                                Text("Cancelar")
                            }
                        }
                        Button(
                            onClick = {
                                if (nombreCategoria.isEmpty()) return@Button
                                val t = TipoGastoEntity(id = editingTipo?.id ?: 0, nombre = nombreCategoria)
                                viewModel.saveTipoGasto(t)
                                nombreCategoria = ""
                                editingTipo = null
                                Toast.makeText(context, "Categoría guardada", Toast.LENGTH_SHORT).show()
                            },
                            modifier = Modifier.weight(1.5f)
                        ) {
                            Text(if (editingTipo == null) "Añadir Categoría" else "Modificar")
                        }
                    }
                }
            }

            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                items(tiposGasto) { t ->
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(t.nombre, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyLarge)
                            Row {
                                IconButton(onClick = {
                                    editingTipo = t
                                    nombreCategoria = t.nombre
                                }) {
                                    Icon(Icons.Default.Edit, contentDescription = "Editar")
                                }
                                IconButton(onClick = {
                                    viewModel.deleteTipoGasto(t)
                                }) {
                                    Icon(Icons.Default.Delete, contentDescription = "Eliminar", tint = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// ----------------------------------------------------
// 5. PANTALLA COMERCIALES (ADMIN ONLY)
// ----------------------------------------------------
@Composable
fun ComercialesScreen(viewModel: GastoViewModel) {
    val context = LocalContext.current
    val comerciales by viewModel.comerciales.collectAsState()

    var nombre by remember { mutableStateOf("") }
    var usuario by remember { mutableStateOf("") }
    var clave by remember { mutableStateOf("") }
    var admin by remember { mutableStateOf(false) }
    var email by remember { mutableStateOf("") }
    var telefono by remember { mutableStateOf("") }
    var avatar by remember { mutableStateOf("") }

    var editingComercial by remember { mutableStateOf<ComercialEntity?>(null) }

    val avatarPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let { avatar = it.toString() }
    }

    fun clearForm() {
        nombre = ""
        usuario = ""
        clave = ""
        admin = false
        email = ""
        telefono = ""
        avatar = ""
        editingComercial = null
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Card(
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        if (editingComercial == null) "Nuevo Comercial" else "Modificar Comercial",
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary
                    )

                    // Avatar Picker Circle
                    Box(
                        modifier = Modifier
                            .size(72.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                            .clickable { avatarPickerLauncher.launch("image/*") }
                            .align(Alignment.CenterHorizontally),
                        contentAlignment = Alignment.Center
                    ) {
                        if (avatar.isNotEmpty()) {
                            AsyncImage(
                                model = Uri.parse(avatar),
                                contentDescription = "Avatar",
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop
                            )
                        } else {
                            Icon(Icons.Default.AddAPhoto, contentDescription = "Añadir foto", tint = MaterialTheme.colorScheme.primary)
                        }
                    }
                    Text(
                        "Foto de perfil / Avatar (Haz clic para subir)",
                        style = MaterialTheme.typography.bodySmall,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = nombre,
                        onValueChange = { nombre = it },
                        label = { Text("Nombre Comercial *") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = usuario,
                            onValueChange = { usuario = it },
                            label = { Text("Usuario Acceso *") },
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = clave,
                            onValueChange = { clave = it },
                            label = { Text("Clave Acceso *") },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Checkbox(checked = admin, onCheckedChange = { admin = it })
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("¿Es Administrador?")
                    }
                    OutlinedTextField(
                        value = email,
                        onValueChange = { email = it },
                        label = { Text("Email (Opcional)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = telefono,
                        onValueChange = { telefono = it },
                        label = { Text("Teléfono (Opcional)") },
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (editingComercial != null) {
                            OutlinedButton(onClick = { clearForm() }, modifier = Modifier.weight(1f)) {
                                Text("Cancelar")
                            }
                        }
                        Button(
                            onClick = {
                                if (nombre.isEmpty() || usuario.isEmpty() || clave.isEmpty()) {
                                    Toast.makeText(context, "Por favor rellena todos los campos obligatorios", Toast.LENGTH_SHORT).show()
                                    return@Button
                                }
                                val c = ComercialEntity(
                                    id = editingComercial?.id ?: 0,
                                    nombre = nombre,
                                    usuario = usuario,
                                    clave = clave,
                                    admin = admin,
                                    email = email,
                                    telefono = telefono,
                                    avatar = avatar
                                )
                                viewModel.saveComercial(c)
                                clearForm()
                                Toast.makeText(context, "Comercial guardado", Toast.LENGTH_SHORT).show()
                            },
                            modifier = Modifier.weight(1.5f)
                        ) {
                            Text(if (editingComercial == null) "Registrar" else "Modificar")
                        }
                    }
                }
            }
        }

        item {
            Text("Comerciales Registrados", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
        }

        items(comerciales) { c ->
            Card(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceVariant),
                        contentAlignment = Alignment.Center
                    ) {
                        if (c.avatar.isNotEmpty()) {
                            AsyncImage(
                                model = Uri.parse(c.avatar),
                                contentDescription = "Avatar",
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop
                            )
                        } else {
                            Icon(Icons.Default.Person, contentDescription = "Default avatar")
                        }
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(c.nombre, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyLarge)
                        Text("Usuario: ${c.usuario} • Rol: ${if (c.admin) "Admin" else "Comercial"}", style = MaterialTheme.typography.bodyMedium)
                        if (c.email.isNotEmpty()) {
                            Text("Email: ${c.email}", style = MaterialTheme.typography.bodySmall)
                        }
                        if (c.telefono.isNotEmpty()) {
                            Text("Tel: ${c.telefono}", style = MaterialTheme.typography.bodySmall)
                        }
                    }

                    Row {
                        IconButton(onClick = {
                            editingComercial = c
                            nombre = c.nombre
                            usuario = c.usuario
                            clave = c.clave
                            admin = c.admin
                            email = c.email
                            telefono = c.telefono
                            avatar = c.avatar
                        }) {
                            Icon(Icons.Default.Edit, contentDescription = "Editar")
                        }
                        IconButton(onClick = {
                            if (c.usuario == "admin") {
                                Toast.makeText(context, "No se puede eliminar la cuenta principal admin", Toast.LENGTH_SHORT).show()
                            } else {
                                viewModel.deleteComercial(c)
                            }
                        }) {
                            Icon(Icons.Default.Delete, contentDescription = "Eliminar", tint = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
        }
    }
}

// ----------------------------------------------------
// 6. PANTALLA AJUSTES & CONEXIÓN SUPABASE
// ----------------------------------------------------
@Composable
fun AdminSettingsScreen(viewModel: GastoViewModel) {
    val context = LocalContext.current
    var url by remember { mutableStateOf(SupabaseClient.getUrl(context)) }
    var key by remember { mutableStateOf(SupabaseClient.getKey(context)) }

    val isSyncing by viewModel.isSyncing.collectAsState()
    val syncResult by viewModel.syncResult.collectAsState()

    var testStatusMsg by remember { mutableStateOf("") }
    var testSuccess by remember { mutableStateOf<Boolean?>(null) }

    val postgresSqlCode = """
-- EJECUTA ESTO EN EL EDITOR DE SQL DE SUPABASE:

-- 1. Tabla de Comerciales
create table if not exists comerciales (
  id integer primary key,
  nombre text not null,
  usuario text not null unique,
  clave text not null,
  admin boolean not null default false,
  email text,
  telefono text,
  avatar text
);

-- 2. Tabla de Proyectos
create table if not exists proyectos (
  id integer primary key,
  nombre text not null,
  fecha_comienzo text not null,
  presupuesto double precision not null
);

-- 3. Tabla de Tipos de Gasto
create table if not exists tipos_gasto (
  id integer primary key,
  nombre text not null
);

-- 4. Tabla de Gastos
create table if not exists gastos (
  id integer primary key,
  proyecto text not null,
  imagen_ticket text,
  fecha text not null,
  acreedor text not null,
  comercial text not null,
  tipo_gasto text not null,
  importe double precision not null,
  observaciones text
);
    """.trimIndent()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Card(
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        "Configurar Conexión Directa a Supabase",
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary
                    )

                    Text(
                        "Ingresa las credenciales de tu proyecto de Supabase para poder sincronizar todos los datos bidireccionalmente directamente desde la aplicación.",
                        style = MaterialTheme.typography.bodyMedium
                    )

                    OutlinedTextField(
                        value = url,
                        onValueChange = { url = it },
                        label = { Text("Supabase URL") },
                        placeholder = { Text("https://your-project.supabase.co") },
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = key,
                        onValueChange = { key = it },
                        label = { Text("Supabase Anon Key") },
                        placeholder = { Text("eyJhbGciOiJIUzI1NiIsInR5cCI...") },
                        modifier = Modifier.fillMaxWidth()
                    )

                    // Test connection row
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Button(
                            onClick = {
                                testStatusMsg = "Probando conexión..."
                                testSuccess = null
                                SupabaseClient.testConnection(context, url, key) { success, msg ->
                                    testSuccess = success
                                    testStatusMsg = msg
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Probar Conexión")
                        }

                        Button(
                            onClick = {
                                SupabaseClient.saveConfig(context, url, key)
                                Toast.makeText(context, "Configuración guardada", Toast.LENGTH_SHORT).show()
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Guardar Cambios")
                        }
                    }

                    if (testStatusMsg.isNotEmpty()) {
                        Text(
                            text = testStatusMsg,
                            color = if (testSuccess == true) Color(0xFF2E7D32) else MaterialTheme.colorScheme.error,
                            fontWeight = FontWeight.SemiBold,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                }
            }
        }

        // Cloud sync control panel
        item {
            Card(
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        "Panel de Sincronización",
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary
                    )

                    Text(
                        "Sube tus gastos y registros locales a la nube de Supabase, o descarga los registros remotos para sincronizar múltiples dispositivos.",
                        style = MaterialTheme.typography.bodyMedium
                    )

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Button(
                            onClick = { viewModel.syncUpload(context) },
                            enabled = !isSyncing,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.CloudUpload, contentDescription = "Subir")
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Subir a Supabase")
                        }

                        Button(
                            onClick = { viewModel.syncDownload(context) },
                            enabled = !isSyncing,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.CloudDownload, contentDescription = "Bajar")
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Bajar de Supabase")
                        }
                    }

                    if (isSyncing) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(24.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Sincronizando...", fontWeight = FontWeight.Bold)
                        }
                    }

                    syncResult?.let { result ->
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = result,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(onClick = { viewModel.clearSyncMessage() }) {
                                    Icon(
                                        Icons.Default.Close,
                                        contentDescription = "Limpiar",
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Schema instructions copy/paste
        item {
            Card(
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "Esquema de Base de Datos",
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.titleMedium
                        )
                        IconButton(onClick = {
                            val clipboardManager = context.getSystemService(Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                            val clipData = android.content.ClipData.newPlainText("Supabase SQL", postgresSqlCode)
                            clipboardManager.setPrimaryClip(clipData)
                            Toast.makeText(context, "¡Código SQL copiado al portapapeles!", Toast.LENGTH_SHORT).show()
                        }) {
                            Icon(Icons.Default.ContentCopy, contentDescription = "Copiar SQL")
                        }
                    }

                    Text(
                        "Copia y ejecuta este script en la consola de SQL de Supabase para crear las tablas necesarias antes de sincronizar:",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                    )

                    Surface(
                        color = Color(0xFF1E1E1E),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = postgresSqlCode,
                            color = Color(0xFFD4D4D4),
                            fontFamily = FontFamily.Monospace,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier
                                .padding(12.dp)
                                .fillMaxWidth(),
                            overflow = TextOverflow.Clip
                        )
                    }
                }
            }
        }
    }
}
