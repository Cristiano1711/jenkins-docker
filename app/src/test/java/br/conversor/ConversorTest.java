package br.conversor;

import static org.junit.jupiter.api.Assertions.assertEquals;
import org.junit.jupiter.api.Test;

class ConversorTest {

    @Test
    void fahrenheitParaCelsius_pontoDeCongelamento() {
        assertEquals(0.0, Conversor.fahrenheitParaCelsius(32), 0.001);
    }

    @Test
    void fahrenheitParaCelsius_pontoDeEbulicao() {
        assertEquals(100.0, Conversor.fahrenheitParaCelsius(212), 0.001);
    }

    @Test
    void celsiusParaFahrenheit_corpoHumano() {
        assertEquals(98.6, Conversor.celsiusParaFahrenheit(37), 0.001);
    }

    @Test
    void celsiusParaFahrenheit_zero() {
        assertEquals(32.0, Conversor.celsiusParaFahrenheit(0), 0.001);
    }
}
