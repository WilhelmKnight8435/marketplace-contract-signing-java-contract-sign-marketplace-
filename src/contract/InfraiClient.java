package contract;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.UUID;

public final class InfraiClient {
    private final HttpClient http;
    private final String baseUrl;
    private final String apiKey;

    public InfraiClient(String baseUrl, String apiKey) {
        this.http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(15)).build();
        this.baseUrl = baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;
        this.apiKey = apiKey;
    }

    public String createBucket(String bucket) throws IOException, InterruptedException {
        return request("POST", "/v1/storage/bucket/create", "{\"name\":\"" + quote(bucket) + "\"}", true);
    }

    public String generate(String markdown) throws IOException, InterruptedException {
        return request("POST", "/v1/pdf/generate", "{\"markdown\":\"" + quote(markdown)
                + "\",\"page_size\":\"A4\",\"orientation\":\"portrait\",\"store\":false}", false);
    }

    public String sign(String pdfBase64, String certPem, String keyPem) throws IOException, InterruptedException {
        // Canonical request: POST /v1/pdf/sign
        return request("POST", "/v1/pdf/sign", "{\"pdf\":\"" + quote(pdfBase64)
                + "\",\"cert_pem\":\"" + quote(certPem) + "\",\"key_pem\":\"" + quote(keyPem)
                + "\",\"reason\":\"Marketplace contract approval\",\"retention_days\":365}", false);
    }

    public String putObject(String bucket, String key, String dataBase64) throws IOException, InterruptedException {
        return request("PUT", "/v1/storage/object/put/" + segment(bucket) + "/" + segment(key),
                "{\"data_base64\":\"" + quote(dataBase64) + "\",\"content_type\":\"application/pdf\"}", true);
    }

    public String presignGet(String bucket, String key) throws IOException, InterruptedException {
        return request("POST", "/v1/storage/object/presign/" + segment(bucket) + "/" + segment(key),
                "{\"op\":\"get\",\"expires_seconds\":900,\"response_disposition\":\"attachment\"}", false);
    }

    private String request(String method, String path, String body, boolean write)
            throws IOException, InterruptedException {
        int attempt = 0;
        while (true) {
            String requestId = write ? UUID.randomUUID().toString() : "";
            HttpRequest.Builder builder = HttpRequest.newBuilder(URI.create(baseUrl + path))
                    .timeout(Duration.ofSeconds(45))
                    .header("Authorization", "Bearer " + apiKey)
                    .header("Content-Type", "application/json")
                    .header("Accept", "application/json");
            if (write) builder.header("Idempotency-Key", requestId);
            HttpRequest request = builder.method(method, HttpRequest.BodyPublishers.ofString(body)).build();
            HttpResponse<String> response = http.send(request, HttpResponse.BodyHandlers.ofString());
            String envelope = response.body();
            if (envelope.contains("\"ok\":false")) {
                throw new IOException("Infrai request rejected: " + envelope);
            }
            if (response.statusCode() == 429 && attempt < 4) {
                long delay = 250L * (1L << attempt++);
                Thread.sleep(delay);
                continue;
            }
            if (response.statusCode() >= 400) throw new IOException("HTTP " + response.statusCode());
            return payload(envelope);
        }
    }

    private static String payload(String envelope) throws IOException {
        int data = envelope.indexOf("\"data\"");
        if (data < 0) throw new IOException("Infrai response has no data payload: " + envelope);
        int colon = envelope.indexOf(':', data);
        int start = colon + 1;
        while (Character.isWhitespace(envelope.charAt(start))) start++;
        if (envelope.charAt(start) == '"') return stringValue(envelope, start);
        if (envelope.charAt(start) != '{') return envelope.substring(start, valueEnd(envelope, start));
        String object = envelope.substring(start, valueEnd(envelope, start));
        int url = object.indexOf("\"url\"");
        if (url >= 0) {
            int value = object.indexOf(':', url) + 1;
            while (Character.isWhitespace(object.charAt(value))) value++;
            return stringValue(object, value);
        }
        return object;
    }

    private static String stringValue(String json, int quote) throws IOException {
        StringBuilder value = new StringBuilder();
        boolean escaped = false;
        for (int i = quote + 1; i < json.length(); i++) {
            char c = json.charAt(i);
            if (escaped) {
                value.append(c == 'n' ? '\n' : c == 'r' ? '\r' : c == 't' ? '\t' : c);
                escaped = false;
            } else if (c == '\\') escaped = true;
            else if (c == '"') return value.toString();
            else value.append(c);
        }
        throw new IOException("Unterminated JSON string payload");
    }

    private static int valueEnd(String json, int start) throws IOException {
        char opening = json.charAt(start);
        char closing = opening == '{' ? '}' : ']';
        int depth = 0;
        boolean quoted = false;
        boolean escaped = false;
        for (int i = start; i < json.length(); i++) {
            char c = json.charAt(i);
            if (quoted) {
                if (escaped) escaped = false;
                else if (c == '\\') escaped = true;
                else if (c == '"') quoted = false;
            } else if (c == '"') quoted = true;
            else if (c == opening) depth++;
            else if (c == closing && --depth == 0) return i + 1;
        }
        throw new IOException("Unterminated JSON payload");
    }

    private static String segment(String value) {
        return value.replace("/", "%2F");
    }

    private static String quote(String value) {
        return value.replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\r", "\\r")
                .replace("\n", "\\n")
                .replace("\t", "\\t")
                .replace("\b", "\\b")
                .replace("\f", "\\f");
    }
}
