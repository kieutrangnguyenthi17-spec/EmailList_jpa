package murach.service.impl;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

public class GoogleAppsScriptEmail {

    private static final HttpClient CLIENT = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(15))
            .followRedirects(HttpClient.Redirect.NORMAL)
            .build();

    public static void sendWelcomeEmail(
            String to,
            String firstName,
            String lastName
    ) throws IOException, InterruptedException {

        String url = System.getenv("EMAIL_WEB_APP_URL");
        String secret = System.getenv("EMAIL_SECRET");

        if (url == null || url.isBlank()) {
            throw new IOException("Missing EMAIL_WEB_APP_URL");
        }

        if (secret == null || secret.isBlank()) {
            throw new IOException("Missing EMAIL_SECRET");
        }

        String json = "{"
                + "\"secret\":\"" + escapeJson(secret) + "\","
                + "\"email\":\"" + escapeJson(to) + "\","
                + "\"firstName\":\"" + escapeJson(firstName) + "\","
                + "\"lastName\":\"" + escapeJson(lastName) + "\""
                + "}";

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .timeout(Duration.ofSeconds(30))
                .header("Content-Type", "application/json; charset=UTF-8")
                .POST(HttpRequest.BodyPublishers.ofString(json))
                .build();

        CompletableFuture<HttpResponse<String>> pending = CLIENT.sendAsync(
                request,
                HttpResponse.BodyHandlers.ofString()
        );
        HttpResponse<String> response;
        try {
            // Bound the complete operation, including redirects and response body.
            response = pending.get(35, TimeUnit.SECONDS);
        } catch (TimeoutException e) {
            pending.cancel(true);
            throw new IOException("No complete response from Google Apps Script within 35 seconds. "
                    + "Delivery status is unknown; check Apps Script executions.", e);
        } catch (ExecutionException e) {
            Throwable cause = e.getCause();
            if (cause instanceof IOException) {
                throw (IOException) cause;
            }
            throw new IOException("Google Apps Script request failed: " + cause, cause);
        } catch (InterruptedException e) {
            pending.cancel(true);
            throw e;
        }

        System.out.println("[EMAIL] Google Apps Script response HTTP " + response.statusCode());

        if (response.statusCode() != 200
                || !response.body().contains("\"success\":true")) {
            throw new IOException(
                    "Google Apps Script email failed. HTTP "
                    + response.statusCode()
                    + ": " + response.body()
            );
        }
    }

    private static String escapeJson(String value) {
        if (value == null) {
            return "";
        }

        return value
                .replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\n", "\\n")
                .replace("\r", "\\r")
                .replace("\t", "\\t");
    }
}
