import javax.swing.*;
import java.awt.*;

public class SwingEventDemo {
    public static void main(String[] args) {
        JFrame ventana = new JFrame("Call of Duty: Zombies");
        ventana.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        ventana.setSize(350, 200);
        ventana.setLayout(new FlowLayout());

        JButton boton1 = new JButton("¡Abre la puerta!");
        JLabel etiqueta1 = new JLabel("Iniciando Próxima Ronda...");

        JButton boton2 = new JButton("¡Consume el JuggerNog!");
        JLabel etiqueta2 = new JLabel("La Máquina esta preparada...");

        boton1.addActionListener(e -> etiqueta1.setText("¡Ronda 2! Los zombies ya vienen..."));
        boton2.addActionListener(e -> etiqueta2.setText("¡Exquisitamente Poderoso!..."));

        ventana.add(boton1);
        ventana.add(etiqueta1);
        ventana.add(boton2);
        ventana.add(etiqueta2);

        ventana.setLocationRelativeTo(null);
        ventana.setVisible(true);
    }
}
