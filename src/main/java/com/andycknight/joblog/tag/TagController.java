package com.andycknight.joblog.tag;

import com.andycknight.joblog.user.User;
import com.andycknight.joblog.user.UserRepository;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Controller
public class TagController {
    private final TagRepository tagRepository;
    private final UserRepository userRepository;

    public TagController(TagRepository tagRepository, UserRepository userRepository) {
        this.tagRepository = tagRepository;
        this.userRepository = userRepository;
    }

    @GetMapping("/tags")
    public String index(@AuthenticationPrincipal UserDetails principal, Model model) {
        User user = userRepository.findByUsername(principal.getUsername()).orElseThrow();

        model.addAttribute("tags", this.getTagsListForUser(user));

        return "tags/index";
    }

    private List<Tag> getTagsListForUser(User user) {
        return tagRepository.findByUserIdOrderByCreatedAtDesc(user.getId());
    }

    @GetMapping("/tags/create")
    public String createForm(@AuthenticationPrincipal UserDetails user, TagForm tagForm) {
        return "tags/create";
    }

    @PostMapping("/tags")
    public String create(
            @AuthenticationPrincipal UserDetails principal,
            @Valid TagForm tagForm,
            BindingResult bindingResult
    ) {
        if (bindingResult.hasErrors()) {
            return "tags/create";
        }

        User user = userRepository.findByUsername(principal.getUsername()).orElseThrow();

        Tag tag = new Tag(
                user.getId(),
                tagForm.getName(),
                tagForm.getDescription()
        );
        tagRepository.save(tag);

        return "redirect:/tags";
    }

    @GetMapping("/tags/{tagId}/edit")
    public String edit(@AuthenticationPrincipal UserDetails userDetails, @PathVariable Long tagId, Model model) {
        Tag tag = this.getTagByIdOwnedByUsername(tagId, userDetails.getUsername());

        TagForm tagForm = TagForm.from(tag);

        model.addAttribute("tag", tag);
        model.addAttribute("tagForm", tagForm);
        return "tags/edit";
    }

    private Tag getTagByIdOwnedByUsername(Long tagId, String username) {
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));

        return tagRepository.findByIdAndUserId(tagId, user.getId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }

    @PatchMapping("/tags/{tagId}")
    public String update(
            @AuthenticationPrincipal UserDetails userDetails,
            @PathVariable Long tagId,
            @Valid TagForm tagForm,
            BindingResult bindingResult,
            Model model
    ) {
        Tag tag = this.getTagByIdOwnedByUsername(tagId, userDetails.getUsername());

        if (bindingResult.hasErrors()) {
            model.addAttribute("tag", tag);
            model.addAttribute("tagForm", tagForm);
            return "tags/edit";
        }

        tagForm.applyTo(tag);
        tagRepository.save(tag);

        return "redirect:/tags";
    }

    @DeleteMapping("/tags/{tagId}")
    public String destroy(
            @AuthenticationPrincipal UserDetails userDetails,
            @PathVariable Long tagId,
            Model model
    ) {
        Tag tag = this.getTagByIdOwnedByUsername(tagId, userDetails.getUsername());

        tagRepository.delete(tag);

        return "redirect:/tags";
    }
}
