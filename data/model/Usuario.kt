package com.ivor.openstream.data.model

data class Usuario(
    val usuario: String = "",
    val senha: String = "",
    val validade: String = "",   // formato "yyyy-MM-dd"
    val ativo: Boolean = true
)
