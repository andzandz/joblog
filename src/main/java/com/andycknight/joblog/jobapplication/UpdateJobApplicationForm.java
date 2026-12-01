package com.andycknight.joblog.jobapplication;

import com.andycknight.joblog.tag.Tag;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@ToString
public class UpdateJobApplicationForm {
    private static final ZoneId ZONE = ZoneId.of("Europe/London");

    @Getter
    @Setter
    private String companyName;

    @Getter
    @Setter
    private String recruiterName;

    @Getter
    @Setter
    @NotBlank(message = "Role is required")
    @Size(max = 50, message = "Role cannot exceed {max} characters")
    private String role;

    @AssertTrue(message = "Company or recruiter is required")
    public boolean isCompanyOrRecruiterPresent() {
        return hasText(companyName) || hasText(recruiterName);
    }

    private static boolean hasText(String value) {
        return value != null && !value.isBlank();
    }

    @Getter
    @Setter
    private String location;

    @Getter
    @Setter
    private JobApplicationWorkplaceType workplaceType;

    @Getter
    @Setter
    private JobApplicationEmploymentType employmentType;

    @Getter
    @Setter
    private String listingUrl;

    @Getter
    @Setter
    private JobApplicationStatus status;

    @Getter
    @Setter
    private String notes;

    @Getter
    @Setter
    private JobApplicationClosedBy closedBy;

    @Getter
    @Setter
    private int interviewStage;

    @Getter
    @Setter
    private int interviewStageCount;

    @Getter
    @Setter
    @DateTimeFormat(pattern = "yyyy-MM-dd'T'HH:mm")
    private LocalDateTime nextInterviewAt;

    @Setter
    @Getter
    private List<Long> tagIds = new ArrayList<>();

    public UpdateJobApplicationForm() {

    }

    public static UpdateJobApplicationForm from(JobApplication jobApplication) {
        UpdateJobApplicationForm form = new UpdateJobApplicationForm();
        form.companyName = jobApplication.getCompanyName();
        form.recruiterName = jobApplication.getRecruiterName();
        form.role = jobApplication.getRole();
        form.location = jobApplication.getLocation();
        form.workplaceType = jobApplication.getWorkplaceType();
        form.employmentType = jobApplication.getEmploymentType();
        form.listingUrl = jobApplication.getListingUrl();
        form.status = jobApplication.getStatus();
        form.interviewStage = jobApplication.getInterviewStage();
        form.interviewStageCount = jobApplication.getInterviewStageCount();
        form.closedBy = jobApplication.getClosedBy();
        if (jobApplication.getNextInterviewAt() != null) {
            form.setNextInterviewAt(LocalDateTime.ofInstant(jobApplication.getNextInterviewAt(), ZONE));
        }
        form.notes = jobApplication.getNotes();

        return form;
    }

    public void applyTo(JobApplication jobApplication, Set<Tag> selectedTags) {
        if (jobApplication.getStatus() == JobApplicationStatus.SAVED
                && jobApplication.getAppliedAt() == null
                && this.getStatus() == JobApplicationStatus.APPLIED) {
            jobApplication.setAppliedAt(Instant.now());
        }

        if (jobApplication.getClosedBy() == null
                && jobApplication.getClosedAt() == null
                && (this.getClosedBy() == JobApplicationClosedBy.COMPANY || this.getClosedBy() == JobApplicationClosedBy.CANDIDATE)) {
            jobApplication.setClosedAt(Instant.now());
        }

        if (jobApplication.getClosedBy() != null
                && jobApplication.getClosedAt() != null
                && (this.getClosedBy() == null) ) {
            jobApplication.setClosedAt(null);
        }

        jobApplication.setCompanyName(this.getCompanyName());
        jobApplication.setRecruiterName(this.getRecruiterName());
        jobApplication.setRole(this.getRole());
        jobApplication.setLocation(this.getLocation());
        jobApplication.setWorkplaceType(this.getWorkplaceType());
        jobApplication.setEmploymentType(this.getEmploymentType());
        jobApplication.setListingUrl(this.getListingUrl());
        jobApplication.setStatus(this.getStatus());
        jobApplication.setInterviewStage(this.getInterviewStage());
        jobApplication.setInterviewStageCount(this.getInterviewStageCount());
        jobApplication.setClosedBy(this.getClosedBy());
        jobApplication.setNextInterviewAt(
                nextInterviewAt == null ? null : nextInterviewAt.atZone(ZONE).toInstant()
        );
        jobApplication.setNotes(this.getNotes());

        // Tags

        Set<Tag> tags = jobApplication.getAppliedTags();
        tags.retainAll(selectedTags);   // untag anything no longer ticked
        tags.addAll(selectedTags);      // tag anything newly ticked
    }
}