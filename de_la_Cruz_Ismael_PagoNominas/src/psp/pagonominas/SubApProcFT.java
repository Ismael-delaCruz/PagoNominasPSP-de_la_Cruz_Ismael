package psp.pagonominas;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

/**
 * Aplicación encargada de procesar un fichero de transferencias.
 *
 * Recibe como argumentos la ruta, el nombre del fichero,
 * el número de transferencias y el número de hilos.
 *
 * Procesa las transferencias y genera tres archivos:
 * internas, externas y transferencias sin saldo.
 *
 * Devuelve 0 si el procesamiento termina correctamente
 * y -1 si se produce algún error.
 */
public class SubApProcFT {

    public static void main(String[] args) {
        if (args.length != 4) {
            System.err.println("Número de argumentos incorrecto.");
            System.exit(Constantes.ERROR_PROCESAMIENTO);
        }

        try {
            String ruta = args[0];
            String nombre = args[1];
            int numeroTransferencias = Integer.parseInt(args[2]);
            int numeroHilos = Integer.parseInt(args[3]);

            if (numeroTransferencias <= 0 || numeroHilos <= 0) {
                throw new IllegalArgumentException("El número de transferencias y de hilos debe ser mayor que cero.");
            }

            Configuracion configuracion = new Configuracion();

            File carpeta = new File(ruta);
            File archivoTransferencias = new File(carpeta, nombre);
            File archivoBloqueo = new File(carpeta, configuracion.getFicheroBloqueo());

            System.out.println("Esperando a que llegue el fichero de transferencias...");

            // Esperamos hasta que exista el fichero y desaparezca el bloqueo.
            while (!archivoTransferencias.exists() || archivoBloqueo.exists()) {
                Thread.sleep(1000);
            }

            System.out.println("Ya llegó el fichero de transferencias...");

            // Leemos todas las transferencias antes de procesarlas.
            List<Transferencia> transferencias = leerTransferencias(archivoTransferencias, configuracion.getDelimitador());

            if (transferencias.size() != numeroTransferencias) {
                throw new IOException("El número de transferencias del fichero no coincide.");
            }

            System.out.println("Procesando el fichero de transferencias...");

            // Calculamos un saldo inicial aleatorio por transferencia.
            Random aleatorio = new Random();
            
            int saldoCentimos = aleatorio.nextInt(120001) + 150000;

            BigDecimal saldoInicial = BigDecimal.valueOf(saldoCentimos, 2).multiply(BigDecimal.valueOf(numeroTransferencias));

            System.out.println("Saldo inicial: " + saldoInicial);

            // Abrimos los tres archivos de resultados.
            try (BufferedWriter internas = Files.newBufferedWriter(
                    new File(carpeta, configuracion.getFicheroInternas()).toPath(),
                    StandardCharsets.UTF_8);
                 BufferedWriter externas = Files.newBufferedWriter(
                    new File(carpeta, configuracion.getFicheroExternas()).toPath(),
                    StandardCharsets.UTF_8);
                 BufferedWriter sinSaldo = Files.newBufferedWriter(
                    new File(carpeta, configuracion.getFicheroSinSaldo()).toPath(),
                    StandardCharsets.UTF_8)) {

                // Objeto compartido por todos los hilos.
            	Coordinador coordinador = new Coordinador(transferencias, saldoInicial, internas, externas, sinSaldo, configuracion.getDelimitador());

                ExecutorService ejecutor = Executors.newFixedThreadPool(numeroHilos);

                List<Estadisticas> resultados = new ArrayList<>();

                // Creamos y ponemos en marcha los hilos.
                for (int i = 1; i <= numeroHilos; i++) {
                    Estadisticas estadisticas = new Estadisticas(i);
                    resultados.add(estadisticas);

                    ejecutor.execute(new Procesador(coordinador, estadisticas));
                }

                ejecutor.shutdown();

                // Esperamos a que terminen todos los hilos.
                while (!ejecutor.awaitTermination(1, TimeUnit.SECONDS)) {
                    // Seguimos esperando.
                }

                if (coordinador.hayError()) {
                    throw new IOException("Se produjo un error al escribir los resultados.");
                }

                mostrarResumen(coordinador, resultados, saldoInicial);
            }

            System.out.println("Procesado el fichero de transferencias.");
            System.exit(Constantes.CODIGO_CORRECTO);

        } catch (Exception e) {
            System.err.println("Error en el procesamiento: " + e.getMessage());
            System.exit(Constantes.ERROR_PROCESAMIENTO);
        }
    }
    
    // Metodo que lee el fichero y comprueba el formato de cada transferencia.
    private static List<Transferencia> leerTransferencias(File archivo, String delimitador) throws IOException {
        List<Transferencia> lista = new ArrayList<>();

        try (BufferedReader lector = Files.newBufferedReader(
                archivo.toPath(), StandardCharsets.UTF_8)) {

            String linea;

            while ((linea = lector.readLine()) != null) {
                String[] campos = linea.split(java.util.regex.Pattern.quote(delimitador));

                if (campos.length != 2 || !campos[0].matches("[12][0-9]{8}")) {
                    throw new IOException("El fichero de transferencias tiene un formato erróneo.");
                }

                try {
                    BigDecimal importe = new BigDecimal(campos[1]);

                    if (importe.compareTo(BigDecimal.ZERO) <= 0) {
                        throw new NumberFormatException();
                    }

                    lista.add(new Transferencia(campos[0], importe));

                } catch (NumberFormatException e) {
                    throw new IOException("El importe de una transferencia no es válido.");
                }
            }
        }

        if (lista.isEmpty()) {
            throw new IOException("El fichero de transferencias está vacío.");
        }

        return lista;
    }
    
    // Metodo que muestra por pantalla el resumen general y el de cada hilo.
    private static void mostrarResumen(Coordinador coordinador, List<Estadisticas> resultados, BigDecimal saldoInicial) {
        System.out.println("\nRESUMEN GENERAL");
        System.out.println("Saldo inicial: " + saldoInicial);
        System.out.println("Transferencias procesadas: " + coordinador.getTotal());
        System.out.println("Importe procesado: " + coordinador.getImporteProcesado());
        System.out.println("Importe pagado: " + coordinador.getImportePagado());
        System.out.println("Transferencias internas: " + coordinador.getInternas());
        System.out.println("Transferencias externas: " + coordinador.getExternas());
        System.out.println("Transferencias sin saldo: " + coordinador.getSinSaldo());
        System.out.println("Saldo final: " + coordinador.getSaldo());

        for (Estadisticas estadistica : resultados) {
            System.out.println("\nResumen del hilo " + estadistica.getId());
            System.out.println("Transferencias procesadas: " + estadistica.getTotal());
            System.out.println("Importe procesado: " + estadistica.getImporteProcesado());
            System.out.println("Importe pagado: " + estadistica.getImportePagado());
            System.out.println("Internas: " + estadistica.getInternas());
            System.out.println("Externas: " + estadistica.getExternas());
            System.out.println("Sin saldo: " + estadistica.getSinSaldo());
        }
    }

    /**
     * Clase que coordina el reparto de transferencias y protege el saldo
     * y los archivos compartidos entre los diferentes hilos.
     */
    private static class Coordinador {
        private final List<Transferencia> transferencias;
        private final BufferedWriter internas;
        private final BufferedWriter externas;
        private final BufferedWriter sinSaldo;
        private final String delimitador;

        private int posicion = 0;
        private BigDecimal saldo;
        private BigDecimal importeProcesado = BigDecimal.ZERO;
        private BigDecimal importePagado = BigDecimal.ZERO;

        private int total = 0;
        private int numeroInternas = 0;
        private int numeroExternas = 0;
        private int numeroSinSaldo = 0;

        private boolean error = false;

        // Metodo que inicializa los datos compartidos por los hilos.
        public Coordinador(List<Transferencia> transferencias,
                BigDecimal saldo, BufferedWriter internas,
                BufferedWriter externas, BufferedWriter sinSaldo,  String delimitador) {
            this.transferencias = transferencias;
            this.saldo = saldo;
            this.internas = internas;
            this.externas = externas;
            this.sinSaldo = sinSaldo;
            this.delimitador = delimitador;
        }

        /**
         * Entrega la siguiente transferencia disponible.
         *
         * @return transferencia o null si ya no quedan.
         */
        public synchronized Transferencia siguienteTransferencia() {
            if (posicion >= transferencias.size() || error) {
                return null;
            }

            Transferencia transferencia = transferencias.get(posicion);
            posicion++;

            return transferencia;
        }

        /**
         * Comprueba el saldo, registra la transferencia y actualiza
         * los contadores generales.
         */
        public synchronized boolean registrar(Transferencia transferencia) {
            try {
                total++;
                importeProcesado = importeProcesado.add(transferencia.getImporte());

                if (saldo.compareTo(transferencia.getImporte()) >= 0) {
                    saldo = saldo.subtract(transferencia.getImporte());
                    importePagado = importePagado.add(transferencia.getImporte());

                    if (transferencia.esInterna()) {
                        internas.write(transferencia.getCuenta() + delimitador
                                + transferencia.getImporte());
                        internas.newLine();
                        numeroInternas++;

                    } else {
                        externas.write(transferencia.getCuenta() + delimitador
                                + transferencia.getImporte());
                        externas.newLine();
                        numeroExternas++;
                    }

                    return true;

                } else {
                    sinSaldo.write(transferencia.getCuenta() + delimitador
                            + transferencia.getImporte());
                    sinSaldo.newLine();
                    numeroSinSaldo++;

                    return false;
                }

            } catch (IOException e) {
                error = true;
                return false;
            }
        }

        /**
         * Devuelve si se ha producido un error de escritura.
         *
         * @return true si existe un error.
         */
        public synchronized boolean hayError() {
            return error;
        }

        public synchronized int getTotal() {
            return total;
        }

        public synchronized int getInternas() {
            return numeroInternas;
        }

        public synchronized int getExternas() {
            return numeroExternas;
        }

        public synchronized int getSinSaldo() {
            return numeroSinSaldo;
        }

        public synchronized BigDecimal getSaldo() {
            return saldo;
        }

        public synchronized BigDecimal getImporteProcesado() {
            return importeProcesado;
        }

        public synchronized BigDecimal getImportePagado() {
            return importePagado;
        }
    }


	/**
	 * Representa las estadísticas de un hilo de procesamiento.
	 */
	private static class Estadisticas {
	    private final int id;
	    private int total = 0;
	    private int internas = 0;
	    private int externas = 0;
	    private int sinSaldo = 0;
	
	    private BigDecimal importeProcesado = BigDecimal.ZERO;
	    private BigDecimal importePagado = BigDecimal.ZERO;
	
	    // Crea las estadísticas de un hilo.
	    public Estadisticas(int id) {
	        this.id = id;
	    }
	
	    /**
	     * Devuelve el identificador del hilo.
	     *
	     * @return identificador.
	     */
	    public int getId() {
	        return id;
	    }
	
	    public int getTotal() {
	        return total;
	    }
	
	    public int getInternas() {
	        return internas;
	    }
	
	    public int getExternas() {
	        return externas;
	    }
	
	    public int getSinSaldo() {
	        return sinSaldo;
	    }
	
	    public BigDecimal getImporteProcesado() {
	        return importeProcesado;
	    }
	
	    public BigDecimal getImportePagado() {
	        return importePagado;
	    }
	}

    /**
     * Tarea que ejecuta cada hilo para procesar las transferencias.
     */
    private static class Procesador implements Runnable {
        private final Coordinador coordinador;
        private final Estadisticas estadisticas;

        // Prepara un hilo de procesamiento.
        public Procesador(Coordinador coordinador, Estadisticas estadisticas) {
            this.coordinador = coordinador;
            this.estadisticas = estadisticas;
        }

        /**
         * Ejecuta el procesamiento de las transferencias.
         */
        @Override
        public void run() {
            Transferencia transferencia;

            while (!coordinador.hayError()
                    && (transferencia =
                            coordinador.siguienteTransferencia()) != null) {

                // Las transferencias internas tardan un segundo.
                if (transferencia.esInterna()) {
                    try {
                        Thread.sleep(Constantes.ESPERA_PROCESAMIENTO);
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                        return;
                    }
                }

                estadisticas.total++;
                estadisticas.importeProcesado =
                        estadisticas.importeProcesado.add(
                                transferencia.getImporte());

                boolean pagada = coordinador.registrar(transferencia);

                if (pagada) {
                    estadisticas.importePagado =
                            estadisticas.importePagado.add(
                                    transferencia.getImporte());

                    if (transferencia.esInterna()) {
                        estadisticas.internas++;
                    } else {
                        estadisticas.externas++;
                    }

                } else {
                    estadisticas.sinSaldo++;
                }
            }
        }
    }
}