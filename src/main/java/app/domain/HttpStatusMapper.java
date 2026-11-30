package app.domain;

import app.domain.ErrorCode;

public class HttpStatusMapper {
    private HttpStatusMapper(){}

    public static int toStatus(ErrorCode code){
        return switch (code){
            case NOT_FOUND -> 404;
            case CONFLICT -> 409;
            case BAD_REQUEST -> 400;
        };
    }
}
