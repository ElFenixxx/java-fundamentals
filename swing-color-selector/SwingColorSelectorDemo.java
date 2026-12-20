import javax.swing.*;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;

public class SwingColorSelectorDemo {
    public static void main(String[] args) {
        JFrame ventana = new JFrame("Selector de Colores");
        ventana.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        ventana.setSize(500, 500);
        ventana.setLayout(new BorderLayout());
        ventana.setLocationRelativeTo(null);

        JPanel panelColor = new JPanel();
        panelColor.setBackground(Color.WHITE);

        JPanel panelControles = new JPanel();
        panelControles.setLayout(new FlowLayout());

        JRadioButton rbRojo = new JRadioButton("Rojo");
        JRadioButton rbVerde = new JRadioButton("Verde");
        JRadioButton rbAzul = new JRadioButton("Azul");
        JRadioButton rbTurquesa = new JRadioButton("Turquesa");
        JRadioButton rbMorado = new JRadioButton("Morado");
        JRadioButton rbGris = new JRadioButton("Gris");

        ButtonGroup grupoBotones = new ButtonGroup();
        grupoBotones.add(rbRojo);
        grupoBotones.add(rbVerde);
        grupoBotones.add(rbAzul);
        grupoBotones.add(rbTurquesa);
        grupoBotones.add(rbMorado);
        grupoBotones.add(rbGris);

        rbRojo.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                panelColor.setBackground(Color.RED);
            }
        });

        rbVerde.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                panelColor.setBackground(Color.GREEN);
            }
        });

        rbAzul.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                panelColor.setBackground(Color.BLUE);
            }
        });

        rbTurquesa.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                panelColor.setBackground(new Color(0x40e0d0));
            }
        });

        rbMorado.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                panelColor.setBackground(new Color(0x572364));
            }
        });

        rbGris.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                panelColor.setBackground(new Color(0x808080));
            }
        });

        panelControles.add(rbRojo);
        panelControles.add(rbVerde);
        panelControles.add(rbAzul);
        panelControles.add(rbTurquesa);
        panelControles.add(rbMorado);
        panelControles.add(rbGris);

        ventana.add(panelColor, BorderLayout.CENTER);
        ventana.add(panelControles, BorderLayout.SOUTH);

        ventana.setVisible(true);
    }
}
