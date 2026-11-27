import java.time.LocalDate;
import java.time.LocalTime;
import java.util.concurrent.CountDownLatch;

public class TestClients {
    public static void main(String[] args) throws Exception {
        String host = args.length > 0 ? args[0] : "localhost";
        LocalDate day = LocalDate.now().plusDays(30);
        String[][] users = {
                {"admin@ensa.ma", "admin123"},
                {"hajar@ensa.ma", "user123"},
                {"sara@ensa.ma", "user123"}
        };
        CountDownLatch ready = new CountDownLatch(users.length);
        CountDownLatch go = new CountDownLatch(1);
        Thread[] threads = new Thread[users.length];
        for (int i = 0; i < users.length; i++) {
            final String[] u = users[i];
            final int idx = i;
            threads[i] = new Thread(() -> {
                try {
                    ReservationClient c = new ReservationClient(host, ReservationServer.PORT);
                    c.connect();
                    Response login = c.send(new Request("LOGIN", u));
                    System.out.println("Client " + idx + " login : " + login.success + " - " + login.message);
                    ready.countDown();
                    go.await();
                    Reservation r = new Reservation();
                    r.idSalle = 1;
                    r.date = day;
                    r.heureDebut = LocalTime.of(14, 0);
                    r.heureFin = LocalTime.of(16, 0);
                    r.motif = "Test concurrent client " + idx;
                    Response res = c.send(new Request("ADD_RESERVATION", r));
                    System.out.println("Client " + idx + " réservation : " + res.success + " - " + res.message);
                    c.close();
                } catch (Exception e) {
                    System.out.println("Client " + idx + " erreur : " + e.getMessage());
                }
            });
            threads[i].start();
        }
        ready.await();
        go.countDown();
        for (Thread t : threads) {
            t.join();
        }
    }
}
