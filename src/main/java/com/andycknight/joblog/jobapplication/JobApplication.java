package com.andycknight.joblog.jobapplication;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;

import java.time.Instant;

@Entity
@Table(name = "job_applications")
public class JobApplication {
    @Id
    @Getter
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Getter
    private Long userId;

    @Getter
    @CreationTimestamp
    private Instant createdAt;

    @Getter
    private String companyName;

    @Getter
    private String recruiterName;

    @Getter
    private String role;

    @Getter
    private String location;

    @Enumerated(EnumType.STRING)
    @Getter
    @Setter
    private JobApplicationWorkplaceType workplaceType;

    @Enumerated(EnumType.STRING)
    @Getter
    @Setter
    private JobApplicationEmploymentType employmentType;

    @Getter
    private String listingUrl;

    @Enumerated(EnumType.STRING)
    @Getter
    @Setter
    private JobApplicationStatus status;

    @Enumerated(EnumType.STRING)
    @Getter
    @Setter
    private JobApplicationClosedBy closedBy;

    @Getter
    private int interviewStage;

    @Getter
    private int interviewStageCount;

    @Getter
    private Instant appliedAt;

    @Getter
    private Instant nextInterviewAt;

    @Getter
    private Instant closedAt;

    @Getter
    private String notes;

    protected JobApplication() {

    }

    public JobApplication(
            Long userId,
            String companyName,
            String recruiterName,
            String role,
            String location,
            JobApplicationWorkplaceType workplaceType,
            JobApplicationEmploymentType employmentType,
            String listingUrl
    ) {
        this.userId = userId;
        this.companyName = companyName;
        this.recruiterName = recruiterName;
        this.role = role;
        this.status = JobApplicationStatus.SAVED;
        this.location = location;
        this.workplaceType = workplaceType;
        this.employmentType = employmentType;
        this.listingUrl = listingUrl;
    }

    public String formattedStatus()
    {
        if(this.status == JobApplicationStatus.JOB_OFFERED && this.closedBy == JobApplicationClosedBy.CANDIDATE) {
            return this.status.getLabel() + " (rejected)";
        }

        if(this.status == JobApplicationStatus.JOB_OFFERED && this.closedBy == JobApplicationClosedBy.COMPANY) {
            return this.status.getLabel() + " (withdrawn)";
        }

        if(this.closedBy == JobApplicationClosedBy.COMPANY) {
            return this.status.getLabel() + " (rejected)";
        }

        if(this.closedBy == JobApplicationClosedBy.CANDIDATE) {
            return this.status.getLabel() + " (withdrawn)";
        }

        return this.status.getLabel();
    }

    public boolean hasListingUrl()
    {
        return this.listingUrl != null && !this.listingUrl.isEmpty();
    }

    public String typeString()
    {
        if(this.workplaceType != null && this.employmentType != null) {
            return this.workplaceType.getLabel() + ", " + this.employmentType.getLabel();
        }

        if(this.workplaceType != null) {
            return this.workplaceType.getLabel();
        }

        if(this.employmentType != null) {
            return this.employmentType.getLabel();
        }

        return null;
    }
}
