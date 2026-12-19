package com.mossaiko.productos.controller;

import com.mossaiko.productos.dto.ErrorCampo;
import com.mossaiko.productos.dto.ProductoRequest;
import com.mossaiko.productos.dto.ValidacionResponse;
import com.mossaiko.productos.service.ProductoValidator;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.List;

// @RestController indica que esta clase expone endpoints HTTP y retorna JSON.
// @RequestMapping define la ruta base: http://localhost:8080/api/productos
@RestController
@RequestMapping("/api/productos")
public class ProductoController {

    private final ProductoValidator validator;

    // Inyección de dependencias por constructor (Spring pasa el @Service
    // ProductoValidator).
    public ProductoController(ProductoValidator validator) {
        this.validator = validator;
    }

    // @PostMapping("/validar") completa la ruta: POST /api/productos/validar
    // @RequestBody convierte el JSON recibido en un objeto ProductoRequest.
    @PostMapping("/validar")
    public ResponseEntity<ValidacionResponse> validar(@RequestBody ProductoRequest request) {
        // Genera la marca de tiempo actual en formato ISO-8601 UTC (ej:
        // 2026-12-19T05:06:32Z)
        String timestamp = Instant.now().toString();

        // Ejecuta las 6 validaciones sobre la cadena recibida
        List<String[]> listaErrores = validator.validarCadena(request.cadena());

        // Si no hubo errores, responde HTTP 200 OK con valido=true
        if (listaErrores.isEmpty()) {
            return ResponseEntity.ok(new ValidacionResponse(
                    true,
                    "Producto validado correctamente",
                    null,
                    timestamp));
        }

        // Transforma cada String[]{campo, mensaje} en un objeto ErrorCampo para el JSON
        List<ErrorCampo> errores = listaErrores.stream()
                .map(e -> new ErrorCampo(e[0], e[1]))
                .toList();

        // Si hubo errores, responde HTTP 400 Bad Request con valido=false y la lista de
        // errores
        return ResponseEntity.badRequest().body(new ValidacionResponse(
                false,
                null,
                errores,
                timestamp));
    }
}