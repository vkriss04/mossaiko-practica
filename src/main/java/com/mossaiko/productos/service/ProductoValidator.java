package com.mossaiko.productos.service;

import java.util.List;

public class ProductoValidator {

    public boolean esCodigoValido(String codigo, String nombre) {
        return false;
    }

    public boolean esNombreValido(String nombre) {
        return false;
    }

    public boolean esStockValido(String stock) {
        return false;
    }

    public boolean esPrecioValido(String precio) {
        return false;
    }

    public boolean esRutValido(String rut) {
        return false;
    }

    public boolean esMailValido(String mail) {
        return false;
    }

    public List<String> validarCadena(String cadena) {
        return List.of("pendiente");
    }
}
