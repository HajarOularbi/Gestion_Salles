import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class ReservationServer {
    public static final int PORT = 5000;

    public static void main(String[] args) throws IOException {
        ExecutorService pool = Executors.newCachedThreadPool();
        try (ServerSocket server = new ServerSocket(PORT)) {
            System.out.println("Serveur démarré sur le port " + PORT);
            FileManager.log("serveur", "DEMARRAGE", "port " + PORT);
            while (true) {
                Socket client = server.accept();
                pool.execute(new ClientHandler(client));
            }
        } finally {
            pool.shutdown();
        }
    }
}
