package app.http;

import app.domain.DomainException;
import com.sun.net.httpserver.HttpExchange;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.Map;

public class Responses {
    private static final JsonMapper MAPPER = JsonMapper.builder().build();
    private Responses() {}
    public static void json(HttpExchange ex, int code, Object body) throws IOException {
        byte[] bytes = MAPPER.writeValueAsBytes(body);
        ex.getResponseHeaders().set("Content-type", "application/json; charset=utf-8");
        ex.sendResponseHeaders(code, bytes.length);
        try (OutputStream out = ex.getResponseBody()) {
            out.write(bytes);
        }
    }

    public static void error(HttpExchange ex, int code, String message) throws IOException{
        json(ex, code, Map.of("error", message));
    }

    public static void noContent(HttpExchange ex) throws IOException {
        ex.sendResponseHeaders(204, -1);
        ex.close();
    }

    public static String readBody(HttpExchange ex) throws  IOException {
        try (var is = ex.getRequestBody()) {
            return new String(is.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    public static JsonNode parseJson(String body) {
        if (body == null || body.isBlank()) throw new BadRequest("EMPTY_BODY");
        try {
            JsonNode node = MAPPER.readTree(body);
            if (node == null || node.isNull()) throw new BadRequest("EMPTY_BODY");
            return node;
        } catch (BadRequest e) {
            throw e;
        } catch (tools.jackson.core.JacksonException e) {
            throw new BadRequest("INVALID_JSON");
        }
    }

    public static void handleDomain(HttpExchange ex, DomainException e) throws IOException {
        int status = HttpStatusMapper.toStatus(e.getCode());
        error(ex, status, e.getMessage());
    }
}
