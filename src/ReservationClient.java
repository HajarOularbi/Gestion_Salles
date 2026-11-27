import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.InetSocketAddress;
import java.net.Socket;

public class ReservationClient {
    private final String host;
    private final int port;
    private Socket socket;
    private ObjectOutputStream out;
    private ObjectInputStream in;
    private String[] credentials;

    public ReservationClient(String host, int port) {
        this.host = host;
        this.port = port;
    }

    public synchronized void connect() throws IOException {
        close();
        Socket s = new Socket();
        s.connect(new InetSocketAddress(host, port), 3000);
        s.setSoTimeout(15000);
        out = new ObjectOutputStream(s.getOutputStream());
        out.flush();
        in = new ObjectInputStream(s.getInputStream());
        socket = s;
    }

    public synchronized Response send(Request req) throws IOException {
        if (req.type.equals("LOGIN")) {
            credentials = (String[]) req.data;
        }
        try {
            return exchange(req);
        } catch (IOException first) {
            try {
                connect();
                if (credentials != null && !req.type.equals("LOGIN")) {
                    Response login = exchange(new Request("LOGIN", credentials));
                    if (!login.success) {
                        throw new IOException("Reconnexion refusée : " + login.message);
                    }
                }
                return exchange(req);
            } catch (IOException second) {
                close();
                throw new IOException("Connexion au serveur perdue : " + second.getMessage(), second);
            }
        }
    }

    private Response exchange(Request req) throws IOException {
        if (socket == null || socket.isClosed()) {
            throw new IOException("Non connecté");
        }
        try {
            out.writeObject(req);
            out.flush();
            out.reset();
            return (Response) in.readObject();
        } catch (ClassNotFoundException e) {
            throw new IOException(e);
        }
    }

    public synchronized void close() {
        try {
            if (socket != null) {
                socket.close();
            }
        } catch (IOException ignored) {
        }
        socket = null;
    }
}
