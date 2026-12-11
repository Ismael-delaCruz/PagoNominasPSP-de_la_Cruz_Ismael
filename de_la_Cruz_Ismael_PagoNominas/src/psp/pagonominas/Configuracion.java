package psp.pagonominas;

import java.io.FileInputStream;
import java.io.IOException;
import java.util.Properties;

/**
 * Clase encargada de cargar la configuración de la aplicación
 * desde el archivo transferencias.properties.
 *
 * No recibe parámetros en su constructor.
 * Proporciona los nombres de los archivos y el delimitador
 * configurados en el archivo de propiedades.
 */
public class Configuracion {
    private final Properties propiedades;

    /**
     * Carga las propiedades desde el archivo de configuración.
     *
     * @throws IOException si no se puede leer el archivo.
     */
    public Configuracion() throws IOException {
        propiedades = new Properties();

        try (FileInputStream archivo =
                new FileInputStream("transferencias.properties")) {

            propiedades.load(archivo);
        }
    }

    public String getFicheroInternas() {
        return propiedades.getProperty("fichero.internas");
    }

    public String getFicheroExternas() {
        return propiedades.getProperty("fichero.externas");
    }

    public String getFicheroSinSaldo() {
        return propiedades.getProperty("fichero.sin.saldo");
    }

    public String getFicheroBloqueo() {
        return propiedades.getProperty("fichero.bloqueo");
    }

    /**
     * Devuelve el carácter delimitador de las transferencias.
     *
     * @return delimitador configurado o punto y coma por defecto.
     */
    public String getDelimitador() {
        return propiedades.getProperty("delimitador", ";");
    }
}
