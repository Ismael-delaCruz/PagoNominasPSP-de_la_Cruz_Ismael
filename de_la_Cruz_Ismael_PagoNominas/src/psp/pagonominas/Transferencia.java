package psp.pagonominas;

import java.math.BigDecimal;

/**
 * Clase que representa una transferencia bancaria realizada a un empleado.
 * Contiene el número de cuenta, el importe y el tipo de transferencia.
 */
public class Transferencia {
    private final String cuenta;
    private final BigDecimal importe;

    /**
     * Construye una transferencia bancaria.
     *
     * @param cuenta número de cuenta del empleado.
     * @param importe cantidad de dinero que se va a transferir.
     */
    public Transferencia(String cuenta, BigDecimal importe) {
        this.cuenta = cuenta;
        this.importe = importe;
    }

    public String getCuenta() {
        return cuenta;
    }

    public BigDecimal getImporte() {
        return importe;
    }

    /**
     * Comprueba si la transferencia es interna.
     *
     * @return true si la cuenta empieza por 1.
     */
    public boolean esInterna() {
        return cuenta.startsWith(
                String.valueOf(Constantes.TRANSFERENCIA_INTERNA));
    }

    /**
     * Comprueba si la transferencia es externa.
     *
     * @return true si la cuenta empieza por 2.
     */
    public boolean esExterna() {
        return cuenta.startsWith(
                String.valueOf(Constantes.TRANSFERENCIA_EXTERNA));
    }
}
