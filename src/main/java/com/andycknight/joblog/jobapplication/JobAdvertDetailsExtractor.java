package com.andycknight.joblog.jobapplication;

import org.jsoup.nodes.Document;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.stereotype.Service;

import java.io.IOException;

@Service
public class JobAdvertDetailsExtractor {

    private final ChatClient chatClient;
    private final JobAdvertUrlFetcher jobAdvertUrlFetcher;

    public JobAdvertDetailsExtractor(ChatClient.Builder builder, JobAdvertUrlFetcher jobAdvertUrlFetcher) {
        this.chatClient = builder.build();
        this.jobAdvertUrlFetcher = jobAdvertUrlFetcher;
    }

    public JobAdvertDetails extract(String advertUrl) throws IOException {
        Document htmlDoc = this.jobAdvertUrlFetcher.fetch(advertUrl);

        return chatClient.prompt()
                .system("Extract details from this job advert. Return `null` (not the string \"null\") for anything not stated. recruiterName is the name of a separate recruitment company, not a person within the job's company.")
                .user(htmlDoc.body().text())
                .call()
                .entity(JobAdvertDetails.class);
    }
}
