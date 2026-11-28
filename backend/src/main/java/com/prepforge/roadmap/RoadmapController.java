package com.prepforge.roadmap;

import com.prepforge.common.ApiException;
import com.prepforge.common.Limits;
import com.prepforge.common.Values;
import com.prepforge.store.DataStore;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/roadmap")
public class RoadmapController {
    private static final String ROADMAPS = "roadmaps";

    record GenerateRequest(@Min(1) @Max(4) int problemsPerDay) {}

    record TaskRequest(@NotBlank String taskId, boolean done) {}

    private final ProgressService progress;
    private final DataStore store;
    private final Limits limits;

    public RoadmapController(ProgressService progress, DataStore store, Limits limits) {
        this.progress = progress;
        this.store = store;
        this.limits = limits;
    }

    /** Current topic analysis plus the saved plan (null if none yet). */
    @GetMapping
    Map<String, Object> current(@AuthenticationPrincipal Jwt jwt) {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("topics", RoadmapPlanner.topics(progress.problems(), progress.attempts(jwt.getSubject())));
        result.put("plan", store.get(ROADMAPS, jwt.getSubject()).orElse(null));
        return result;
    }

    @PostMapping
    Map<String, Object> generate(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody GenerateRequest request,
                                 @RequestHeader(value = "X-Timezone", required = false) String timezone) {
        String userId = jwt.getSubject();
        limits.write(userId);
        ZoneId zone = ProgressService.zone(timezone);
        Map<String, Object> plan = RoadmapPlanner.plan(progress.problems(), progress.attempts(userId),
                progress.interviews(userId), request.problemsPerDay(), LocalDate.now(zone), zone);
        plan.put("userId", userId);
        plan.put("createdAt", System.currentTimeMillis());
        store.put(ROADMAPS, userId, plan);
        return plan;
    }

    @PatchMapping("/tasks")
    Map<String, Object> update(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody TaskRequest request) {
        limits.write(jwt.getSubject());
        Map<String, Object> plan = store.get(ROADMAPS, jwt.getSubject())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Generate a plan first"));
        boolean found = false;
        List<Object> days = Values.asList(plan.get("days"));
        for (int d = 0; d < days.size(); d++) {
            Map<String, Object> day = Values.asMap(days.get(d));
            List<Object> tasks = Values.asList(day.get("tasks"));
            for (int t = 0; t < tasks.size(); t++) {
                Map<String, Object> task = Values.asMap(tasks.get(t));
                if (request.taskId().equals(task.get("id"))) {
                    task.put("done", request.done());
                    tasks.set(t, task);
                    found = true;
                }
            }
            day.put("tasks", tasks);
            days.set(d, day);
        }
        if (!found) throw new ApiException(HttpStatus.NOT_FOUND, "Task not found");
        plan.put("days", days);
        store.put(ROADMAPS, jwt.getSubject(), plan);
        return plan;
    }
}
