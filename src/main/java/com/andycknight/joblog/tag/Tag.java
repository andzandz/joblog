package com.andycknight.joblog.tag;

import com.andycknight.joblog.jobapplication.JobApplication;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;

import java.time.Instant;
import java.util.Set;

@Entity
@Table(name = "tags")
public class Tag {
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
    private String name;

    @Getter @Setter
    private String description;

    @ManyToMany(mappedBy = "appliedTags")
    Set<JobApplication> taggedJobApplications;


    protected Tag() {

    }

    public Tag(
            Long userId,
            String name,
            String description
    ) {
        this.userId = userId;
        this.name = name;
        this.description = description;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        return o instanceof Tag other
                && id != null
                && id.equals(other.getId());
    }

    @Override
    public int hashCode() {
        // Avoid changing hashCode when a new Tag instance is assigned an ID, for example when already inside a HashSet
        return Tag.class.hashCode();
    }
}
