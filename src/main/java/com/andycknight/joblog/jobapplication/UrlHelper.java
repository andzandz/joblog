package com.andycknight.joblog.jobapplication;

import org.springframework.stereotype.Component;
import org.springframework.web.util.UriComponentsBuilder;

@Component("urls")
public class UrlHelper {
    public String applicationsIndexUrl(String filter, Long tagId) {
        UriComponentsBuilder builder = UriComponentsBuilder.fromPath("/applications");

        if ("active".equals(filter)) {
            builder.queryParam("active", true);
        } else if ("closed".equals(filter)) {
            builder.queryParam("closed", true);
        } else if (filter != null) {
            builder.queryParam("status", filter);
        }
        if (tagId != null) {
            builder.queryParam("tag", tagId);
        }
        return builder.toUriString();
    }
}
