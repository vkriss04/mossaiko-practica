package com.mossaiko.productos.service;

// Importaciones de JUnit 5 (framework de pruebas unitarias)
import org.junit.jupiter.api.BeforeEach; // Se ejecuta antes de cada test
import org.junit.jupiter.api.DisplayName; // Nombre legible en el reporte de pruebas
import org.junit.jupiter.api.Test; // Marca un método como prueba individual
import org.junit.jupiter.params.ParameterizedTest; // Permite correr un mismo test con varios datos
import org.junit.jupiter.params.provider.ValueSource; // Entrega la lista de valores al test parametrizado

// Importaciones estáticas para escribir assertTrue(...) y assertFalse(...) directo
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Pruebas unitarias para las 6 reglas de validación de MOSSAIKO.
 * Sigue el patrón Generar - Operar - Comprobar (Arrange - Act - Assert):
 * 1. Generar (Arrange): preparar los datos de entrada.
 * 2. Operar (Act): llamar al método que queremos probar.
 * 3. Comprobar (Assert): verificar que el resultado sea el esperado.
 */
class ProductoValidatorTest {

    // Clase bajo prueba (el "objeto" que vamos a testear en cada método)
    private ProductoValidator validator;

    /**
     * @BeforeEach se ejecuta automáticamente ANTES de cada @Test.
     *             Garantiza independencia (regla F.I.R.S.T.): cada prueba parte
     *             con una instancia nueva y limpia de ProductoValidator.
     */
    @BeforeEach
    void setUp() {
        validator = new ProductoValidator();
    }

    // =========================================================================
    // REGLA 1: Código de producto -> [InicialNombre][ddMMyyHHmm]
    // 1 letra mayúscula que coincide con la inicial del nombre + 10 dígitos.
    // Ejemplo del enunciado: "Jabón", 10/11/26 12:26 -> "J1011261226"
    // =========================================================================

    @Test
    @DisplayName("Regla 1 - Código válido coincide con inicial del nombre y timestamp")
    void codigoValidoDebeRetornarTrue() {
        // Generar (Arrange)
        String codigo = "J1011261226";
        String nombre = "Jabón";

        // Operar (Act)
        boolean resultado = validator.esCodigoValido(codigo, nombre);

        // Comprobar (Assert): esperamos que sea true
        assertTrue(resultado);
    }

    @ParameterizedTest // Ejecuta este test 1 vez por cada String en @ValueSource
    @ValueSource(strings = {
            "A1011261226", // Inicial no coincide con "Jabón"
            "j1011261226", // Inicial en minúscula
            "J101126122", // Faltan dígitos (9 en vez de 10)
            "J10112612267", // Sobran dígitos (11 en vez de 10)
            "J10112612AB", // Contiene letras en la parte numérica
            "" // Vacío
    })
    @DisplayName("Regla 1 - Códigos inválidos deben retornar false")
    void codigoInvalidoDebeRetornarFalse(String codigoInvalido) {
        assertFalse(validator.esCodigoValido(codigoInvalido, "Jabón"));
    }

    // =========================================================================
    // REGLA 2: Nombre de producto -> String de a lo más 30 letras
    // =========================================================================

    @Test
    @DisplayName("Regla 2 - Nombre válido de hasta 30 caracteres")
    void nombreValidoDebeRetornarTrue() {
        assertTrue(validator.esNombreValido("Jabón"));
    }

    @Test
    @DisplayName("Regla 2 - Caso borde: exactamente 30 caracteres debe ser válido")
    void nombreExactamente30CaracteresDebeRetornarTrue() {
        // Valor límite (boundary value): justo en el máximo permitido (30)
        String treintaLetras = "a".repeat(30);
        assertTrue(validator.esNombreValido(treintaLetras));
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "", // Vacío
            "   ", // Solo espacios
            "NombreDemasiadoLargoParaSerValidoX" // 32 caracteres (> 30)
    })
    @DisplayName("Regla 2 - Nombres vacíos o mayores a 30 caracteres deben retornar false")
    void nombreInvalidoDebeRetornarFalse(String nombreInvalido) {
        assertFalse(validator.esNombreValido(nombreInvalido));
    }

    // =========================================================================
    // REGLA 3: Stock -> Entero no negativo, sin letras ni símbolos
    // =========================================================================

    @ParameterizedTest
    @ValueSource(strings = { "0", "1", "150" }) // Caso borde 0 + positivos típicos
    @DisplayName("Regla 3 - Stock entero no negativo debe ser válido")
    void stockValidoDebeRetornarTrue(String stockValido) {
        assertTrue(validator.esStockValido(stockValido));
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "-1", // Negativo
            "10.5", // Decimal (no entero)
            "abc", // Letras
            "12a", // Alfanumérico
            "" // Vacío
    })
    @DisplayName("Regla 3 - Stock inválido debe retornar false")
    void stockInvalidoDebeRetornarFalse(String stockInvalido) {
        assertFalse(validator.esStockValido(stockInvalido));
    }

    // =========================================================================
    // REGLA 4: Precio -> Entero no negativo, sin letras ni símbolos
    // =========================================================================

    @ParameterizedTest
    @ValueSource(strings = { "0", "500", "19990" })
    @DisplayName("Regla 4 - Precio entero no negativo debe ser válido")
    void precioValidoDebeRetornarTrue(String precioValido) {
        assertTrue(validator.esPrecioValido(precioValido));
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "-100", // Negativo
            "99.9", // Decimal
            "caro", // Texto
            "$1000", // Símbolo de moneda
            "" // Vacío
    })
    @DisplayName("Regla 4 - Precio inválido debe retornar false")
    void precioInvalidoDebeRetornarFalse(String precioInvalido) {
        assertFalse(validator.esPrecioValido(precioInvalido));
    }

    // =========================================================================
    // REGLA 5: RUT proveedor -> Formato XX.XXX.XXX-X, DV módulo 11 válido
    // y debe existir en src/main/resources/proveedores.csv
    // =========================================================================

    @Test
    @DisplayName("Regla 5 - RUT válido y registrado en CSV debe retornar true")
    void rutValidoYRegistradoDebeRetornarTrue() {
        // 11.111.111-1 tiene DV correcto (módulo 11) y está en proveedores.csv
        assertTrue(validator.esRutValido("11.111.111-1"));
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "16.827.524-1", // DV incorrecto (su dígito verificador real es 2)
            "11111111-1", // Sin puntos (no cumple formato XX.XXX.XXX-X)
            "99.999.999-K", // No está registrado en proveedores.csv
            "" // Vacío
    })
    @DisplayName("Regla 5 - RUT con mal formato, DV malo o no registrado debe retornar false")
    void rutInvalidoDebeRetornarFalse(String rutInvalido) {
        assertFalse(validator.esRutValido(rutInvalido));
    }

    // =========================================================================
    // REGLA 6: Mail proveedor -> Formato correo válido y registrado en CSV
    // =========================================================================

    @Test
    @DisplayName("Regla 6 - Correo válido y registrado en CSV debe retornar true")
    void mailValidoYRegistradoDebeRetornarTrue() {
        // Está en proveedores.csv y tiene formato de correo válido
        assertTrue(validator.esMailValido("proveedor@copito.com"));
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "correo-sin-arroba.com", // Sin '@'
            "usuario@", // Sin dominio
            "noexiste@empresa.cl", // Formato válido, pero no está en proveedores.csv
            "" // Vacío
    })
    @DisplayName("Regla 6 - Correo con mal formato o no registrado debe retornar false")
    void mailInvalidoDebeRetornarFalse(String mailInvalido) {
        assertFalse(validator.esMailValido(mailInvalido));
    }
}
