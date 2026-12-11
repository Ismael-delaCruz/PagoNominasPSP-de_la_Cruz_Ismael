package psp.pagonominas;

import java.io.BufferedWriter;
import java.io.File;
import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Random;
import java.util.Scanner;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

/**
 * Aplicación encargada de generar el fichero de transferencias.
 *
 * Recibe por entrada estándar la ruta, el nombre del fichero
 * y el número de transferencias que debe generar.
 *
 * Genera un fichero con las cuentas e importes aleatorios
 * y devuelve un código de salida según el resultado.
 */
public class SubApGenFT {
	
	public static void main(String[] args) {
	    Scanner teclado = new Scanner(System.in);
	    Random aleatorio = new Random();
	
	    File archivoBloqueo = null;
	    boolean bloqueoCreado = false;
	    int codigoSalida = Constantes.CODIGO_CORRECTO;
	
	    try {
	        // Recogemos los datos enviados por el programa principal.
	        String ruta = teclado.nextLine();
	        String nombre = teclado.nextLine();
	        int numeroTransferencias = Integer.parseInt(teclado.nextLine());
	
	        if (numeroTransferencias <= 0) {
	            throw new IllegalArgumentException("El número de transferencias debe ser mayor que cero.");
	        }
	
	        // Esperamos entre 1 y 5 segundos.
	        int espera = aleatorio.nextInt(
	                Constantes.ESPERA_MAX_GENERACION
	                - Constantes.ESPERA_MIN_GENERACION + 1)
	                + Constantes.ESPERA_MIN_GENERACION;
	
	        Thread.sleep(espera);
	
	        // Comprobamos si se produce el error aleatorio del 30 %.
	        int numeroError = aleatorio.nextInt(100) + 1;
	
	        if (numeroError <= Constantes.PROBABILIDAD_ERROR) {
	            System.err.println("Error aleatorio durante la generación.");
	            codigoSalida = Constantes.ERROR_GENERACION_ALEATORIA;
	
	        } else {
	            File carpeta = new File(ruta);
	            File archivoTransferencias = new File(carpeta, nombre);
	
	            Configuracion configuracion = new Configuracion();
	
	            archivoBloqueo = new File(carpeta, configuracion.getFicheroBloqueo());
	
	            // Comprobamos que el fichero no exista.
	            if (archivoTransferencias.exists()) {
	                throw new IOException("El fichero de transferencias ya existe.");
	            }
	
	            // Creamos el archivo de bloqueo.
	            if (!archivoBloqueo.createNewFile()) {
	                throw new IOException("No se pudo crear el archivo de bloqueo.");
	            }
	
	            bloqueoCreado = true;
	
	            String delimitador = configuracion.getDelimitador();
	
	            try (BufferedWriter escritor = Files.newBufferedWriter(
	                    archivoTransferencias.toPath(), StandardCharsets.UTF_8)) {
	
	                for (int i = 0; i < numeroTransferencias; i++) {
	                    int primerDigito = aleatorio.nextInt(2) + 1;
	                    int restoCuenta = aleatorio.nextInt(90000000) + 10000000;
	
	                    String cuenta = primerDigito + String.valueOf(restoCuenta);
	
	                    double cantidad = Constantes.IMPORTE_MINIMO
	                            + aleatorio.nextDouble()
	                            * (Constantes.IMPORTE_MAXIMO
	                            - Constantes.IMPORTE_MINIMO);
	
	                    BigDecimal importe = BigDecimal.valueOf(cantidad).setScale(2, RoundingMode.HALF_UP);
	
	                    escritor.write(cuenta + delimitador + importe);
	                    escritor.newLine();
	
	                    Thread.sleep(Constantes.ESPERA_ENTRE_TRANSFERENCIAS);
	                }
	            }
	
	            System.out.println("Generación completada correctamente.");
	        }
	
	    } catch (Exception e) {
	        System.err.println("Error al generar las transferencias: " + e.getMessage());
	
	        codigoSalida = 2;
	
	    } finally {
	        // Eliminamos el bloqueo si lo hemos creado nosotros.
	        if (bloqueoCreado && archivoBloqueo.exists()) {
	            archivoBloqueo.delete();
	        }
	        teclado.close();
	    }
	
	    // Finalizamos después de ejecutar el bloque finally.
	    System.exit(codigoSalida);
	}

}
