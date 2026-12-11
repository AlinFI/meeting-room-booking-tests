package com.example.meetingrooms.support;

public enum HttpStatuses {
    OK(200, "OK"),
    CREATED(201, "Created"),
    BAD_REQUEST(400, "Bad Request"),
    NOT_FOUND(404, "Not Found"),
    METHOD_NOT_ALLOWED(405, "Method Not Allowed"),
    CONFLICT(409, "Conflict");

    private final int code;
    private final String reasonPhrase;

    HttpStatuses(int code, String reasonPhrase) {
        this.code = code;
        this.reasonPhrase = reasonPhrase;
    }

    public int code() {
        return code;
    }

    public static String describe(int code) {
        for (HttpStatuses status : values()) {
            if (status.code == code) {
                return code + " " + status.reasonPhrase;
            }
        }
        return Integer.toString(code);
    }
}
