package io.legohunter.imaging.flickr.impl;

import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.URI;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class FlickrOriginalDownloaderTest {
    private HttpServer server;
    private String baseUrl;

    @BeforeEach
    void setUp() throws IOException {
        server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        server.createContext("/original.jpg", exchange -> {
            byte[] body = new byte[]{1, 2, 3, 4, 5};
            exchange.sendResponseHeaders(200, body.length);
            exchange.getResponseBody().write(body);
            exchange.close();
        });
        server.createContext("/missing.jpg", exchange -> {
            exchange.sendResponseHeaders(404, -1);
            exchange.close();
        });
        server.start();
        baseUrl = "http://127.0.0.1:" + server.getAddress().getPort();
    }

    @AfterEach
    void tearDown() {
        server.stop(0);
    }

    @Test
    void download_returnsTheBytesAsServed() throws IOException {
        FlickrOriginalDownloader downloader = new FlickrOriginalDownloader(address -> true, 1024);

        assertThat(downloader.download(baseUrl + "/original.jpg")).containsExactly(1, 2, 3, 4, 5);
    }

    @Test
    void download_refusesAFileLargerThanTheLimit() {
        FlickrOriginalDownloader downloader = new FlickrOriginalDownloader(address -> true, 4);

        assertThatThrownBy(() -> downloader.download(baseUrl + "/original.jpg"))
                .isInstanceOf(IOException.class)
                .hasMessageContaining("larger than the limit");
    }

    @Test
    void download_failsOnAnAnswerThatIsNotOk() {
        FlickrOriginalDownloader downloader = new FlickrOriginalDownloader(address -> true, 1024);

        assertThatThrownBy(() -> downloader.download(baseUrl + "/missing.jpg"))
                .isInstanceOf(IOException.class)
                .hasMessageContaining("status [404]");
    }

    @Test
    void download_refusesAnAddressThatIsNotAFlickrFileHost() {
        FlickrOriginalDownloader downloader = new FlickrOriginalDownloader();

        assertThatThrownBy(() -> downloader.download(baseUrl + "/original.jpg"))
                .isInstanceOf(IOException.class)
                .hasMessageContaining("not a Flickr file host");
    }

    @Test
    void onlyHttpsAddressesOnFlickrFileHostsAreAllowed() {
        assertThat(FlickrOriginalDownloader.isFlickrFileHost(
                URI.create("https://live.staticflickr.com/65535/49062965742_0123456789_o.jpg"))).isTrue();
        assertThat(FlickrOriginalDownloader.isFlickrFileHost(
                URI.create("http://live.staticflickr.com/65535/49062965742_0123456789_o.jpg"))).isFalse();
        assertThat(FlickrOriginalDownloader.isFlickrFileHost(
                URI.create("https://staticflickr.com.example.org/o.jpg"))).isFalse();
        assertThat(FlickrOriginalDownloader.isFlickrFileHost(URI.create("file:///etc/hosts"))).isFalse();
    }
}
