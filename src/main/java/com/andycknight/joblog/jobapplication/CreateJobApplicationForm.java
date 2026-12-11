package com.andycknight.joblog.jobapplication;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

public class CreateJobApplicationForm {
    @Setter
    @Getter
    private String companyName;

    @Setter
    @Getter
    private String recruiterName;

    @Setter
    @Getter
    @NotBlank(message="Role is required")
    @Size(max=50, message="Role cannot exceed {max} characters")
    private String role;

    @AssertTrue(message = "Company or recruiter is required")
    public boolean isCompanyOrRecruiterPresent() {
        return hasText(companyName) || hasText(recruiterName);
    }

    private static boolean hasText(String value) {
        return value != null && !value.isBlank();
    }

    @Setter
    @Getter
    private String location;

    @Setter
    @Getter
    private JobApplicationWorkplaceType workplaceType = JobApplicationWorkplaceType.HYBRID;

    @Setter
    @Getter
    private JobApplicationEmploymentType employmentType;

    @Setter
    @Getter
    private String listingUrl;

    @Setter
    @Getter
    private List<Long> tagIds = new ArrayList<>();

    public String toString() {
        return "CreateJobApplicationForm(CompanyName: " + this.companyName
                + ", RecruiterName: " + this.recruiterName
                + ", Role: " + this.role
                + ")";
    }
}