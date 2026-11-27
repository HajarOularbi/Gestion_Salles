import java.io.Serializable;

public class Response implements Serializable {
    private static final long serialVersionUID = 1L;
    public final boolean success;
    public final String message;
    public final Object data;

    public Response(boolean success, String message, Object data) {
        this.success = success;
        this.message = message;
        this.data = data;
    }

    public static Response ok(String message, Object data) {
        return new Response(true, message, data);
    }

    public static Response error(String message) {
        return new Response(false, message, null);
    }
}
