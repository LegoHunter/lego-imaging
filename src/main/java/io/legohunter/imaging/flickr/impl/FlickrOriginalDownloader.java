package io.legohunter.imaging.flickr.impl;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Locale;
import java.util.function.Predicate;

/**
 * Downloads the original file of a Flickr photo: the bytes exactly as they were uploaded.
 *
 * <p>The address comes from the {@code url_o} extra of a signed listing, so it already carries the photo's
 * original secret and needs no signature of its own. Only Flickr's own file hosts are fetched, and a file larger
 * than the limit is refused rather than read into memory.
 *
 * <p>Registered as a bean by {@code FlickrConfiguration}, not by component scanning: services import the Flickr
 * classes by name, and a scanned class they do not list would be missing at start-up.
 */
public class FlickrOriginalDownloader {
    static final long DEFAULT_MAX_BYTES = 64L * 1024 * 1024;
    private static final Duration CONNECT_TIMEOUT = Duration.ofSeconds(10);
    private static final Duration REQUEST_TIMEOUT = Duration.ofSeconds(120);
    private static final String FLICKR_FILE_HOST_SUFFIX = ".staticflickr.com";

    private final HttpClient httpClient;
    private final Predicate<URI> allowedAddress;
    private final long maxBytes;

    public FlickrOriginalDownloader() {
        this(FlickrOriginalDownloader::isFlickrFileHost, DEFAULT_MAX_BYTES);
    }

    FlickrOriginalDownloader(Predicate<URI> allowedAddress, long maxBytes) {
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(CONNECT_TIMEOUT)
                .followRedirects(HttpClient.Redirect.NEVER)
                .build();
        this.allowedAddress = allowedAddress;
        this.maxBytes = maxBytes;
    }

    public byte[] download(String originalUrl) throws IOException {
        URI address;
        try {
            address = URI.create(originalUrl);
        } catch (RuntimeException e) {
            throw new IOException("Original photo address is not a valid address", e);
        }
        if (!allowedAddress.test(address)) {
            throw new IOException("Original photo address is not a Flickr file host: [%s]".formatted(address.getHost()));
        }

        HttpRequest request = HttpRequest.newBuilder(address)
                .timeout(REQUEST_TIMEOUT)
                .GET()
                .build();
        HttpResponse<InputStream> response;
        try {
            response = httpClient.send(request, HttpResponse.BodyHandlers.ofInputStream());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IOException("Interrupted while downloading the original photo", e);
        }

        try (InputStream body = response.body()) {
            if (response.statusCode() != 200) {
                throw new IOException("Original photo download answered status [%s]".formatted(response.statusCode()));
            }
            return readWithinLimit(body);
        }
    }

    private byte[] readWithinLimit(InputStream body) throws IOException {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        byte[] buffer = new byte[64 * 1024];
        long total = 0;
        int read;
        while ((read = body.read(buffer)) != -1) {
            total += read;
            if (total > maxBytes) {
                throw new IOException("Original photo is larger than the limit of [%s] bytes".formatted(maxBytes));
            }
            bytes.write(buffer, 0, read);
        }
        return bytes.toByteArray();
    }

    static boolean isFlickrFileHost(URI address) {
        String host = address.getHost();
        return "https".equalsIgnoreCase(address.getScheme())
                && host != null
                && host.toLowerCase(Locale.ROOT).endsWith(FLICKR_FILE_HOST_SUFFIX);
    }
}
