import java.io.Serializable;

public class Request implements Serializable {
    private static final long serialVersionUID = 1L;
    public final String type;
    public final Object data;

    public Request(String type, Object data) {
        this.type = type;
        this.data = data;
    }

    public Request(String type) {
        this(type, null);
    }
}
