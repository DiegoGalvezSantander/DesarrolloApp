package com.duoc.nomeacuerdo.repository

import com.duoc.nomeacuerdo.data.model.ResenaRemota
import com.duoc.nomeacuerdo.data.model.UsuarioRemoto
import com.duoc.nomeacuerdo.data.remote.MygosRetrofit

class MatchRepository {

    private var cacheUsuarios: List<UsuarioRemoto> = emptyList()
    private var cacheUsuariosMs: Long = 0L
    private val ttlUsuariosMs: Long = 10 * 60 * 1000L

    private suspend fun getUsuariosCache(): List<UsuarioRemoto> {
        val ahora = System.currentTimeMillis()
        if (cacheUsuarios.isNotEmpty() && (ahora - cacheUsuariosMs < ttlUsuariosMs)) {
            return cacheUsuarios
        }
        val usuarios = MygosRetrofit.api.getUsuarios()
        cacheUsuarios = usuarios
        cacheUsuariosMs = ahora
        return usuarios
    }

    suspend fun registrarMatch(resena: ResenaRemota) {
        MygosRetrofit.api.crearResena(resena)
    }

    suspend fun obtenerMatches(correo: String): List<ResenaRemota> {
        val todasLasResenas = MygosRetrofit.api.getTodasLasResenas(usuarioCorreo = correo)
        val correoLimpio = correo.trim().lowercase()
        return todasLasResenas.filter { it.usuario_correo.trim().lowercase() == correoLimpio }
    }

    suspend fun obtenerParticipantes(nombreEvento: String): List<UsuarioRemoto> {
        val todasLasResenas = MygosRetrofit.api.getTodasLasResenas(nombreEvento = nombreEvento)
        val eventoLimpio = nombreEvento.trim().lowercase()

        val resenasDelEvento = todasLasResenas.filter { it.nombre_evento.trim().lowercase() == eventoLimpio }
        val correosUnicos = resenasDelEvento.map { it.usuario_correo.trim().lowercase() }.distinct()

        if (correosUnicos.isEmpty()) return emptyList()

        val todosLosUsuarios = getUsuariosCache()
        return todosLosUsuarios.filter { it.correo.trim().lowercase() in correosUnicos }
    }

    suspend fun borrarMatch(id: Int) {
        MygosRetrofit.api.borrarResena(id)
    }
}