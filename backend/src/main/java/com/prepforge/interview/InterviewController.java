package com.prepforge.interview;

import com.prepforge.common.Limits;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.Map;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/interviews")
public class InterviewController {

    record StartRequest(@NotBlank @Size(max = 80) String role,
                        @NotBlank @Size(max = 40) String category,
                        @Min(1) @Max(5) int questionCount) {}

    record AnswerRequest(@NotBlank @Size(max = 6000) String answer,
                         @Min(0) @Max(1800) int durationSeconds,
                         @Min(0) int turn) {}

    private final InterviewService service;
    private final Limits limits;

    public InterviewController(InterviewService service, Limits limits) {
        this.service = service;
        this.limits = limits;
    }

    @PostMapping
    Map<String, Object> start(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody StartRequest r) {
        limits.write(jwt.getSubject());
        return service.start(jwt.getSubject(), r.role().trim(), r.category(), r.questionCount());
    }

    @PostMapping("/{id}/answers")
    Map<String, Object> answer(@AuthenticationPrincipal Jwt jwt, @PathVariable String id,
                               @Valid @RequestBody AnswerRequest r) {
        limits.ai(jwt.getSubject());
        return service.answer(jwt.getSubject(), id, r.answer().trim(), r.durationSeconds(), r.turn());
    }

    @PostMapping("/{id}/finish")
    Map<String, Object> finish(@AuthenticationPrincipal Jwt jwt, @PathVariable String id) {
        return service.finish(jwt.getSubject(), id);
    }

    @GetMapping
    List<Map<String, Object>> list(@AuthenticationPrincipal Jwt jwt) {
        return service.list(jwt.getSubject());
    }

    @GetMapping("/{id}")
    Map<String, Object> one(@AuthenticationPrincipal Jwt jwt, @PathVariable String id) {
        return service.get(jwt.getSubject(), id);
    }
}
