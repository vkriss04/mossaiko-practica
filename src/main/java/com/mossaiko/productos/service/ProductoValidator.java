package com.mossaiko.productos.service;

import org.springframework.stereotype.Service;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;

// @Service le indica a Spring que esta clase contiene lógica de negocio
// y que debe crear/inyectar una instancia automáticamente cuando el controlador la necesite.
@Service
public class ProductoValidator {

    // Expresiones regulares (regex) compiladas una sola vez como constantes para no
    // recrearlas en cada llamada:

    // ^ = inicio del texto | [A-Z] = una letra mayúscula | \d{10} = exactamente 10
    // dígitos | $ = fin del texto
    private static final Pattern CODIGO_PATTERN = Pattern.compile("^[A-Z]\\d{10}$");

    // Solo letras (incluye tildes, ñ, ü) y espacios, entre 1 y 30 caracteres.
    private static final Pattern NOMBRE_PATTERN = Pattern.compile("^[a-zA-ZáéíóúÁÉÍÓÚñÑüÜ ]{1,30}$");

    // Solo dígitos (0-9), al menos uno. Rechaza signos '-', puntos decimales,
    // letras o vacíos.
    private static final Pattern ENTERO_NO_NEGATIVO_PATTERN = Pattern.compile("^\\d+$");

    // 1 o 2 dígitos, punto, 3 dígitos, punto, 3 dígitos, guion y dígito verificador
    // (0-9, k o K).
    private static final Pattern RUT_PATTERN = Pattern.compile("^\\d{1,2}\\.\\d{3}\\.\\d{3}-[\\dkK]$");

    // Formato básico de correo: usuario + @ + dominio + . + extensión de al menos 2
    // letras.
    private static final Pattern EMAIL_PATTERN = Pattern.compile("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$");

    // Usamos Set (conjunto) en vez de List porque buscar con contains() es O(1) y
    // evita duplicados.
    private final Set<String> rutsRegistrados = new HashSet<>();
    private final Set<String> mailsRegistrados = new HashSet<>();

    // Constructor: al instanciar el validador, carga el archivo proveedores.csv en
    // memoria.
    public ProductoValidator() {
        cargarProveedores();
    }

    private void cargarProveedores() {
        // getResourceAsStream busca el archivo dentro de src/main/resources (funciona
        // también dentro del .jar).
        // try-with-resources cierra automáticamente el flujo de lectura al terminar.
        try (InputStream is = getClass().getClassLoader().getResourceAsStream("proveedores.csv")) {
            if (is == null) {
                return;
            }
            // Leemos en UTF-8 para evitar problemas con tildes o caracteres especiales.
            try (BufferedReader reader = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8))) {
                String linea;
                // Leemos el archivo línea por línea hasta que readLine() retorne null (fin de
                // archivo).
                while ((linea = reader.readLine()) != null) {
                    String limpia = linea.trim(); // Quita espacios sobrantes al inicio y al final
                    if (limpia.isEmpty()) {
                        continue; // Salta líneas en blanco
                    }
                    // Cada línea del CSV tiene formato: RUT,MAIL
                    String[] partes = limpia.split(",");
                    if (partes.length >= 2) {
                        // Normalizamos: RUT en mayúscula (por si termina en 'k') y mail en minúscula
                        rutsRegistrados.add(partes[0].trim().toUpperCase());
                        mailsRegistrados.add(partes[1].trim().toLowerCase());
                    }
                }
            }
        } catch (IOException ignored) {
            // Si falla la lectura del archivo, los conjuntos quedan vacíos
            // y las validaciones contra el CSV retornarán false.
        }
    }

    // Regla 1: [Inicial en mayúscula del nombre][ddMMyyHHmm]
    public boolean esCodigoValido(String codigo, String nombre) {
        // Protección contra valores nulos o nombre vacío (evita NullPointerException y
        // StringIndexOutOfBounds)
        if (codigo == null || nombre == null || nombre.trim().isEmpty()) {
            return false;
        }
        // Verifica que el código cumpla exactamente 1 mayúscula + 10 dígitos
        if (!CODIGO_PATTERN.matcher(codigo).matches()) {
            return false;
        }
        // Compara la primera letra del código con la inicial del nombre en mayúscula
        char inicialNombre = Character.toUpperCase(nombre.trim().charAt(0));
        return codigo.charAt(0) == inicialNombre;
    }

    // Regla 2: Máximo 30 letras (permite espacios y tildes)
    public boolean esNombreValido(String nombre) {
        // Rechaza null o cadenas que solo tengan espacios en blanco
        if (nombre == null || nombre.trim().isEmpty()) {
            return false;
        }
        return NOMBRE_PATTERN.matcher(nombre).matches();
    }

    // Regla 3: Stock entero >= 0 (reutiliza el método auxiliar privado para no
    // duplicar código)
    public boolean esStockValido(String stock) {
        return esEnteroNoNegativo(stock);
    }

    // Regla 4: Precio entero >= 0
    public boolean esPrecioValido(String precio) {
        return esEnteroNoNegativo(precio);
    }

    // Método auxiliar compartido por stock y precio
    private boolean esEnteroNoNegativo(String valor) {
        // Primero revisamos que el texto crudo sea solo dígitos (rechaza "abc", "-5",
        // "12.5", "")
        if (valor == null || !ENTERO_NO_NEGATIVO_PATTERN.matcher(valor).matches()) {
            return false;
        }
        try {
            // Luego intentamos convertir a int para asegurarnos de que no desborde el
            // límite de Integer
            return Integer.parseInt(valor) >= 0;
        } catch (NumberFormatException e) {
            return false;
        }
    }

    // Regla 5: Formato XX.XXX.XXX-X, dígito verificador módulo 11 válido y
    // existente en proveedores.csv
    public boolean esRutValido(String rut) {
        if (rut == null || !RUT_PATTERN.matcher(rut).matches()) {
            return false;
        }
        // Separa cuerpo ("11.111.111") y dígito verificador ("1")
        String[] partes = rut.split("-");
        String cuerpo = partes[0].replace(".", ""); // Quita los puntos para poder operar con los dígitos
        char dvIngresado = Character.toUpperCase(partes[1].charAt(0));
        char dvCalculado = calcularDv(cuerpo);

        // Debe cumplir ambas cosas: DV correcto y existir en el CSV de proveedores
        return dvIngresado == dvCalculado && rutsRegistrados.contains(rut.toUpperCase());
    }

    // Algoritmo chileno de módulo 11 para calcular el dígito verificador de un RUT
    private char calcularDv(String cuerpo) {
        int suma = 0;
        int multiplicador = 2;

        // Se recorre el cuerpo de derecha a izquierda multiplicando por 2, 3, 4, 5, 6,
        // 7 y vuelve a 2
        for (int i = cuerpo.length() - 1; i >= 0; i--) {
            suma += Character.getNumericValue(cuerpo.charAt(i)) * multiplicador;
            multiplicador = (multiplicador == 7) ? 2 : multiplicador + 1;
        }

        int resto = 11 - (suma % 11);
        if (resto == 11) {
            return '0'; // Caso especial: 11 se reemplaza por '0'
        }
        if (resto == 10) {
            return 'K'; // Caso especial: 10 se reemplaza por 'K'
        }
        return Character.forDigit(resto, 10); // Convierte el número (1-9) a char ('1'-'9')
    }

    // Regla 6: Formato de correo válido y existente en proveedores.csv
    public boolean esMailValido(String mail) {
        if (mail == null || !EMAIL_PATTERN.matcher(mail).matches()) {
            return false;
        }
        return mailsRegistrados.contains(mail.trim().toLowerCase());
    }

    // Orquesta la validación de la cadena completa que llega desde el endpoint
    // REST.
    // Retorna una lista de arreglos {campo, mensaje}. Si vuelve vacía, el producto
    // es válido.
    public List<String[]> validarCadena(String cadena) {
        List<String[]> errores = new ArrayList<>();

        if (cadena == null || cadena.trim().isEmpty()) {
            errores.add(new String[] { "cadena", "La cadena no puede estar vacía" });
            return errores;
        }

        // El segundo parámetro -1 es clave: evita que Java descarte campos vacíos al
        // final
        // (por ejemplo, "J1011261226,Jabón,10,990,11.111.111-1," sigue teniendo 6
        // partes, con mail="").
        String[] partes = cadena.split(",", -1);
        if (partes.length != 6) {
            errores.add(new String[] { "cadena", "La cadena debe contener exactamente 6 campos separados por coma" });
            return errores;
        }

        // Extraemos cada campo en el orden que define el enunciado
        String codigo = partes[0].trim();
        String nombre = partes[1].trim();
        String stock = partes[2].trim();
        String precio = partes[3].trim();
        String rut = partes[4].trim();
        String mail = partes[5].trim();

        // Evaluamos las 6 reglas sin detenernos en la primera, para informar TODOS los
        // errores juntos
        if (!esCodigoValido(codigo, nombre)) {
            errores.add(new String[] { "codigo",
                    "Código inválido: debe iniciar con la inicial en mayúscula del nombre seguida de 10 dígitos (ddMMyyHHmm)" });
        }
        if (!esNombreValido(nombre)) {
            errores.add(new String[] { "nombre", "Nombre inválido: debe contener solo letras y máximo 30 caracteres" });
        }
        if (!esStockValido(stock)) {
            errores.add(new String[] { "stock", "Stock inválido: debe ser un número entero mayor o igual a 0" });
        }
        if (!esPrecioValido(precio)) {
            errores.add(new String[] { "precio", "Precio inválido: debe ser un número entero mayor o igual a 0" });
        }
        if (!esRutValido(rut)) {
            errores.add(new String[] { "rut_proveedor", "RUT inválido o no encontrado en el listado de proveedores" });
        }
        if (!esMailValido(mail)) {
            errores.add(new String[] { "mail_proveedor",
                    "Formato de correo no válido o no encontrado en el listado de proveedores" });
        }
        return errores;
    }
}