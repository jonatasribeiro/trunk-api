package br.com.fintree.b3;

public class B3AccessException extends RuntimeException {

    public final String code;
    public final int status;

    public B3AccessException(String code, int status, String message) {
        super(message);
        this.code = code;
        this.status = status;
    }
}
