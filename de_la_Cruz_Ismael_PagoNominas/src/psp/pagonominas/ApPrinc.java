package psp.pagonominas;

import java.io.BufferedWriter;
import java.io.File;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.util.Scanner;

/**
 * Aplicación principal del sistema de pago de nóminas.
 *
 * Solicita los datos al usuario y coordina la ejecución
 * de SubApProcFT y SubApGenFT como procesos independientes.
 *
 * Muestra el resultado final y controla los posibles errores.
 */
public class ApPrinc {

    public static void main(String[] args) {
        Scanner teclado = new Scanner(System.in);

        Process procesador = null;
        int codigoSalida = Constantes.CODIGO_CORRECTO;

        try {
            // Solicitamos los datos al usuario.
            System.out.println("SISTEMA DE PAGO DE NÓMINAS");

            System.out.print("Nombre del fichero de transferencias: ");
            String nombre = teclado.nextLine().trim();
            
            if (nombre.isEmpty()) {
                throw new IllegalArgumentException("El nombre del fichero no puede estar vacío.");
            }

            System.out.print("Ruta donde se guardará el fichero: ");
            String ruta = teclado.nextLine().trim();
            
            if (ruta.isEmpty()) {
                throw new IllegalArgumentException("La ruta no puede estar vacía.");
            }

            System.out.print("Número de transferencias: ");
            int numeroTransferencias = Integer.parseInt(teclado.nextLine());
            
            if (numeroTransferencias <= 0) {
                throw new IllegalArgumentException("El número de transferencias debe ser mayor que cero.");
            }

            System.out.print("Número de hilos: ");
            int numeroHilos = Integer.parseInt(teclado.nextLine());
            
            if (numeroHilos <= 0) {
                throw new IllegalArgumentException("El número de hilos debe ser mayor que cero.");
            }

            // Comprobamos que los datos sean correctos.
            if (nombre.isEmpty() || ruta.isEmpty() || numeroTransferencias <= 0 || numeroHilos <= 0) {
                throw new IllegalArgumentException("Los datos introducidos no son válidos.");
            }
            
            File carpeta = new File(ruta);

            if (!carpeta.exists() || !carpeta.isDirectory()) {
                throw new IllegalArgumentException("La ruta indicada no existe o no es una carpeta.");
            }
            
            File archivoTransferencias = new File(carpeta, nombre);
            
            boolean ficheroManual = archivoTransferencias.exists();
            
            // Obtenemos la ruta de Java y el classpath del proyecto.
            String java = System.getProperty("java.home") + File.separator + "bin" + File.separator + "java";

            if (System.getProperty("os.name").toLowerCase().contains("win")) {
                java += ".exe";
            }

            String classpath = System.getProperty("java.class.path");

            // Iniciamos primero el procesador.
            System.out.println("\nIniciando el procesador...");

            ProcessBuilder constructorProcesador = new ProcessBuilder(
                    java,
                    "-cp",
                    classpath,
                    SubApProcFT.class.getName(),
                    ruta,
                    nombre,
                    String.valueOf(numeroTransferencias),
                    String.valueOf(numeroHilos));

            constructorProcesador.directory(new File(System.getProperty("user.dir")));

            constructorProcesador.redirectOutput(ProcessBuilder.Redirect.INHERIT);

            constructorProcesador.redirectError(ProcessBuilder.Redirect.INHERIT);

            procesador = constructorProcesador.start();

            // Iniciamos después el generador.
            if (ficheroManual) {
                // Si el fichero ya existe, lo procesamos directamente.
                System.out.println("\nProcesando fichero manual...");

                int resultadoProcesamiento = procesador.waitFor();

                if (resultadoProcesamiento != 0) {
                    codigoSalida = Constantes.ERROR_PROCESAMIENTO;
                }

            } else {
                // Si el fichero no existe, iniciamos el generador.
                System.out.println("Iniciando el generador...");

                ProcessBuilder constructorGenerador = new ProcessBuilder(
                        java,
                        "-cp",
                        classpath,
                        SubApGenFT.class.getName());

                constructorGenerador.directory(new File(System.getProperty("user.dir")));
                constructorGenerador.redirectOutput(ProcessBuilder.Redirect.INHERIT);
                constructorGenerador.redirectError(ProcessBuilder.Redirect.INHERIT);

                Process generador = constructorGenerador.start();

                // Enviamos los datos al generador.
                try (BufferedWriter entrada = new BufferedWriter(
                        new OutputStreamWriter(
                                generador.getOutputStream(),
                                StandardCharsets.UTF_8))) {

                    entrada.write(ruta);
                    entrada.newLine();

                    entrada.write(nombre);
                    entrada.newLine();

                    entrada.write(String.valueOf(numeroTransferencias));
                    entrada.newLine();
                }

                int resultadoGeneracion = generador.waitFor();

                if (resultadoGeneracion != 0) {
                    System.out.println("\nLa generación ha fallado. Se detendrá el procesador.");

                    procesador.destroyForcibly();
                    procesador.waitFor();

                    codigoSalida = Constantes.ERROR_GENERACION;

                } else {
                    System.out.println("\nGeneración terminada. Esperando al procesamiento...");

                    int resultadoProcesamiento = procesador.waitFor();

                    if (resultadoProcesamiento != 0) {
                        codigoSalida = Constantes.ERROR_PROCESAMIENTO;
                    }
                }
            }

        } catch (NumberFormatException e) {
            System.err.println("Error: debes introducir números válidos.");

            codigoSalida = Constantes.ERROR_PROCESAMIENTO;

        } catch (Exception e) {
            System.err.println("Error en la aplicación principal: " + e.getMessage());

            codigoSalida = Constantes.ERROR_PROCESAMIENTO;

        } finally {
            // Si el procesador sigue activo, lo detenemos.
            if (procesador != null && procesador.isAlive()) {
                procesador.destroyForcibly();
            }

            teclado.close();
        }

        // Mostramos el resultado final.
        if (codigoSalida == Constantes.CODIGO_CORRECTO) {
            System.out.println("\nPROCESO COMPLETADO CORRECTAMENTE.");
        } else if (codigoSalida == Constantes.ERROR_GENERACION) {
            System.out.println("\nERROR: FALLO EN LA GENERACIÓN.");
        } else {
            System.out.println("\nERROR: FALLO EN EL PROCESAMIENTO.");
        }

        System.exit(codigoSalida);
    }
}
