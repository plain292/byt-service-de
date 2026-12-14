package bytservice.backend;

public class Comment {
    private final int id;
    private final String message;
    private final int masterId;
    private final int requestId;

    public Comment(int id, String message, int masterId, int requestId) {
        this.id = id;
        this.message = message;
        this.masterId = masterId;
        this.requestId = requestId;
    }

    public int getId() {
        return id;
    }

    public String getMessage() {
        return message;
    }

    public int getMasterId() {
        return masterId;
    }

    public int getRequestId() {
        return requestId;
    }
}
