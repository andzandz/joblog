package com.andycknight.joblog.tag;

import com.andycknight.joblog.jobapplication.JobApplication;
import com.andycknight.joblog.jobapplication.UpdateJobApplicationForm;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

public class TagForm {
    @Setter
    @Getter
    @NotBlank(message = "Name is required")
    @Size(max=25, message="Tag cannot exceed {max} characters")
    private String name;

    @Setter
    @Getter
    private String description;

    public static TagForm from(Tag tag) {
        TagForm form = new TagForm();
        form.name = tag.getName();
        form.description = tag.getDescription();

        return form;
    }

    public void applyTo(Tag tag) {
        tag.setName(this.name);
        tag.setDescription(this.description);
    }

    public String toString() {
        return "TagForm(Name: " + this.name
                + ", Description: " + this.description
                + ")";
    }
}