package com.andycknight.joblog.jobapplication.unit;

import com.andycknight.joblog.jobapplication.JobAdvertUrlFetcher;
import com.andycknight.joblog.TestcontainersConfiguration;
import org.jsoup.Connection;
import org.jsoup.HttpStatusException;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.MockedStatic;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

import java.io.IOException;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.jupiter.params.provider.Arguments.arguments;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.intThat;
import static org.mockito.Mockito.RETURNS_SELF;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@Import(TestcontainersConfiguration.class)
@SpringBootTest
class JobAdvertUrlFetcherTest {

    private MockedStatic<Jsoup> jsoup;

    @Autowired
    private JobAdvertUrlFetcher fetcher;

    @BeforeEach
    void mockJsoup() {
        jsoup = mockStatic(Jsoup.class);
    }

    @AfterEach
    void closeJsoupMock() {
        jsoup.close();
    }

    private void assertRejectedWithoutRequest(String url, String expectedMessage) {
        assertThatThrownBy(() -> fetcher.fetch(url))
                .isInstanceOf(IOException.class)
                .hasMessage(expectedMessage);
        jsoup.verify(() -> Jsoup.connect(anyString()), never());
    }

    static Stream<Arguments> invalidUrls() {
        return Stream.of(
                arguments("space in path", "http://1.1.1.1/jobs with space"),
                arguments("unclosed IPv6 bracket", "http://[::1/")
        );
    }

    @ParameterizedTest(name = "{0}: {1}")
    @MethodSource("invalidUrls")
    void fetchRejectsMalformedUrls(String description, String url) {
        assertRejectedWithoutRequest(url, "Invalid URL");
    }

    static Stream<Arguments> disallowedUrls() {
        return Stream.of(
                // Scheme
                arguments("no scheme", "1.1.1.1/jobs/123"),
                arguments("ftp", "ftp://1.1.1.1/file"),
                arguments("file", "file:///etc/passwd"),
                arguments("jar", "jar:http://1.1.1.1/a.jar!/"),
                arguments("gopher", "gopher://1.1.1.1/"),
                arguments("javascript", "javascript:alert(1)"),

                // User info
                arguments("user info", "http://user@1.1.1.1/"),
                arguments("user info with password", "http://user:pass@1.1.1.1/"),
                arguments("user info disguising host", "http://1.1.1.1@127.0.0.1/"),

                // Host
                arguments("missing host", "http:///path"),

                // Port
                arguments("port 8080", "http://1.1.1.1:8080/"),
                arguments("port 22", "https://1.1.1.1:22/"),
                arguments("port 6379 (Redis)", "http://1.1.1.1:6379/")
        );
    }

    @ParameterizedTest(name = "{0}: {1}")
    @MethodSource("disallowedUrls")
    void fetchRejectsDisallowedSchemesUserInfoHostsAndPorts(String description, String url) {
        assertRejectedWithoutRequest(url, "URL not allowed");
    }

    static Stream<Arguments> internalDestinations() {
        return Stream.of(
                arguments("IPv4 loopback", "http://127.0.0.1/"),
                arguments("IPv4 loopback range", "http://127.1.2.3/"),
                arguments("localhost", "http://localhost/"),
                arguments("IPv6 loopback", "http://[::1]/"),
                arguments("IPv4-mapped IPv6 loopback", "http://[::ffff:127.0.0.1]/"),
                arguments("IPv4 any-local", "http://0.0.0.0/"),
                arguments("IPv6 any-local", "http://[::]/"),
                arguments("private 10/8", "http://10.0.0.1/"),
                arguments("private 172.16/12 (start)", "http://172.16.0.1/"),
                arguments("private 172.16/12 (end)", "http://172.31.255.255/"),
                arguments("private 192.168/16", "http://192.168.0.1/admin"),
                arguments("cloud metadata endpoint", "http://169.254.169.254/latest/meta-data/"),
                arguments("IPv6 link-local", "http://[fe80::1]/"),
                arguments("IPv4 multicast", "http://224.0.0.1/"),
                arguments("IPv6 multicast", "http://[ff02::1]/"),
                arguments("upper-case scheme", "HTTP://127.0.0.1/"),
                arguments("127.0.0.1 as a decimal number", "http://2130706433/")
        );
    }

    @ParameterizedTest(name = "{0}: {1}")
    @MethodSource("internalDestinations")
    void fetchRejectsInternalDestinations(String description, String url) {
        assertRejectedWithoutRequest(url, "URL not allowed");
    }

    /**
     * Internal ranges that Java's built-in InetAddress checks don't flag.
     */
    static Stream<Arguments> internalRangesMissedByJavaBuiltIns() {
        return Stream.of(
                arguments("IPv6 unique local (fc00::/7)", "http://[fd00::1]/"),
                arguments("IPv6 unique local (fc00::/7)", "http://[fc00::1]/"),
                arguments("IPv4 shared address space (100.64/10)", "http://100.64.0.1/"),
                arguments("IPv4 shared address space (100.64/10)", "http://100.100.100.200/latest/meta-data/")
        );
    }

    @ParameterizedTest(name = "{0}: {1}")
    @MethodSource("internalRangesMissedByJavaBuiltIns")
    void fetchRejectsInternalRangesMissedByJavaBuiltIns(String description, String url) {
        assertRejectedWithoutRequest(url, "URL not allowed");
    }

    // ---------------------------------------------------------------------
    // Successful fetches, redirects and responses, using the Jsoup mock
    // ---------------------------------------------------------------------

    private static final String START_URL = "https://1.1.1.1/jobs/123";

    private static Connection respondingWith(int status, String location, Document body) throws IOException {
        Connection.Response response = mock(Connection.Response.class);
        when(response.statusCode()).thenReturn(status);
        if (location != null) when(response.header("Location")).thenReturn(location);
        if (body != null) when(response.parse()).thenReturn(body);

        Connection connection = mock(Connection.class, RETURNS_SELF);
        when(connection.execute()).thenReturn(response);
        return connection;
    }

    private static Document page(String title) {
        Document doc = Document.createShell(START_URL);
        doc.title(title);
        return doc;
    }

    private static Connection ok(Document body) throws IOException {
        return respondingWith(200, null, body);
    }

    private static Connection redirectTo(String location) throws IOException {
        return respondingWith(302, location, null);
    }

    static Stream<Arguments> publicUrls() {
        return Stream.of(
                arguments("https://1.1.1.1/jobs/123"),
                arguments("http://1.1.1.1/jobs/123"),
                arguments("HTTPS://1.1.1.1/jobs/123"),
                arguments("https://1.1.1.1:443/jobs/123"),
                arguments("http://1.1.1.1:80/jobs/123"),
                arguments("https://[2606:4700:4700::1111]/jobs/123")
        );
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("publicUrls")
    void fetchReturnsParsedDocumentForPublicUrl(String url) throws Exception {
        Document expected = page("Example Developer");
        Connection connection = ok(expected);
        jsoup.when(() -> Jsoup.connect(anyString())).thenReturn(connection);

        assertThat(fetcher.fetch(url)).isSameAs(expected);
        jsoup.verify(() -> Jsoup.connect(url));
    }

    @Test
    void fetchDisablesAutomaticRedirectsAndSetsLimits() throws Exception {
        Connection connection = ok(page("Example Developer"));
        jsoup.when(() -> Jsoup.connect(START_URL)).thenReturn(connection);

        fetcher.fetch(START_URL);

        verify(connection).followRedirects(false);
        verify(connection).timeout(intThat(ms -> ms > 0));           // 0 would mean no timeout
        verify(connection).maxBodySize(intThat(bytes -> bytes > 0)); // 0 would mean unlimited
    }

    static Stream<Arguments> safeRedirects() {
        return Stream.of(
                arguments("absolute path", "/careers/123", "https://1.1.1.1/careers/123"),
                arguments("relative path", "careers/123", "https://1.1.1.1/jobs/careers/123"),
                arguments("another public host", "https://8.8.8.8/job", "https://8.8.8.8/job"),
                arguments("protocol-relative", "//8.8.8.8/job", "https://8.8.8.8/job")
        );
    }

    @ParameterizedTest(name = "{0}: {1}")
    @MethodSource("safeRedirects")
    void fetchFollowsRedirectToPublicUrl(String description, String location, String expectedUrl) throws Exception {
        Document expected = page("Example Developer");
        Connection redirect = redirectTo(location);
        Connection target = ok(expected);
        jsoup.when(() -> Jsoup.connect(START_URL)).thenReturn(redirect);
        jsoup.when(() -> Jsoup.connect(expectedUrl)).thenReturn(target);

        assertThat(fetcher.fetch(START_URL)).isSameAs(expected);
    }

    static Stream<Arguments> redirectsToBlockedTargets() {
        return Stream.of(
                arguments("cloud metadata endpoint", "http://169.254.169.254/latest/meta-data/"),
                arguments("IPv4 loopback", "http://127.0.0.1/admin"),
                arguments("localhost", "http://localhost/"),
                arguments("IPv6 loopback", "http://[::1]/"),
                arguments("private network", "http://10.0.0.1/"),
                arguments("protocol-relative loopback", "//127.0.0.1/"),
                arguments("file scheme", "file:///etc/passwd"),
                arguments("disallowed port", "https://1.1.1.1:8080/"),
                arguments("user info", "https://user@1.1.1.1/")
        );
    }

    @ParameterizedTest(name = "{0}: {1}")
    @MethodSource("redirectsToBlockedTargets")
    void fetchBlocksRedirectToUnsafeTargetWithoutRequestingIt(String description, String location) throws Exception {
        Connection redirect = redirectTo(location);
        jsoup.when(() -> Jsoup.connect(START_URL)).thenReturn(redirect);

        assertThatThrownBy(() -> fetcher.fetch(START_URL))
                .isInstanceOf(IOException.class)
                .hasMessage("URL not allowed");
        jsoup.verify(() -> Jsoup.connect(anyString()), times(1)); // only the starting URL
    }

    @Test
    void fetchFollowsUpToFiveRedirects() throws Exception {
        Connection redirect = redirectTo("/next");
        Document expected = page("Example Developer");
        Connection target = ok(expected);
        jsoup.when(() -> Jsoup.connect(anyString()))
                .thenReturn(redirect, redirect, redirect, redirect, redirect, target);

        assertThat(fetcher.fetch(START_URL)).isSameAs(expected);
        jsoup.verify(() -> Jsoup.connect(anyString()), times(6));
    }

    @Test
    void fetchGivesUpAfterTooManyRedirects() throws Exception {
        Connection redirect = redirectTo("/next");
        jsoup.when(() -> Jsoup.connect(anyString())).thenReturn(redirect);

        assertThatThrownBy(() -> fetcher.fetch(START_URL))
                .isInstanceOf(IOException.class)
                .hasMessage("Fetch failed");
        jsoup.verify(() -> Jsoup.connect(anyString()), times(6)); // first request + 5 redirects
    }

    @Test
    void fetchFailsOnRedirectWithoutLocationHeader() throws Exception {
        Connection redirectWithoutLocation = respondingWith(302, null, null);
        jsoup.when(() -> Jsoup.connect(START_URL)).thenReturn(redirectWithoutLocation);

        assertThatThrownBy(() -> fetcher.fetch(START_URL))
                .isInstanceOf(IOException.class)
                .hasMessage("Fetch failed");
    }

    @ParameterizedTest(name = "HTTP {0}")
    @ValueSource(ints = {201, 204, 400, 403, 404, 500, 503})
    void fetchFailsOnNon200Response(int status) throws Exception {
        Connection connection = respondingWith(status, null, null);
        jsoup.when(() -> Jsoup.connect(START_URL)).thenReturn(connection);

        assertThatThrownBy(() -> fetcher.fetch(START_URL))
                .isInstanceOfSatisfying(HttpStatusException.class,
                        e -> assertThat(e.getStatusCode()).isEqualTo(status));
    }
}