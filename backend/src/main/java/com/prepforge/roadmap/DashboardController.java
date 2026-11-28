package com.prepforge.roadmap;

import com.prepforge.common.Values;
import com.prepforge.resume.ResumeController;
import com.prepforge.store.DataStore;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class DashboardController {
    private final ProgressService progress;
    private final DataStore store;

    public DashboardController(ProgressService progress, DataStore store) {
        this.progress = progress;
        this.store = store;
    }

    @GetMapping("/api/dashboard")
    Map<String, Object> dashboard(@AuthenticationPrincipal Jwt jwt,
                                  @RequestHeader(value = "X-Timezone", required = false) String timezone) {
        String userId = jwt.getSubject();
        ZoneId zone = ProgressService.zone(timezone);
        LocalDate today = LocalDate.now(zone);
        var problems = progress.problems();
        var attempts = progress.attempts(userId);
        var interviews = progress.interviews(userId);

        List<Long> activity = new ArrayList<>();
        attempts.forEach(a -> activity.add(a.createdAt()));
        interviews.forEach(i -> activity.add(i.createdAt()));
        Map<String, Integer> perDay = new LinkedHashMap<>();
        for (int i = 83; i >= 0; i--) perDay.put(today.minusDays(i).toString(), 0);
        for (long time : activity) {
            perDay.computeIfPresent(RoadmapPlanner.date(time, zone).toString(), (k, v) -> v + 1);
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("solved", attempts.stream().filter(RoadmapPlanner.Attempt::solved)
                .map(RoadmapPlanner.Attempt::problemId).distinct().count());
        result.put("totalProblems", problems.size());
        result.put("streak", RoadmapPlanner.streak(activity, today, zone));
        result.put("interviews", interviews.size());
        result.put("averageScore", interviews.isEmpty() ? null
                : Math.round(interviews.stream().mapToInt(RoadmapPlanner.Interview::score).average().orElse(0)));
        result.put("resumeScore", store.findBy(ResumeController.REPORTS, "userId", userId).stream()
                .max(Comparator.comparingLong(r -> Values.asLong(r.get("createdAt"))))
                .map(r -> r.get("score")).orElse(null));
        result.put("activity", perDay);
        result.put("topics", RoadmapPlanner.topics(problems, attempts));
        result.put("dueForReview", RoadmapPlanner.dueForReview(problems, attempts, today, zone));
        return result;
    }
}
