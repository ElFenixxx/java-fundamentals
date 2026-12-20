import javax.swing.*;
import java.awt.*;

public class SwingItemDemo {
    public static void main(String[] args) {
        JFrame ventana = new JFrame("Cyberpunk 2077");
        ventana.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        ventana.setSize(350, 200);
        ventana.setLayout(new FlowLayout());

        JCheckBox casilla1 = new JCheckBox("Activar Sandevistan");
        JLabel etiqueta1 = new JLabel("Estado: Sin Activación");

        JCheckBox casilla2 = new JCheckBox("Activar Garras Mantis");
        JLabel etiqueta2 = new JLabel("Estado: Garras Desactivadas");

        casilla1.addItemListener(e -> {
            if (e.getStateChange() == java.awt.event.ItemEvent.SELECTED) {
                etiqueta1.setText("Estado: ¡Implante activo, Choom!");
            } else {
                etiqueta1.setText("Estado: Sandevistan Apagado!");
            }
        });

        casilla2.addItemListener(e -> {
            if (e.getStateChange() == java.awt.event.ItemEvent.SELECTED) {
                etiqueta2.setText("Estado: ¡Garras Mantis listas!");
            } else {
                etiqueta2.setText("Estado: Garras desactivadas");
            }
        });

        ventana.add(casilla1);
        ventana.add(etiqueta1);
        ventana.add(casilla2);
        ventana.add(etiqueta2);
        ventana.setLocationRelativeTo(null);
        ventana.setVisible(true);
    }
}
