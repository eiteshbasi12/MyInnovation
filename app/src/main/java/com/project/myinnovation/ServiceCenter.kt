package com.project.myinnovation

data class ServiceCenter(
    val name: String,
    val address: String,
    val waitTime: String,
    val distance: String,
    val type: String,
    val openTime: String, // HH:mm format
    val closeTime: String  // HH:mm format
)
