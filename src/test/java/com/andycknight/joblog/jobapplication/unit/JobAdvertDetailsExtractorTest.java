package com.andycknight.joblog.jobapplication.unit;

import com.andycknight.joblog.jobapplication.*;
import org.jsoup.Jsoup;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Answers;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.ai.chat.client.ChatClient;

import java.io.IOException;
import java.net.SocketTimeoutException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class JobAdvertDetailsExtractorTest {

    private static final String ADVERT_URL = "https://example.andycknight.com/jobs/123";

    @Mock
    JobAdvertUrlFetcher jobAdvertUrlFetcher;

    // Deep stubs let us stub the fluent chain prompt().system().user().call().entity() in one go.
    @Mock(answer = Answers.RETURNS_DEEP_STUBS)
    ChatClient chatClient;

    @Mock
    ChatClient.Builder chatClientBuilder;

    JobAdvertDetailsExtractor extractor;

    @BeforeEach
    void setUp() {
        when(chatClientBuilder.build()).thenReturn(chatClient);
        extractor = new JobAdvertDetailsExtractor(chatClientBuilder, jobAdvertUrlFetcher);
    }

    @Test
    void returnsDetailsExtractedByTheModel() throws IOException {
        when(jobAdvertUrlFetcher.fetch(ADVERT_URL))
                .thenReturn(Jsoup.parse("<html><body><h1>Software Engineer</h1><p>Acme Ltd</p></body></html>"));

        JobAdvertDetails expected = new JobAdvertDetails(
                "Acme Ltd",
                null,
                "Software Engineer",
                "London",
                JobApplicationWorkplaceType.HYBRID,
                JobApplicationEmploymentType.PERMANENT
        );

        when(chatClient.prompt()
                .system(anyString())
                .user(anyString())
                .call()
                .entity(JobAdvertDetails.class))
                .thenReturn(expected);

        assertThat(extractor.extract(ADVERT_URL)).isEqualTo(expected);
    }

    @Test
    void sendsVisiblePageTextRatherThanHtmlToTheModel() throws IOException {
        when(jobAdvertUrlFetcher.fetch(ADVERT_URL)).thenReturn(Jsoup.parse("""
                <html><body>
                  <h1>Software Engineer</h1>
                  <p>Acme <b>Ltd</b></p>
                  <script>trackPageView();</script>
                </body></html>
                """));

        JobAdvertDetails expected = new JobAdvertDetails(
                "Acme Ltd",
                null,
                "Software Engineer",
                "London",
                null,
                null
        );

        when(chatClient.prompt()
                .system(anyString())
                .user("Software Engineer Acme Ltd")
                .call()
                .entity(JobAdvertDetails.class))
                .thenReturn(expected);

        assertThat(extractor.extract(ADVERT_URL)).isEqualTo(expected);
    }

    @Test
    void propagatesFetchFailureWithoutCallingTheModel() throws IOException {
        when(jobAdvertUrlFetcher.fetch(ADVERT_URL))
                .thenThrow(new SocketTimeoutException("Read timed out"));

        assertThatThrownBy(() -> extractor.extract(ADVERT_URL))
                .isInstanceOf(SocketTimeoutException.class);

        verifyNoInteractions(chatClient);
    }

    @Test
    void propagatesModelFailure() throws IOException {
        when(jobAdvertUrlFetcher.fetch(ADVERT_URL))
                .thenReturn(Jsoup.parse("<html><body>Software Engineer at Acme Ltd</body></html>"));

        when(chatClient.prompt()
                .system(anyString())
                .user(anyString())
                .call())
                .thenThrow(new RuntimeException("401: Missing Authentication header"));

        assertThatThrownBy(() -> extractor.extract(ADVERT_URL))
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("401");
    }
}