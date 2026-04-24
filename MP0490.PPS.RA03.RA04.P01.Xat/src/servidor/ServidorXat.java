package servidor;

import java.awt.BorderLayout;
import java.awt.EventQueue;
import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.SwingUtilities;

/**
 * SERVIDOR DE XAT MULTI-CLIENT AMB INTERFÍCIE SWING
 */
public class ServidorXat {

    static final int PORT = 12345;

    static List<ServidorGestorDelsClients> clientsConnectats =
            Collections.synchronizedList(new ArrayList<>());

    private static volatile ServidorXat instancia;

    private JFrame finestra;
    private JTextArea areaLog;
    private JButton botoIniciar;
    private volatile boolean enMarxa = false;

    public static void main(String[] args) {
        EventQueue.invokeLater(() -> {
            ServidorXat servidor = new ServidorXat();
            servidor.crearInterficie();
        });
    }

    private void crearInterficie() {
        instancia = this;

        finestra = new JFrame("Servidor de xat - Port " + PORT);
        finestra.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        finestra.setSize(600, 400);
        finestra.setLocationRelativeTo(null);

        areaLog = new JTextArea();
        areaLog.setEditable(false);

        botoIniciar = new JButton("Iniciar servidor");
        botoIniciar.addActionListener(e -> iniciarServidor());

        JPanel panellSuperior = new JPanel();
        panellSuperior.add(botoIniciar);

        finestra.add(panellSuperior, BorderLayout.NORTH);
        finestra.add(new JScrollPane(areaLog), BorderLayout.CENTER);

        finestra.setVisible(true);
    }

    private void iniciarServidor() {
        if (enMarxa) {
            return;
        }

        enMarxa = true;
        botoIniciar.setEnabled(false);

        escriureLog("=== SERVIDOR DE XAT INICIANT ===");
        escriureLog("Escoltant al port: " + PORT);
        escriureLog("Esperant clients...");
        escriureLog("---------------------------------");

        Thread filServidor = new Thread(this::escoltarClients, "Fil-Servidor-Xat");
        filServidor.start();
    }

    private void escoltarClients() {
        try (ServerSocket serverSocket = new ServerSocket(PORT)) {

            while (enMarxa) {
                Socket socketClient = serverSocket.accept();

                escriureLog("[+] Nou client connectat des de: "
                        + socketClient.getInetAddress().getHostAddress());

                ServidorGestorDelsClients gestor =
                        new ServidorGestorDelsClients(socketClient);

                clientsConnectats.add(gestor);

                Thread filClient = new Thread(gestor, "Gestor-client");
                filClient.start();
            }

        } catch (IOException e) {
            escriureLog("[ERROR] No s'ha pogut iniciar el servidor: " + e.getMessage());
        }
    }

    static void escriureLog(String missatge) {
        ServidorXat servidor = instancia;

        if (servidor == null || servidor.areaLog == null) {
            System.out.println(missatge);
            return;
        }

        SwingUtilities.invokeLater(() -> servidor.areaLog.append(missatge + "\n"));
    }

    static synchronized void broadcast(String missatge, ServidorGestorDelsClients origen) {
        for (ServidorGestorDelsClients client : clientsConnectats) {
            if (client != origen) {
                client.enviarMissatge(missatge);
            }
        }
    }

    static synchronized void eliminarClient(ServidorGestorDelsClients gestor) {
        clientsConnectats.remove(gestor);
    }
}