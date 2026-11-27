import java.awt.Component;
import java.util.concurrent.Callable;
import java.util.function.Consumer;
import javax.swing.JOptionPane;
import javax.swing.SwingWorker;

public class Async {
    public static void run(Component parent, Callable<Response> task, Consumer<Response> onDone) {
        new SwingWorker<Response, Void>() {
            @Override
            protected Response doInBackground() throws Exception {
                return task.call();
            }

            @Override
            protected void done() {
                try {
                    onDone.accept(get());
                } catch (Exception e) {
                    Throwable t = e.getCause() != null ? e.getCause() : e;
                    JOptionPane.showMessageDialog(parent, t.getMessage(), "Erreur de connexion",
                            JOptionPane.ERROR_MESSAGE);
                }
            }
        }.execute();
    }
}
