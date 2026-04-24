package client;

import java.awt.BorderLayout;
import java.awt.EventQueue;
import java.awt.GridLayout;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.Socket;
import java.net.UnknownHostException;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;

/**
 * CLIENT DE XAT AMB INTERFÍCIE SWING
 */
public class ClientXat {

    static final String ADRECA_SERVIDOR = "localhost";
    static final int PORT = 12345;

    private JFrame finestra;
    private JTextArea areaMissatges;
    private JTextField campServidor;
    private JTextField campNom;
    private JTextField campMissatge;
    private JButton botoConnectar;
    private JButton botoEnviar;

    private Socket socket;
    private BufferedReader entradaServidor;
    private PrintWriter sortidaServidor;
    private volatile boolean connectat = false;

    public static void main(String[] args) {
        EventQueue.invokeLater(() -> {
            ClientXat client = new ClientXat();
            client.crearInterficie();
        });
    }

    private void crearInterficie() {
        finestra = new JFrame("Client de xat");
        finestra.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        finestra.setSize(650, 450);
        finestra.setLocationRelativeTo(null);

        areaMissatges = new JTextArea();
        areaMissatges.setEditable(false);

        campServidor = new JTextField(ADRECA_SERVIDOR);
        campNom = new JTextField();

        botoConnectar = new JButton("Connectar");
        botoConnectar.addActionListener(e -> connectar());

        JPanel panellDades = new JPanel(new GridLayout(2, 2, 5, 5));
        panellDades.add(new JLabel("Servidor:"));
        panellDades.add(campServidor);
        panellDades.add(new JLabel("Nom:"));
        panellDades.add(campNom);

        JPanel panellSuperior = new JPanel(new BorderLayout(5, 5));
        panellSuperior.add(panellDades, BorderLayout.CENTER);
        panellSuperior.add(botoConnectar, BorderLayout.EAST);

        campMissatge = new JTextField();
        campMissatge.setEnabled(false);
        campMissatge.addActionListener(e -> enviarMissatge());

        botoEnviar = new JButton("Enviar");
        botoEnviar.setEnabled(false);
        botoEnviar.addActionListener(e -> enviarMissatge());

        JPanel panellInferior = new JPanel(new BorderLayout(5, 5));
        panellInferior.add(campMissatge, BorderLayout.CENTER);
        panellInferior.add(botoEnviar, BorderLayout.EAST);

        finestra.add(panellSuperior, BorderLayout.NORTH);
        finestra.add(new JScrollPane(areaMissatges), BorderLayout.CENTER);
        finestra.add(panellInferior, BorderLayout.SOUTH);

        finestra.addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                tancarConnexio(true);
            }
        });

        finestra.setVisible(true);
    }

    private void connectar() {
        String servidor = campServidor.getText().trim();
        String nom = campNom.getText().trim();

        if (servidor.isEmpty() || nom.isEmpty()) {
            JOptionPane.showMessageDialog(
                    finestra,
                    "Has d'escriure el servidor i el nom d'usuari.",
                    "Dades incompletes",
                    JOptionPane.WARNING_MESSAGE
            );
            return;
        }

        botoConnectar.setEnabled(false);
        afegirMissatge("Connectant a " + servidor + ":" + PORT + " ...");

        Thread filConnexio = new Thread(() -> {
            try {
                socket = new Socket(servidor, PORT);

                entradaServidor = new BufferedReader(
                        new InputStreamReader(socket.getInputStream())
                );

                sortidaServidor = new PrintWriter(socket.getOutputStream(), true);

                connectat = true;

                SwingUtilities.invokeLater(() -> {
                    campServidor.setEnabled(false);
                    campNom.setEnabled(false);
                    campMissatge.setEnabled(true);
                    botoEnviar.setEnabled(true);
                    finestra.setTitle("Client de xat - " + nom);
                });

                afegirMissatge("Connexió establerta!");

                String benvinguda = entradaServidor.readLine();

                if (benvinguda != null) {
                    afegirMissatge(benvinguda);
                }

                sortidaServidor.println(nom);

                Thread receptor = new Thread(this::escoltarServidor, "Fil-Receptor-Client");
                receptor.start();

            } catch (UnknownHostException e) {
                afegirMissatge("[ERROR] No es troba el servidor: " + servidor);
                restaurarInterficieDesconnectada();
            } catch (IOException e) {
                afegirMissatge("[ERROR] Connexió fallida: " + e.getMessage());
                afegirMissatge("Comprova que el servidor està en marxa.");
                restaurarInterficieDesconnectada();
            }
        });

        filConnexio.start();
    }

    private void escoltarServidor() {
        try {
            String missatgeServidor;

            while ((missatgeServidor = entradaServidor.readLine()) != null) {
                afegirMissatge(missatgeServidor);
            }

        } catch (IOException e) {
            if (connectat) {
                afegirMissatge("[INFO] Connexió amb el servidor tancada.");
            }
        } finally {
            restaurarInterficieDesconnectada();
        }
    }

    private void enviarMissatge() {
        if (!connectat || sortidaServidor == null) {
            return;
        }

        String text = campMissatge.getText().trim();

        if (text.isEmpty()) {
            return;
        }

        sortidaServidor.println(text);
        afegirMissatge("[Jo]: " + text);
        campMissatge.setText("");

        if (text.equalsIgnoreCase("sortir")) {
            tancarConnexio(false);
        }
    }

    private void tancarConnexio(boolean avisarServidor) {
        connectat = false;

        try {
            if (avisarServidor && sortidaServidor != null) {
                sortidaServidor.println("sortir");
            }

            if (socket != null && !socket.isClosed()) {
                socket.close();
            }

        } catch (IOException e) {
            afegirMissatge("[ERROR] Tancant la connexió: " + e.getMessage());
        }
    }

    private void restaurarInterficieDesconnectada() {
        connectat = false;

        SwingUtilities.invokeLater(() -> {
            botoConnectar.setEnabled(true);
            campServidor.setEnabled(true);
            campNom.setEnabled(true);
            campMissatge.setEnabled(false);
            botoEnviar.setEnabled(false);
        });
    }

    private void afegirMissatge(String missatge) {
        SwingUtilities.invokeLater(() -> areaMissatges.append(missatge + "\n"));
    }
}