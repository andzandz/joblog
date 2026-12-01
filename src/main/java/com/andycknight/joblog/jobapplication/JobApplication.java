package com.andycknight.joblog.jobapplication;

import com.andycknight.joblog.tag.Tag;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;

import java.time.Instant;
import java.util.HashSet;
import java.util.Set;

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

    @Getter @Setter
    private String companyName;

    @Getter @Setter
    private String recruiterName;

    @Getter @Setter
    private String role;

    @Getter @Setter
    private String location;

    @Enumerated(EnumType.STRING)
    @Getter @Setter
    private JobApplicationWorkplaceType workplaceType;

    @Enumerated(EnumType.STRING)
    @Getter @Setter
    private JobApplicationEmploymentType employmentType;

    @Getter @Setter
    private String listingUrl;

    @Enumerated(EnumType.STRING)
    @Getter @Setter
    private JobApplicationStatus status;

    @Enumerated(EnumType.STRING)
    @Getter @Setter
    private JobApplicationClosedBy closedBy;

    @Getter @Setter
    private int interviewStage;

    @Getter @Setter
    private int interviewStageCount;

    @Getter @Setter
    private Instant appliedAt;

    @Getter @Setter
    private Instant nextInterviewAt;

    @Getter @Setter
    private Instant closedAt;

    @Getter @Setter
    private String notes;

    @Getter
    @ManyToMany
    @JoinTable(
            name = "job_application_tag",
            joinColumns = @JoinColumn(name = "job_application_id"),
            inverseJoinColumns = @JoinColumn(name = "tag_id"))
    private Set<Tag> appliedTags = new HashSet<>();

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

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        return o instanceof JobApplication other
                && id != null
                && id.equals(other.getId());
    }

    @Override
    public int hashCode() {
        // Avoid changing hashCode when a new JobApplication instance is assigned an ID, for example when already inside a HashSet
        return JobApplication.class.hashCode();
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

    public String tagsString() {
        String[] tagNames = appliedTags.stream().map(Tag::getName).toArray(String[]::new);
        return String.join(", ", tagNames);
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
