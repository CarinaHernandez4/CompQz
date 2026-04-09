package com.example.parser;

import com.example.lexer.Lexer;
import com.example.lexer.Token;
import com.example.lexer.TipoToken;
import com.example.parser.ast.*;

import java.util.ArrayList;
import java.util.List;

public class Parser {
    private List<Token> tokens;
    private int posicion;
    private Token tokenActual;

    public Parser(List<Token> tokens) {
        this.tokens = tokens;
        this.posicion = 0;
        this.tokenActual = tokens.size() > 0 ? tokens.get(0) : null;
    }

    private void avanzar() {
        posicion++;
        if (posicion < tokens.size()) {
            tokenActual = tokens.get(posicion);
        }
    }

    private boolean verificar(TipoToken tipo) {
        if (tokenActual == null) return false;
        return tokenActual.getTipo() == tipo;
    }

    private Token consumir(TipoToken tipo, String mensajeError) {
        if (verificar(tipo)) {
            Token token = tokenActual;
            avanzar();
            return token;
        }
        throw new RuntimeException(mensajeError + " en línea " + tokenActual.getLinea());
    }

    private void saltarNuevasLineas() {
        while (verificar(TipoToken.NUEVA_LINEA)) {
            avanzar();
        }
    }

    public Programa parsear() {
        List<Nodo> instrucciones = new ArrayList<>();
        saltarNuevasLineas();
        while (!verificar(TipoToken.EOF)) {
            instrucciones.add(parsearInstruccion());
            saltarNuevasLineas();
        }
        return new Programa(instrucciones);
    }

    private Nodo parsearInstruccion() {
        if (verificar(TipoToken.TIPO_ENTERO) ||
                verificar(TipoToken.TIPO_NUMERO) ||
                verificar(TipoToken.TIPO_TEXTO) ||
                verificar(TipoToken.TIPO_LOG) ||
                verificar(TipoToken.TIPO_VACIO)) {
            return parsearDeclaracionVariable();
        }
        if (verificar(TipoToken.CONSOLA)) {
            return parsearLlamadaConsola();
        }
        throw new RuntimeException("Instrucción no reconocida en línea " + tokenActual.getLinea());
    }

    private DeclaracionVariable parsearDeclaracionVariable() {
        Token tipoToken;
        if (verificar(TipoToken.TIPO_ENTERO)) {
            tipoToken = consumir(TipoToken.TIPO_ENTERO, "Se esperaba tipo de dato");
        } else if (verificar(TipoToken.TIPO_NUMERO)) {
            tipoToken = consumir(TipoToken.TIPO_NUMERO, "Se esperaba tipo de dato");
        } else if (verificar(TipoToken.TIPO_TEXTO)) {
            tipoToken = consumir(TipoToken.TIPO_TEXTO, "Se esperaba tipo de dato");
        } else if (verificar(TipoToken.TIPO_LOG)) {
            tipoToken = consumir(TipoToken.TIPO_LOG, "Se esperaba tipo de dato");
        } else if (verificar(TipoToken.TIPO_VACIO)) {
            tipoToken = consumir(TipoToken.TIPO_VACIO, "Se esperaba tipo de dato");
        } else {
            throw new RuntimeException("Se esperaba un tipo de dato en línea " + tokenActual.getLinea());
        }

        String tipo = tipoToken.getValor();
        Token nombreToken = consumir(TipoToken.IDENTIFICADOR, "Se esperaba un nombre de variable");
        String nombre = nombreToken.getValor();
        consumir(TipoToken.IGUAL, "Se esperaba '='");
        Expresion valor = parsearExpresion();
        return new DeclaracionVariable(tipo, nombre, valor);
    }

    private LlamadaFuncion parsearLlamadaConsola() {
        consumir(TipoToken.CONSOLA, "Se esperaba 'consola'");
        consumir(TipoToken.PUNTO, "Se esperaba '.'");
        Token metodoToken = consumir(TipoToken.IDENTIFICADOR, "Se esperaba nombre del método");
        String metodo = metodoToken.getValor();
        consumir(TipoToken.PARENTESIS_IZQ, "Se esperaba '('");
        List<Expresion> argumentos = new ArrayList<>();
        if (!verificar(TipoToken.PARENTESIS_DER)) {
            argumentos.add(parsearExpresionString());
        }
        consumir(TipoToken.PARENTESIS_DER, "Se esperaba ')'");
        return new LlamadaFuncion("consola", metodo, argumentos);
    }

    private Expresion parsearExpresionString() {
        Expresion izquierda = parsearElementoString();
        while (verificar(TipoToken.MAS)) {
            avanzar();
            Expresion derecha = parsearElementoString();
            izquierda = new Concatenacion(izquierda, derecha);
        }
        return izquierda;
    }

    private Expresion parsearElementoString() {
        if (verificar(TipoToken.LITERAL_STRING)) {
            String valor = tokenActual.getValor();
            avanzar();
            return new LiteralString(valor);
        }
        if (verificar(TipoToken.STRING_INTERPOLADO)) {
            String template = tokenActual.getValor();
            avanzar();
            return parsearInterpolacion(template);
        }
        if (verificar(TipoToken.VERDADERO)) {
            avanzar();
            return new LiteralString("verdadero");
        }
        if (verificar(TipoToken.FALSO)) {
            avanzar();
            return new LiteralString("falso");
        }
        if (verificar(TipoToken.IDENTIFICADOR)) {
            String nombre = tokenActual.getValor();
            avanzar();
            if (verificar(TipoToken.PUNTO)) {
                avanzar();
                String nombreMetodo = null;
                if (verificar(TipoToken.IDENTIFICADOR)) {
                    nombreMetodo = tokenActual.getValor();
                    avanzar();
                } else if (verificar(TipoToken.TIPO_TEXTO)) {
                    nombreMetodo = "texto";
                    avanzar();
                } else if (verificar(TipoToken.TIPO_NUMERO)) {
                    nombreMetodo = "numero";
                    avanzar();
                } else {
                    throw new RuntimeException("Se esperaba nombre de método en línea " + tokenActual.getLinea());
                }
                if (nombreMetodo.equals("texto")) {
                    consumir(TipoToken.PARENTESIS_IZQ, "Se esperaba '('");
                    consumir(TipoToken.PARENTESIS_DER, "Se esperaba ')'");
                    return new ConversionTexto(new Variable(nombre));
                } else if (nombreMetodo.equals("numero")) {
                    consumir(TipoToken.PARENTESIS_IZQ, "Se esperaba '('");
                    consumir(TipoToken.PARENTESIS_DER, "Se esperaba ')'");
                    return new ConversionNumero(new Variable(nombre));
                } else {
                    throw new RuntimeException("Método desconocido: " + nombreMetodo + " en línea " + tokenActual.getLinea());
                }
            }
            return new Variable(nombre);
        }
        if (verificar(TipoToken.LITERAL_NUMERO)) {
            double valor = Double.parseDouble(tokenActual.getValor());
            avanzar();
            return new LiteralNumero(valor);
        }
        throw new RuntimeException("Expresión de string no válida en línea " + tokenActual.getLinea());
    }

    private Expresion parsearExpresion() {
        return parsearExpresionAditiva();
    }

    private Expresion parsearExpresionAditiva() {
        Expresion izquierda = parsearExpresionMultiplicativa();
        while (verificar(TipoToken.MAS) || verificar(TipoToken.MENOS)) {
            String operador = tokenActual.getValor();
            avanzar();
            Expresion derecha = parsearExpresionMultiplicativa();
            izquierda = new OperacionBinaria(operador, izquierda, derecha);
        }
        return izquierda;
    }

    private Expresion parsearExpresionMultiplicativa() {
        Expresion izquierda = parsearExpresionPrimaria();
        while (verificar(TipoToken.MULTIPLICACION) || verificar(TipoToken.DIVISION)) {
            String operador = tokenActual.getValor();
            avanzar();
            Expresion derecha = parsearExpresionPrimaria();
            izquierda = new OperacionBinaria(operador, izquierda, derecha);
        }
        return izquierda;
    }

    private Expresion parsearExpresionPrimaria() {
        // String literal
        if (verificar(TipoToken.LITERAL_STRING)) {
            String valor = tokenActual.getValor();
            avanzar();
            return new LiteralString(valor);
        }
        if (verificar(TipoToken.LITERAL_NUMERO)) {
            double valor = Double.parseDouble(tokenActual.getValor());
            avanzar();
            return new LiteralNumero(valor);
        }
        if (verificar(TipoToken.VERDADERO)) {
            avanzar();
            return new LiteralString("verdadero");
        }
        if (verificar(TipoToken.FALSO)) {
            avanzar();
            return new LiteralString("falso");
        }
        if (verificar(TipoToken.IDENTIFICADOR)) {
            String nombre = tokenActual.getValor();
            avanzar();
            if (verificar(TipoToken.PUNTO)) {
                avanzar();
                String nombreMetodo;
                if (verificar(TipoToken.IDENTIFICADOR)) {
                    nombreMetodo = tokenActual.getValor();
                    avanzar();
                } else if (verificar(TipoToken.TIPO_TEXTO)) {
                    nombreMetodo = "texto";
                    avanzar();
                } else if (verificar(TipoToken.TIPO_NUMERO)) {
                    nombreMetodo = "numero";
                    avanzar();
                } else {
                    throw new RuntimeException("Se esperaba nombre de método en línea " + tokenActual.getLinea());
                }
                if (nombreMetodo.equals("texto")) {
                    consumir(TipoToken.PARENTESIS_IZQ, "Se esperaba '('");
                    consumir(TipoToken.PARENTESIS_DER, "Se esperaba ')'");
                    return new ConversionTexto(new Variable(nombre));
                } else if (nombreMetodo.equals("numero")) {
                    consumir(TipoToken.PARENTESIS_IZQ, "Se esperaba '('");
                    consumir(TipoToken.PARENTESIS_DER, "Se esperaba ')'");
                    return new ConversionNumero(new Variable(nombre));
                }
            }
            return new Variable(nombre);
        }
        if (verificar(TipoToken.CONSOLA)) {
            return parsearLlamadaConsola();
        }
        if (verificar(TipoToken.PARENTESIS_IZQ)) {
            avanzar();
            Expresion expresion = parsearExpresion();
            consumir(TipoToken.PARENTESIS_DER, "Se esperaba ')'");
            return expresion;
        }
        throw new RuntimeException("Expresión no válida en línea " + tokenActual.getLinea());
    }

    private Expresion parsearInterpolacion(String template) {
        List<Expresion> partes = new ArrayList<>();
        StringBuilder texto = new StringBuilder();
        int i = 0;
        while (i < template.length()) {
            if (template.charAt(i) == '{') {
                if (texto.length() > 0) {
                    partes.add(new LiteralString(texto.toString()));
                    texto = new StringBuilder();
                }
                int fin = template.indexOf('}', i);
                if (fin == -1) {
                    throw new RuntimeException("Falta '}' en string interpolado");
                }
                String codigoExpresion = template.substring(i + 1, fin).trim();
                Expresion expresion = parsearExpresionInterpolada(codigoExpresion);
                partes.add(new ConversionTexto(expresion));
                i = fin + 1;
            } else {
                texto.append(template.charAt(i));
                i++;
            }
        }
        if (texto.length() > 0) {
            partes.add(new LiteralString(texto.toString()));
        }
        if (partes.isEmpty()) {
            return new LiteralString("");
        }
        Expresion resultado = partes.get(0);
        for (int j = 1; j < partes.size(); j++) {
            resultado = new Concatenacion(resultado, partes.get(j));
        }
        return resultado;
    }

    private Expresion parsearExpresionInterpolada(String codigo) {
        Lexer lexerTemp = new Lexer(codigo);
        List<Token> tokensTemp = lexerTemp.tokenizar();
        Parser parserTemp = new Parser(tokensTemp);
        return parserTemp.parsearExpresion();
    }
}