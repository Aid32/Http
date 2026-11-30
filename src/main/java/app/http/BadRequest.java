package app.http;

public class BadRequest extends RuntimeException{
    private final String code;
    public BadRequest(String code){
        super(code);
        this.code = code;
    }

    public String getCode() {
        return code;
    }
}
