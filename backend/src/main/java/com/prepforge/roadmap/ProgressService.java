package com.prepforge.roadmap;

import com.prepforge.common.Values;
import com.prepforge.dsa.DsaController;
import com.prepforge.dsa.ProblemBank;
import com.prepforge.interview.InterviewService;
import com.prepforge.store.DataStore;
import java.time.DateTimeException;
import java.time.ZoneId;
import java.util.List;
import org.springframework.stereotype.Service;

/** Loads a user's history and converts documents into planner records. */
@Service
public class ProgressService {
    private final DataStore store;
    private final ProblemBank bank;

    public ProgressService(DataStore store, ProblemBank bank) {
        this.store = store;
        this.bank = bank;
    }

    public List<RoadmapPlanner.Problem> problems() {
        return bank.all().stream()
                .map(p -> new RoadmapPlanner.Problem(Values.asString(p.get("id")), Values.asString(p.get("title")),
                        Values.asString(p.get("topic")), Values.asString(p.get("difficulty"))))
                .toList();
    }

    public List<RoadmapPlanner.Attempt> attempts(String userId) {
        return store.findBy(DsaController.ATTEMPTS, "userId", userId).stream()
                .map(a -> new RoadmapPlanner.Attempt(Values.asString(a.get("problemId")),
                        Boolean.TRUE.equals(a.get("solved")), Values.asLong(a.get("createdAt"))))
                .toList();
    }

    /** Only interviews with at least one answer count. */
    public List<RoadmapPlanner.Interview> interviews(String userId) {
        return store.findBy(InterviewService.INTERVIEWS, "userId", userId).stream()
                .filter(s -> s.get("overallScore") != null)
                .map(s -> new RoadmapPlanner.Interview(Values.asString(s.get("category")),
                        Values.asInt(s.get("overallScore")),
                        s.get("fillersPer100") instanceof Number n ? n.doubleValue() : 0,
                        Values.asInt(s.get("wpm")), Values.asLong(s.get("createdAt"))))
                .toList();
    }

    public static ZoneId zone(String header) {
        try {
            return header == null || header.isBlank() ? ZoneId.of("UTC") : ZoneId.of(header);
        } catch (DateTimeException e) {
            return ZoneId.of("UTC");
        }
    }
}
