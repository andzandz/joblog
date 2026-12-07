package com.andycknight.joblog.jobapplication;

import lombok.Getter;

public record JobAdvertDetails(
        @Getter
        String companyName,
        @Getter
        String recruiterName,
        @Getter
        String jobTitle,
        @Getter
        String city,
        @Getter
        JobApplicationWorkplaceType workplaceType,
        @Getter
        JobApplicationEmploymentType employmentType
) {

}
