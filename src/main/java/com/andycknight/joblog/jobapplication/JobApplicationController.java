package com.andycknight.joblog.jobapplication;

import com.andycknight.joblog.tag.Tag;
import com.andycknight.joblog.tag.TagRepository;
import com.andycknight.joblog.user.User;
import com.andycknight.joblog.user.UserRepository;
import jakarta.validation.Valid;
import org.jsoup.HttpStatusException;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Controller
public class JobApplicationController {
    private final JobApplicationRepository jobApplicationRepository;
    private final TagRepository tagRepository;
    private final UserRepository userRepository;
    private final JobAdvertDetailsExtractor jobAdvertDetailsExtractor;
    private final CreateJobApplicationFromUrlRateLimiter createJobApplicationFromUrlRateLimiter;

    public JobApplicationController(JobApplicationRepository jobApplicationRepository,
                                    TagRepository tagRepository,
                                    UserRepository userRepository,
                                    JobAdvertDetailsExtractor jobAdvertDetailsExtractor,
                                    CreateJobApplicationFromUrlRateLimiter createJobApplicationFromUrlRateLimiter) {
        this.jobApplicationRepository = jobApplicationRepository;
        this.tagRepository = tagRepository;
        this.userRepository = userRepository;
        this.jobAdvertDetailsExtractor = jobAdvertDetailsExtractor;
        this.createJobApplicationFromUrlRateLimiter = createJobApplicationFromUrlRateLimiter;
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public String handleBadParameter(MethodArgumentTypeMismatchException ex) {
        return "redirect:/applications";
    }

    @GetMapping("/applications")
    public String index(
            @AuthenticationPrincipal UserDetails userDetails,
            @RequestParam(required = false)
            String status,
            @RequestParam(required = false)
            boolean active,
            @RequestParam(required = false)
            boolean closed,
            @RequestParam(required = false)
            Long tag,
            Model model,
            CreateJobApplicationFromUrlForm createJobApplicationFromUrlForm
    ) {
        User user = userRepository.findByUsername(userDetails.getUsername()).orElseThrow();

        model.addAttribute("filter", active ? "active" : closed ? "closed" : status);
        model.addAttribute("jobApplications", this.getJobApplicationsListForUser(user, status, active, closed, tag));
        model.addAttribute("currentTagId", tag);
        model.addAttribute("tags", this.tagRepository.findByUserIdOrderByNameAsc(user.getId()));

        return "applications/index";
    }

    private List<JobApplication> getJobApplicationsListForUser(User user, String status, boolean active, boolean closed, Long tagId) {

        boolean closedByNull = false;
        boolean closedByNotNull = false;

        JobApplicationStatus[] statuses =
                active ? new JobApplicationStatus[]{
                        JobApplicationStatus.SCREENED,
                        JobApplicationStatus.INTERVIEW_BOOKED,
                        JobApplicationStatus.INTERVIEWED,
                        JobApplicationStatus.JOB_OFFERED,
                        JobApplicationStatus.OFFER_ACCEPTED,
                }
                        : "applied".equals(status) ? new JobApplicationStatus[]{
                        JobApplicationStatus.APPLIED
                }
                        : "saved".equals(status) ? new JobApplicationStatus[]{
                        JobApplicationStatus.SAVED,
                        JobApplicationStatus.SAVED_UNAVAILABLE
                }
                        : new JobApplicationStatus[]{};

        if (active) {
            closedByNull = true;
        } else if ("applied".equals(status)) {
            closedByNull = true;
        } else if (closed) {
            closedByNotNull = true;
        }

        JobApplicationFilter filter = new JobApplicationFilter(closedByNull, closedByNotNull, statuses, tagId);

        return jobApplicationRepository.findAll(
                JobApplicationSpecs.matching(user.getId(), filter),
                Sort.by(Sort.Direction.DESC, "createdAt")
        );
    }

    @GetMapping("/applications/create")
    public String create(
            @AuthenticationPrincipal UserDetails userDetails,
            CreateJobApplicationForm createJobApplicationForm,
            Model model
    ) {
        User user = userRepository.findByUsername(userDetails.getUsername()).orElseThrow();
        model.addAttribute("tags", tagRepository.findByUserIdOrderByNameAsc(user.getId()));
        return "applications/create";
    }

    @PostMapping("/applications")
    public String store(
            @AuthenticationPrincipal UserDetails userDetails,
            @Valid CreateJobApplicationForm createJobApplicationForm,
            BindingResult bindingResult,
            Model model
    ) {
        if (bindingResult.hasErrors()) {
            User user = userRepository.findByUsername(userDetails.getUsername()).orElseThrow();
            model.addAttribute("tags", tagRepository.findByUserIdOrderByNameAsc(user.getId()));
            return "applications/create";
        }

        User user = userRepository.findByUsername(userDetails.getUsername()).orElseThrow();

        JobApplication jobApplication = new JobApplication(
                user.getId(),
                createJobApplicationForm.getCompanyName(),
                createJobApplicationForm.getRecruiterName(),
                createJobApplicationForm.getRole(),
                createJobApplicationForm.getLocation(),
                createJobApplicationForm.getWorkplaceType(),
                createJobApplicationForm.getEmploymentType(),
                createJobApplicationForm.getListingUrl()
        );
        Set<Tag> tags = jobApplication.getAppliedTags();
        Set<Tag> selectedTags = new HashSet<>(
                tagRepository.findByIdInAndUserId(
                        createJobApplicationForm.getTagIds(),
                        user.getId()
                )
        );
        tags.addAll(selectedTags);
        jobApplicationRepository.save(jobApplication);

        return "redirect:/applications";
    }

    @PostMapping("/applications/create-from-url")
    public String createFromUrl(
            @AuthenticationPrincipal UserDetails userDetails,
            @Valid CreateJobApplicationFromUrlForm createJobApplicationFromUrlForm,
            BindingResult bindingResult,
            RedirectAttributes attributes,
            Model model
    ) {
        User user = userRepository.findByUsername(userDetails.getUsername()).orElseThrow();

        if (bindingResult.hasErrors()) {
            model.addAttribute("filter", null);
            model.addAttribute("jobApplications", this.getJobApplicationsListForUser(user, null, false, false, null));
            model.addAttribute("currentTagId", null);
            model.addAttribute("tags", this.tagRepository.findByUserIdOrderByNameAsc(user.getId()));
            return "applications/index";
        }

        if (!this.createJobApplicationFromUrlRateLimiter.tryConsume()) {
            attributes.addFlashAttribute("createFromUrlError", "Create From Url Rate Limit exceeded");
            return "redirect:/applications/create";
        }

        JobAdvertDetails advertDetails;
        try {
            advertDetails = jobAdvertDetailsExtractor.extract(
                    createJobApplicationFromUrlForm.getListingUrl()
            );

            // It would be good to track exceptions in both of these catch blocks via error monitoring tools such as Bugsnag, Sentry or locally
        } catch (HttpStatusException e) {
            attributes.addFlashAttribute("createFromUrlError", "HTTP " + e.getStatusCode());
            return "redirect:/applications/create";
        } catch (Throwable e) {
            attributes.addFlashAttribute("createFromUrlOtherError", true);
            return "redirect:/applications/create";
        }

        JobApplication jobApplication = new JobApplication(
                user.getId(),
                advertDetails.getCompanyName(),
                advertDetails.getRecruiterName(),
                advertDetails.getJobTitle(),
                advertDetails.getCity(),
                advertDetails.getWorkplaceType(),
                advertDetails.getEmploymentType(),
                createJobApplicationFromUrlForm.getListingUrl()
        );
        jobApplicationRepository.save(jobApplication);

        return "redirect:/applications";
    }

    @GetMapping("/applications/{jobApplicationId}/edit")
    public String edit(@AuthenticationPrincipal UserDetails userDetails, @PathVariable Long jobApplicationId, Model model) {
        User user = userRepository.findByUsername(userDetails.getUsername())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        JobApplication jobApplication = jobApplicationRepository.findWithAppliedTagsByIdAndUserId(jobApplicationId, user.getId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));

        UpdateJobApplicationForm updateJobApplicationForm = UpdateJobApplicationForm.from(jobApplication);
        updateJobApplicationForm.setTagIds(jobApplication.getAppliedTags().stream().map(Tag::getId).toList());

        model.addAttribute("jobApplication", jobApplication);
        model.addAttribute("updateJobApplicationForm", updateJobApplicationForm);
        model.addAttribute("workplaceTypes", JobApplicationWorkplaceType.values());
        model.addAttribute("employmentTypes", JobApplicationEmploymentType.values());
        model.addAttribute("statuses", JobApplicationStatus.values());
        model.addAttribute("closedByValues", JobApplicationClosedBy.values());
        model.addAttribute("tags", tagRepository.findByUserIdOrderByNameAsc(user.getId()));
        return "applications/edit";
    }

    @PatchMapping("/applications/{jobApplicationId}")
    public String update(
            @AuthenticationPrincipal UserDetails userDetails,
            @PathVariable Long jobApplicationId,
            @Valid UpdateJobApplicationForm updateJobApplicationForm,
            BindingResult bindingResult,
            Model model
    ) {
        User user = userRepository.findByUsername(userDetails.getUsername())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        JobApplication jobApplication = jobApplicationRepository.findWithAppliedTagsByIdAndUserId(jobApplicationId, user.getId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));

        if (bindingResult.hasErrors()) {
            model.addAttribute("jobApplication", jobApplication);
            model.addAttribute("updateJobApplicationForm", updateJobApplicationForm);
            model.addAttribute("workplaceTypes", JobApplicationWorkplaceType.values());
            model.addAttribute("employmentTypes", JobApplicationEmploymentType.values());
            model.addAttribute("statuses", JobApplicationStatus.values());
            model.addAttribute("closedByValues", JobApplicationClosedBy.values());
            return "applications/edit";
        }

        updateJobApplicationForm.applyTo(
                jobApplication,
                new HashSet<>(
                        tagRepository.findByIdInAndUserId(
                                updateJobApplicationForm.getTagIds(),
                                user.getId()
                        )
                )
        );
        jobApplicationRepository.save(jobApplication);

        return "redirect:/applications";
    }
}
