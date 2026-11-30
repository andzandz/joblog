package com.andycknight.joblog.tag;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;

import java.time.Instant;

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
}
