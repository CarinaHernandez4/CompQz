package com.example.parser.ast;

// Representa un número literal como 5, 10, 3.14
public class LiteralNumero extends Expresion {
    private double valor;  // Cambiado de int a double para soportar decimales

    public LiteralNumero(double valor) {
        this.valor = valor;
    }

    public double getValor() {
        return valor;
    }

    @Override
    public String toString() {
        return "LiteralNumero(" + valor + ")";
    }
}