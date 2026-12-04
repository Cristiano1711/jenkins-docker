package br.conversor;

public class Conversor {

    /** Fahrenheit -> Celsius */
    public static double fahrenheitParaCelsius(double f) {
        return (f - 32) * 5.0 / 9.0;
    }

    /** Celsius -> Fahrenheit */
    public static double celsiusParaFahrenheit(double c) {
        return c * 9.0 / 5.0 + 32;
    }
}
