package com.duoc.nomeacuerdo.ui

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import coil.compose.AsyncImage
import com.duoc.nomeacuerdo.R
import com.duoc.nomeacuerdo.ui.theme.LocalCategoriaColors
import com.duoc.nomeacuerdo.utils.NotificacionHelper
import com.duoc.nomeacuerdo.viewmodel.AuthViewModel
import com.duoc.nomeacuerdo.viewmodel.EventoViewModel
import com.duoc.nomeacuerdo.viewmodel.MatchViewModel

@Composable
fun obtenerColorCategoriaDetalle(texto: String): Color {
    val categoriaColors = LocalCategoriaColors.current
    return when {
        texto.contains("deporte", ignoreCase = true) -> categoriaColors.deporte
        texto.contains("cine", ignoreCase = true) -> categoriaColors.cine
        texto.contains("concierto", ignoreCase = true) -> categoriaColors.concierto
        else -> MaterialTheme.colorScheme.primary
    }
}

@Composable
fun DetalleEventoScreen(
    navController: NavController,
    tituloEvento: String,
    matchViewModel: MatchViewModel,
    authViewModel: AuthViewModel,
    eventoViewModel: EventoViewModel = viewModel()
) {
    val context = LocalContext.current
    val listaEventos by eventoViewModel.eventos.collectAsState()
    val evento = listaEventos.find { it.titulo == tituloEvento }
    val usuario by authViewModel.usuarioLogueado.collectAsState()
    val participantes by matchViewModel.participantes.collectAsState()
    val isDark = isSystemInDarkTheme()

    var mostrarModal by remember { mutableStateOf(false) }
    var isPressed by remember { mutableStateOf(false) }
    var estaCargando by remember { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { }

    LaunchedEffect(tituloEvento) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) != PackageManager.PERMISSION_GRANTED
            ) {
                permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
        matchViewModel.cargarParticipantes(tituloEvento, true)
    }

    LaunchedEffect(tituloEvento, listaEventos) {
        if (listaEventos.isEmpty()) {
            eventoViewModel.cargarEventos(forzarRecarga = true)
        }
    }

    val scale by animateFloatAsState(
        targetValue = if (isPressed) 1.05f else 1f,
        animationSpec = tween(durationMillis = 200),
        label = "scaleAnimation"
    )

    if (evento == null) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                CircularProgressIndicator()
                Spacer(modifier = Modifier.height(12.dp))
                Text("Cargando evento…", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        return
    }

    val colorCategoria = obtenerColorCategoriaDetalle(tituloEvento)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        TextButton(
            onClick = { navController.popBackStack() },
            modifier = Modifier.align(Alignment.Start)
        ) {
            Text("< Volver a Eventos", color = colorCategoria, fontWeight = FontWeight.Bold)
        }

        Spacer(modifier = Modifier.height(8.dp))

        Card(
            modifier = Modifier
                .fillMaxWidth()
                .height(180.dp),
            shape = RoundedCornerShape(20.dp),
            elevation = CardDefaults.cardElevation(defaultElevation = 6.dp)
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                Image(
                    painter = painterResource(
                        id = obtenerImagenDetalle(evento.imagen, tituloEvento)
                    ),
                    contentDescription = tituloEvento,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(90.dp)
                        .align(Alignment.BottomCenter)
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Transparent, colorCategoria.copy(alpha = 0.9f))
                            )
                        )
                )
                Text(
                    text = tituloEvento,
                    color = Color.White,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(16.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(
                containerColor = if (isDark) {
                    MaterialTheme.colorScheme.surfaceVariant
                } else {
                    colorCategoria.copy(alpha = 0.08f)
                }
            )
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Schedule, contentDescription = null, tint = colorCategoria, modifier = Modifier.size(24.dp))
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(text = "Horario", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = colorCategoria)
                        Text(text = evento.hora, fontSize = 16.sp, color = MaterialTheme.colorScheme.onSurface)
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.LocationOn, contentDescription = null, tint = colorCategoria, modifier = Modifier.size(24.dp))
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(text = "Dirección", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = colorCategoria)
                        Text(text = evento.direccion, fontSize = 16.sp, color = MaterialTheme.colorScheme.onSurface)
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Row(verticalAlignment = Alignment.Top) {
                    Icon(Icons.Default.Info, contentDescription = null, tint = colorCategoria, modifier = Modifier.size(24.dp).padding(top = 2.dp))
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(text = "Descripción", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = colorCategoria)
                        Text(text = evento.descripcion, fontSize = 16.sp, color = MaterialTheme.colorScheme.onSurface)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        Text(
            text = "Participantes (${participantes.size})",
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            color = colorCategoria,
            modifier = Modifier.align(Alignment.Start)
        )
        Spacer(modifier = Modifier.height(12.dp))

        if (participantes.isEmpty()) {
            Text(
                text = "Sé el primero en hacer match en este evento.",
                fontSize = 14.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.align(Alignment.Start)
            )
        } else {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                items(participantes) { participante ->
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(
                            modifier = Modifier
                                .size(60.dp)
                                .clip(CircleShape)
                                .background(colorCategoria.copy(alpha = 0.15f)),
                            contentAlignment = Alignment.Center
                        ) {
                            val uriFoto = participante.foto_perfil_uri
                            if (!uriFoto.isNullOrBlank()) {
                                AsyncImage(
                                    model = uriFoto,
                                    contentDescription = participante.nombre_completo,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                Text(
                                    text = participante.nombre_completo.take(1).uppercase(),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 20.sp,
                                    color = colorCategoria
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))

                        Text(
                            text = participante.nombre_completo.split(" ")
                                .firstOrNull() ?: "User",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isDark) Color.White else Color.Black
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.weight(1f))

        Button(
            onClick = {
                val user = usuario
                if (user != null) {
                    if (!estaCargando) {
                        estaCargando = true
                        isPressed = true

                        // 1. Mostramos el modal de inmediato
                        mostrarModal = true

                        // 2. Guardamos en la base de datos (en segundo plano)
                        matchViewModel.agregarMatch(
                            tituloEvento,
                            evento.hora,
                            evento.direccion,
                            user.correo
                        )

                        // 3. Intentamos lanzar la notificación protegiéndola con try-catch
                        try {
                            NotificacionHelper.mostrarNotificacionMatch(context, tituloEvento)
                        } catch (e: Exception) {
                            // Si falla la notificación, no detenemos el flujo
                        }

                        estaCargando = false
                    }
                } else {
                    // Si el usuario es nulo, avisamos por qué no funciona
                    Toast.makeText(context, "Error: No has iniciado sesión", Toast.LENGTH_SHORT).show()
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .scale(scale),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = colorCategoria
            ),
            enabled = !estaCargando
        ) {
            if (estaCargando) {
                CircularProgressIndicator(
                    color = Color.White,
                    modifier = Modifier.size(24.dp)
                )
            } else {
                Text("Hacer Match", fontSize = 18.sp, fontWeight = FontWeight.Bold)
            }
        }
    }

    if (mostrarModal) {
        AlertDialog(
            onDismissRequest = {
                mostrarModal = false
                isPressed = false
            },
            title = { Text("¡Match Realizado!") },
            text = { Text("Te has registrado con éxito en el evento: $tituloEvento") },
            confirmButton = {
                Button(
                    onClick = {
                        mostrarModal = false
                        isPressed = false
                        navController.navigate("match") {
                            popUpTo("home") { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colorCategoria
                    )
                ) {
                    Text("Ir a mis Matches")
                }
            }
        )
    }
}

private fun obtenerImagenDetalle(nombre: String?, titulo: String): Int {
    val valor = (nombre ?: "").lowercase().trim()
    val tituloMin = titulo.lowercase().trim()
    return when {
        valor.contains("deporte") || tituloMin.contains("deporte") -> R.drawable.deporte
        valor.contains("cine") || tituloMin.contains("cine") -> R.drawable.cine
        valor.contains("concierto") || tituloMin.contains("concierto") -> R.drawable.concierto
        else -> R.drawable.logo_mygos
    }
}