import javax.swing.*;
import java.awt.*;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;

public class SwingKeyDemo {
    public static void main(String[] args) {
        JFrame ventana = new JFrame("Cyberpunk 2077");
        ventana.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        ventana.setSize(600, 250);
        ventana.setLayout(new FlowLayout());

        JTextField campoTexto1 = new JTextField(20);
        JLabel etiqueta1 = new JLabel("Terminal 1: esperando comando...");

        JTextField campoTexto2 = new JTextField(20);
        JLabel etiqueta2 = new JLabel("Terminal 2: esperando comando...");

        campoTexto1.addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                if (e.getKeyCode() == KeyEvent.VK_ENTER) {
                    etiqueta1.setText("¡Acceso concedido, EdgeRunner! Comando: " + campoTexto1.getText());
                } else {
                    etiqueta1.setText("Tecla detectada: " + KeyEvent.getKeyText(e.getKeyCode()));
                }
            }
        });

        campoTexto2.addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                if (e.getKeyCode() == KeyEvent.VK_ENTER) {
                    etiqueta2.setText("¡Red hackeada! Comando: " + campoTexto2.getText());
                } else {
                    etiqueta2.setText("Tecla detectada: " + KeyEvent.getKeyText(e.getKeyCode()));
                }
            }
        });

        ventana.add(campoTexto1);
        ventana.add(etiqueta1);
        ventana.add(campoTexto2);
        ventana.add(etiqueta2);
        ventana.setLocationRelativeTo(null);
        ventana.setVisible(true);
    }
}
