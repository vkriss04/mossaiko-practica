package com.mossaiko.productos.dto;

// Representa el JSON que llega en el POST: { "cadena": "codigo,nombre,..." }
public record ProductoRequest(String cadena) {
}