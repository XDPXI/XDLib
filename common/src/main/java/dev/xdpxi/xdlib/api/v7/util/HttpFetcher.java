package dev.xdpxi.xdlib.api.v7.util;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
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
   * Creates a fetcher backed by the JDK {@link HttpClient}. It refuses non-HTTPS URLs, follows
   * redirects and sends only the given User-Agent.
   *
   * @param userAgent the User-Agent header value; use a generic client name
   */
  static HttpFetcher https(String userAgent) {
    Objects.requireNonNull(userAgent, "userAgent");
    return url -> {
      if (!url.startsWith("https://")) throw new IOException("Refusing non-HTTPS URL " + url);
      try {
        HttpClient client =
            HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(20))
                .followRedirects(HttpClient.Redirect.NORMAL)
                .build();
        HttpRequest request =
            HttpRequest.newBuilder(URI.create(url))
                .timeout(Duration.ofSeconds(60))
                .header("User-Agent", userAgent)
                .GET()
                .build();
        HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() != 200) {
          throw new IOException("HTTP " + response.statusCode() + " from " + url);
        }
        return response.body();
      } catch (InterruptedException e) {
        Thread.currentThread().interrupt();
        throw new IOException("Interrupted fetching " + url, e);
      }
    };
  }
}
