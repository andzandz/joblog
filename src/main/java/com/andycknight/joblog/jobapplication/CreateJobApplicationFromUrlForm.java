package com.andycknight.joblog.jobapplication;

import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

public class CreateJobApplicationFromUrlForm {
    @Setter
    @Getter
    @NotBlank(message="Listing URL is required")
    private String listingUrl;

    public String toString() {
        return "CreateJobApplicationFromUrlForm(ListingUrl: " + this.listingUrl + ")";
    }
}