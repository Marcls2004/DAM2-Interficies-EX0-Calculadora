package com.project;

import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import java.util.ArrayList;
import java.util.List;

/**
 * Clase Controladora de la Calculadora.
 * Se encarga de recibir los clics de la interfaz visual (Scene Builder)
 * y aplicar la lógica matemática para mostrar los resultados en pantalla.
 */
public class Controller {

    // ==========================================
    // COMPONENTES DE LA INTERFAZ (VINCULADOS A SCENE BUILDER)
    // La anotación @FXML indica que estas variables están unidas a los elementos del FXML.
    // ==========================================
    
    @FXML
    private Button buttonEqual; // Botón de resultado (=)

    @FXML
    private Button buttonReset; // Botón de borrado completo (C)

    @FXML
    private Label txtScreen; // Elemento de texto superior que actúa como pantalla de la calculadora


    // ==========================================
    // VARIABLES DE ESTADO (LÓGICA INTERNA)
    // ==========================================
    
    private boolean mostrandoResultado = false; // Controla si la pantalla muestra un resultado final

    
    // ==========================================
    // MÉTODOS DE EVENTOS (ACCIONES DE LOS BOTONES)
    // ==========================================

    /**
     * Se ejecuta cuando el usuario pulsa cualquier botón numérico (del 0 al 9).
     * @param event Información del evento del clic.
     */
    @FXML
    void onPlusNumber(ActionEvent event) {
        if (mostrandoResultado || txtScreen.getText().equals("Error")) {
            txtScreen.setText("");
            mostrandoResultado = false;
        }
        Button botonPulsado = (Button) event.getSource();
        String textoBoton = botonPulsado.getText();
        String textoActual = txtScreen.getText();

        // Evita poner dos puntos en el mismo número
        if (textoBoton.equals(".")) {
            // Mira el último número que se está escribiendo
            String[] partes = textoActual.split("[+\\-*/]");
            String ultimoNumero = partes.length > 0 ? partes[partes.length - 1] : "";
            if (ultimoNumero.contains(".")) {
                return; // Si ya tiene punto, no hace nada
            }
            // Si pulsa "." al principio o tras un signo, pone "0."
            if (ultimoNumero.isEmpty()) {
                textoBoton = "0.";
            }
        }

        txtScreen.setText(textoActual + textoBoton);
    }

    @FXML
    void onOperacion(ActionEvent event) {
        Button botonPulsado = (Button) event.getSource();
        String textoActual = txtScreen.getText();

        // 1. BOTÓN RESET (C)
        if (botonPulsado == buttonReset) {
            txtScreen.setText("");
            mostrandoResultado = false;
            return;
        }

        // 2. BOTONES DE OPERACIÓN (+, -, *, /)
        if (botonPulsado != buttonEqual) {
            String nuevoOperador = botonPulsado.getText();

            // Permite empezar escribiendo un número negativo (ej: "-5")
            if (textoActual.isEmpty() || textoActual.equals("Error")) {
                if (nuevoOperador.equals("-")) {
                    txtScreen.setText("-");
                    mostrandoResultado = false;
                }
                return;
            }

            mostrandoResultado = false;
            char ultimoCaracter = textoActual.charAt(textoActual.length() - 1);

            // Si termina en doble operador (ej: "2*-") y pulsan otro signo, borra ambos
            if (textoActual.length() >= 2 && "+-*/".indexOf(ultimoCaracter) != -1
                    && "+-*/".indexOf(textoActual.charAt(textoActual.length() - 2)) != -1) {
                txtScreen.setText(textoActual.substring(0, textoActual.length() - 2) + nuevoOperador);
            }
            // Si ya había un operador al final...
            else if ("+-*/".indexOf(ultimoCaracter) != -1) {
                // ...pero el nuevo es "-" tras "*" o "/", lo permite (ej: "2*-")
                if (nuevoOperador.equals("-") && (ultimoCaracter == '*' || ultimoCaracter == '/')) {
                    txtScreen.setText(textoActual + nuevoOperador);
                } else if (textoActual.length() > 1) { 
                    // Evita cambiar un "-" inicial suelto por "*" o "/"
                    txtScreen.setText(textoActual.substring(0, textoActual.length() - 1) + nuevoOperador);
                }
            } else {
                txtScreen.setText(textoActual + nuevoOperador);
            }
        } 
        // 3. BOTÓN IGUAL (=)
        else {
            if (textoActual.isEmpty() || textoActual.equals("Error")) return;

            // Si termina en operador (ej: "3+5*" o "2*-"), no hace nada
            char ultimoCaracter = textoActual.charAt(textoActual.length() - 1);
            if ("+-*/".indexOf(ultimoCaracter) != -1) return;

            try {
                double resultado = evaluarExpresion(textoActual);
                if (resultado % 1 == 0) {
                    txtScreen.setText(String.valueOf((long) resultado));
                } else {
                    txtScreen.setText(String.valueOf(resultado));
                }
                mostrandoResultado = true;
            } catch (ArithmeticException e) {
                txtScreen.setText("Error");
                mostrandoResultado = true;
            }
        }
    }


    private double evaluarExpresion(String expresion) {
        List<Double> numeros = new ArrayList<>();
        List<Character> operadores = new ArrayList<>();
        StringBuilder numeroActual = new StringBuilder();

        // Separa los números y los signos en dos listas distintas
        for (int i = 0; i < expresion.length(); i++) {
            char c = expresion.charAt(i);
            boolean esNegativo = (c == '-') && (i == 0 || expresion.charAt(i - 1) == '*' || expresion.charAt(i - 1) == '/');
            if (Character.isDigit(c) || c == '.' || esNegativo) {
                numeroActual.append(c);
            } else {
                numeros.add(Double.parseDouble(numeroActual.toString()));
                numeroActual.setLength(0);
                operadores.add(c);
            }
        }
        numeros.add(Double.parseDouble(numeroActual.toString()));

        // 1ª VUELTA: Resuelve multiplicaciones (*) y divisiones (/)
        for (int i = 0; i < operadores.size(); i++) {
            char op = operadores.get(i);
            if (op == '*' || op == '/') {
                double n1 = numeros.get(i);
                double n2 = numeros.get(i + 1);
                if (op == '/' && n2 == 0) throw new ArithmeticException("División por cero");
                
                double res = (op == '*') ? n1 * n2 : n1 / n2;
                numeros.set(i, res);
                numeros.remove(i + 1);
                operadores.remove(i);
                i--;
            }
        }

        // 2ª VUELTA: Resuelve sumas (+) y restas (-)
        double resultadoFinal = numeros.get(0);
        for (int i = 0; i < operadores.size(); i++) {
            char op = operadores.get(i);
            double siguienteNumero = numeros.get(i + 1);
            if (op == '+') resultadoFinal += siguienteNumero;
            else if (op == '-') resultadoFinal -= siguienteNumero;
        }

        return resultadoFinal;
    }

}
