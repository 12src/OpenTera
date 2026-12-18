package opentera.util;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;

public class NetworkUtils {
    public static HttpURLConnection open(String url) throws IOException {
        HttpURLConnection connection = (HttpURLConnection) new URL(url).openConnection();
        connection.setRequestProperty("User-Agent",
                "Mozilla/5.0 (X11; Linux x86_64; rv:151.0) Gecko/20100101 Firefox/151.0");
        connection.setConnectTimeout(8000);
        connection.setReadTimeout(8000);
        return connection;
    }

    public static String read(InputStream stream) throws IOException {
        StringBuilder result = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) result.append(line);
        }
        return result.toString();
    }

    public static String get(String url) throws IOException {
        return read(open(url).getInputStream());
    }

    public static String get(String url, String authorization) throws IOException {
        HttpURLConnection connection = open(url);
        connection.setRequestProperty("Authorization", authorization);
        return read(connection.getInputStream());
    }

    public static String post(String url, String contentType, String body) throws IOException {
        HttpURLConnection connection = open(url);
        connection.setRequestMethod("POST");
        connection.setRequestProperty("Accept", "application/json");
        connection.setRequestProperty("Content-Type", contentType);
        connection.setDoOutput(true);
        try (OutputStream stream = connection.getOutputStream()) {
            stream.write(body.getBytes(StandardCharsets.UTF_8));
        }
        InputStream error = connection.getResponseCode() >= 400 ? connection.getErrorStream() : null;
        return read(error != null ? error : connection.getInputStream());
    }
}
