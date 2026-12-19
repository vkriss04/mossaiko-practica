package com.mossaiko.productos.dto;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.util.List;

// NON_NULL hace que si un campo vale null no aparezca en el JSON final:
// - Cuando valido=true, se omite "errores"
// - Cuando valido=false, se omite "mensaje"
@JsonInclude(JsonInclude.Include.NON_NULL)
public record ValidacionResponse(
        boolean valido,
        String mensaje,
        List<ErrorCampo> errores,
        String timestamp) {
}