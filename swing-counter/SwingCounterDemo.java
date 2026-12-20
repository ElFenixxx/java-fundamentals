import javax.swing.*;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;

public class SwingCounterDemo {
    private static int contador = 0;
    public static void main(String[] args) {
        JFrame ventana = new JFrame("Contador Interactivo");
        ventana.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        ventana.setSize(350, 250);
        ventana.setLayout(new FlowLayout());
        ventana.setLocationRelativeTo(null);
        JButton btnSumar = new JButton("+ Sumar");
        JButton btnRestar = new JButton("- Restar");
        JButton btnMultiplicar = new JButton("x 2");
        JButton btnDividir = new JButton("/ 2");
        JLabel etiquetaValor = new JLabel("Valor actual: 0");
        btnSumar.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                contador++;
                etiquetaValor.setText("Valor actual: " + contador);
            }
        });
        btnRestar.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                contador--;
                etiquetaValor.setText("Valor actual: " + contador);
            }
        });
        btnMultiplicar.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                contador *= 2;
                etiquetaValor.setText("Valor actual: " + contador);
            }
        });
        btnDividir.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                contador /= 2;
                etiquetaValor.setText("Valor actual: " + contador);
            }
        });
        ventana.add(btnSumar);
        ventana.add(btnRestar);
        ventana.add(btnMultiplicar);
        ventana.add(btnDividir);
        ventana.add(etiquetaValor);
        ventana.setVisible(true);
    }
}
