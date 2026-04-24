package servidor;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.Socket;

/**
 * GESTOR DE CLIENT AMB SUPORT PER AL SERVIDOR SWING
 */
public class ServidorGestorDelsClients implements Runnable {

    private Socket socket;
    private BufferedReader entrada;
    private PrintWriter sortida;
    private String nomUsuari;

    public ServidorGestorDelsClients(Socket socket) {
        this.socket = socket;

        try {
            entrada = new BufferedReader(new InputStreamReader(socket.getInputStream()));
            sortida = new PrintWriter(socket.getOutputStream(), true);
        } catch (IOException e) {
            ServidorXat.escriureLog("[ERROR] No s'han pogut crear els fluxos: " + e.getMessage());
        }
    }

    @Override
    public void run() {
        try {
            sortida.println("Benvingut/da al xat! Escriu el teu nom:");
            nomUsuari = entrada.readLine();

            if (nomUsuari == null || nomUsuari.trim().isEmpty()) {
                nomUsuari = "Usuari sense nom";
            }

            ServidorXat.escriureLog("[+] L'usuari '" + nomUsuari + "' s'ha unit al xat.");
            ServidorXat.broadcast("*** " + nomUsuari + " s'ha unit al xat ***", this);

            sortida.println("Connectat/da! Ja pots escriure missatges.");

            String missatgeRebut;

            while ((missatgeRebut = entrada.readLine()) != null) {

                if (missatgeRebut.equalsIgnoreCase("sortir")) {
                    break;
                }

                String missatgeFormatat = "[" + nomUsuari + "]: " + missatgeRebut;

                ServidorXat.escriureLog(missatgeFormatat);
                ServidorXat.broadcast(missatgeFormatat, this);
            }

        } catch (IOException e) {
            ServidorXat.escriureLog("[-] Connexió perduda amb: " + nomUsuari);
        } finally {
            desconnectar();
        }
    }

    public void enviarMissatge(String missatge) {
        if (sortida != null) {
            sortida.println(missatge);
        }
    }

    private void desconnectar() {
        try {
            ServidorXat.eliminarClient(this);

            if (nomUsuari != null) {
                ServidorXat.broadcast("*** " + nomUsuari + " ha sortit del xat ***", this);
                ServidorXat.escriureLog("[-] L'usuari '" + nomUsuari + "' s'ha desconnectat.");
            }

            if (socket != null) {
                socket.close();
            }

        } catch (IOException e) {
            ServidorXat.escriureLog("[ERROR] Tancant socket: " + e.getMessage());
        }
    }
}