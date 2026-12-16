package com.cglabs.lifemusic.db.entities

/** 2.3.0 · Una escucha ya guardada en el teléfono, para armar el pulso del año. */
data class EscuchaDePulso(
    val instante: Long,
    val milis: Long,
    val cancionId: String,
    val titulo: String,
)
