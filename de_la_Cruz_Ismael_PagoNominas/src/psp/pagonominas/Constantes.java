package psp.pagonominas;

/**
 * Clase que contiene las constantes utilizadas en la aplicación.
 * No recibe parámetros ni genera salidas.
 */
public final class Constantes {
    public static final String NOMBRE_FICHERO_DEFECTO = "transfer_data";
    public static final String RUTA_DEFECTO = "./";

    // Códigos de salida
    public static final int CODIGO_CORRECTO = 0;
    public static final int ERROR_PROCESAMIENTO = -1;
    public static final int ERROR_GENERACION = -2;

    public static final int ERROR_GENERACION_ALEATORIA = 1;
    public static final int ERROR_GENERACION_ARCHIVO = 2;

    public static final int ESPERA_MIN_GENERACION = 1000;
    public static final int ESPERA_MAX_GENERACION = 5000;
    public static final int ESPERA_ENTRE_TRANSFERENCIAS = 10;
    public static final int ESPERA_PROCESAMIENTO = 1000;

    // Probabilidad de error en la generación
    public static final int PROBABILIDAD_ERROR = 30;

    // Importes de las transferencias
    public static final double IMPORTE_MINIMO = 1500.00;
    public static final double IMPORTE_MAXIMO = 3000.00;

    // Saldo inicial de la empresa
    public static final double SALDO_MINIMO = 1500.00;
    public static final double SALDO_MAXIMO = 2700.00;

    public static final char TRANSFERENCIA_INTERNA = '1';
    public static final char TRANSFERENCIA_EXTERNA = '2';

    /**
     * Constructor privado para evitar crear objetos de esta clase.
     */
    private Constantes() {
    }
}
