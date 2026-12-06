package com.duoc.nomeacuerdo.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.duoc.nomeacuerdo.data.model.ResenaRemota
import com.duoc.nomeacuerdo.data.model.UsuarioRemoto
import com.duoc.nomeacuerdo.repository.MatchRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

class MatchViewModel(private val repository: MatchRepository) : ViewModel() {

    private val _matches = MutableStateFlow<List<ResenaRemota>>(emptyList())
    val matches: StateFlow<List<ResenaRemota>> = _matches

    private val _participantes = MutableStateFlow<List<UsuarioRemoto>>(emptyList())
    val participantes: StateFlow<List<UsuarioRemoto>> = _participantes

    private var ultimoCorreoCargado: String? = null
    private var ultimaCargaMatchesMs: Long = 0L
    private val ttlMatchesMs: Long = 30_000L

    private var ultimoEventoCargado: String? = null
    private var ultimaCargaParticipantesMs: Long = 0L
    private val ttlParticipantesMs: Long = 60_000L

    fun cargarMatches(correo: String, forzarRecarga: Boolean = false) {
        val ahora = System.currentTimeMillis()
        val mismoCorreo = correo == ultimoCorreoCargado
        val cacheValido = mismoCorreo && (ahora - ultimaCargaMatchesMs < ttlMatchesMs)
        if (!forzarRecarga && cacheValido) return

        viewModelScope.launch {
            try {
                val lista = repository.obtenerMatches(correo)
                _matches.value = lista
                ultimoCorreoCargado = correo
                ultimaCargaMatchesMs = System.currentTimeMillis()
            } catch (e: Exception) {
                if (_matches.value.isEmpty()) _matches.value = emptyList()
            }
        }
    }

    fun cargarParticipantes(nombreEvento: String, forzarRecarga: Boolean = false) {
        val ahora = System.currentTimeMillis()
        val mismoEvento = nombreEvento == ultimoEventoCargado
        val cacheValido = mismoEvento && (ahora - ultimaCargaParticipantesMs < ttlParticipantesMs)
        if (!forzarRecarga && cacheValido) return

        if (!mismoEvento) _participantes.value = emptyList()
        ultimoEventoCargado = nombreEvento

        viewModelScope.launch {
            try {
                _participantes.value = repository.obtenerParticipantes(nombreEvento)
                ultimaCargaParticipantesMs = System.currentTimeMillis()
            } catch (e: Exception) {
                if (_participantes.value.isEmpty()) _participantes.value = emptyList()
            }
        }
    }

    fun agregarMatch(nombreEvento: String, hora: String, direccion: String, correo: String) {
        viewModelScope.launch {
            try {
                val nuevaResena = ResenaRemota(
                    nombre_evento = nombreEvento,
                    hora_evento = hora,
                    direccion_evento = direccion,
                    usuario_correo = correo
                )
                repository.registrarMatch(nuevaResena)
                cargarMatches(correo, true)
                cargarParticipantes(nombreEvento, true)
            } catch (e: Exception) {}
        }
    }

    fun borrarMatch(id: Int, correo: String, nombreEvento: String? = null) {
        viewModelScope.launch {
            try {
                repository.borrarMatch(id)
                cargarMatches(correo, true)
                if (nombreEvento != null) {
                    cargarParticipantes(nombreEvento, true)
                }
            } catch (e: Exception) {}
        }
    }
}