package dev.xdpxi.xdlib.api.v7.util;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.Objects;

/**
 * Fetches text over HTTPS. Declared as an interface so callers can inject a fake in tests and never
 * touch the network.
 */
@FunctionalInterface
public interface HttpFetcher {
  /**
   * Performs a GET request.
   *
   * @return the response body
   * @throws IOException on a non-HTTPS URL, a non-200 status, or a transport failure
   */
  String get(String url) throws IOException;

  /**
   * Creates a fetcher backed by {@link HttpURLConnection}, which exists on Java 8. It refuses
   * non-HTTPS URLs, follows redirects and sends only the given User-Agent.
   *
   * @param userAgent the User-Agent header value; use a generic client name
   */
  static HttpFetcher https(String userAgent) {
    Objects.requireNonNull(userAgent, "userAgent");
    return url -> {
      if (!url.startsWith("https://")) throw new IOException("Refusing non-HTTPS URL " + url);
      HttpURLConnection connection = (HttpURLConnection) new URL(url).openConnection();
      try {
        connection.setConnectTimeout(20_000);
        connection.setReadTimeout(60_000);
        connection.setInstanceFollowRedirects(true);
        connection.setRequestProperty("User-Agent", userAgent);
        connection.setRequestMethod("GET");
        int status = connection.getResponseCode();
        if (status != 200) {
          throw new IOException("HTTP " + status + " from " + url);
        }
        try (InputStream in = connection.getInputStream()) {
          ByteArrayOutputStream out = new ByteArrayOutputStream();
          byte[] buffer = new byte[8192];
          int n;
          while ((n = in.read(buffer)) != -1) out.write(buffer, 0, n);
          return new String(out.toByteArray(), StandardCharsets.UTF_8);
        }
      } finally {
        connection.disconnect();
      }
    };
  }
}
