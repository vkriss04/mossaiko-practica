package com.mossaiko.productos.dto;

// Representa cada elemento dentro de "errores": { "campo": "...", "mensaje": "..." }
public record ErrorCampo(String campo, String mensaje) {
}