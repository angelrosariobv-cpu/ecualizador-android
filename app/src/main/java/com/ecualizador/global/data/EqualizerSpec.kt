package com.ecualizador.global.data

val FREQUENCIES_HZ = intArrayOf(60, 170, 310, 600, 1000, 3000, 6000, 12000, 14000, 16000)

val BAND_LABELS = listOf("60", "170", "310", "600", "1k", "3k", "6k", "12k", "14k", "16k")

val BAND_DESCRIPTIONS = listOf(
    "Graves profundos: bombo y subgraves. Sube para más potencia; baja para un sonido más limpio.",
    "Graves: cuerpo de bajos y bases. Sube para calidez; baja si el sonido se ve turbio.",
    "Medios graves: calidez de voces masculinas y cajas. Con exceso suena a caja de cartón.",
    "Medios bajos: cuerpo de instrumentos. Con exceso el sonido se vuelve nasal o apagado.",
    "Medios: presencia de voces y guitarras. Sube para claridad; baja para suavizar.",
    "Presencia: definición de voces y detalle. Con exceso puede cansar el oído.",
    "Medios agudos: brillo de consonantes y ataque de platillos.",
    "Agudos: aire, brillo y detalle de cuerdas y platillos.",
    "Agudos altos: chispa y aire sutil. Con exceso puede sonar sibilante.",
    "Ultra agudos: brillo y aire del ambiente. Muchos oídos apenas lo perciben."
)

val BAND_COUNT = FREQUENCIES_HZ.size
const val MIN_DB = -12
const val MAX_DB = 12
const val MAX_BOOST_DB = 12
