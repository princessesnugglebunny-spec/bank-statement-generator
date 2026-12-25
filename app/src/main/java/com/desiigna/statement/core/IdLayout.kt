package com.desiigna.statement.core

/** Normalized (0..1) element positions/sizes for the ID card canvas. Null = use template default. */
data class IdElementPos(
    val x: Float = 0f,
    val y: Float = 0f,
    val w: Float = 0f,
    val h: Float = 0f,
)

/** Draggable layout blocks for the ID card. Coordinates are normalized to card width/height. */
data class IdLayout(
    val photo: IdElementPos = IdElementPos(0.05f, 0.28f, 0.24f, 0.52f),
    val details: IdElementPos = IdElementPos(0.33f, 0.30f, 0.62f, 0.55f),
    val qr: IdElementPos = IdElementPos(0.79f, 0.62f, 0.16f, 0.25f),
)
