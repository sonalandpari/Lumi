package com.example.lumi

data class Task(
    val id: Long,
    val title: String,
    val done: Boolean = false
)