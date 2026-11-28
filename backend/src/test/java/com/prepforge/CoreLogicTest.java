package com.prepforge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.prepforge.collab.RoomLog;
import com.prepforge.common.RateLimiter;
import com.prepforge.interview.HeuristicEvaluator;
import com.prepforge.interview.SpeechAnalyzer;
import com.prepforge.resume.AtsAnalyzer;
import com.prepforge.roadmap.RoadmapPlanner;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicLong;
import org.junit.jupiter.api.Test;

/** Fast tests for the pure logic; they need no database or Spring context. */
class CoreLogicTest {
    private static final LocalDate TODAY = LocalDate.of(2026, 3, 20);

    private static long daysAgo(int days) {
        return TODAY.minusDays(days).atTime(12, 0).toInstant(ZoneOffset.UTC).toEpochMilli();
    }

    @Test
    void speechCountsFillersButNotTheVerbLike() {
        var result = SpeechAnalyzer.analyze("Um, I like Java. It is, like, basically you know fast", 6);
        assertEquals(4, result.get("fillerCount")); // um, like, basically, you know
    }

    @Test
    void speechMeasuresPace() {
        var result = SpeechAnalyzer.analyze("word ".repeat(70), 30);
        assertEquals(140, result.get("wpm"));
        assertEquals("good", result.get("pace"));
        assertEquals("not measured", SpeechAnalyzer.analyze("typed answer", 0).get("pace"));
    }

    @Test
    void atsRewardsMatchingKeywords() {
        String resume = """
                Asha Rao
                asha@example.com +91 98765 43210 github.com/asha
                Education
                Skills
                Java, Spring Boot, C++
                Projects
                Built an API that served 500 users and reduced latency by 40%.
                """;
        Map<String, Object> result = AtsAnalyzer.analyze(resume, "Need Java, Spring Boot, C++ and Docker");
        assertEquals(List.of("java", "c++", "spring boot", "spring"), result.get("matchedKeywords"));
        assertEquals(List.of("docker"), result.get("missingKeywords"));
        assertTrue((int) result.get("score") > 50);
    }

    @Test
    void atsDoesNotConfuseJavaWithJavascript() {
        var result = AtsAnalyzer.analyze("javascript developer", "java developer");
        assertEquals(List.of("java"), result.get("missingKeywords"));
    }

    @Test
    void atsScoreStaysInRange() {
        int score = (int) AtsAnalyzer.analyze("hello", "").get("score");
        assertTrue(score >= 0 && score <= 100);
    }

    @Test
    void evaluatorAsksAboutMissedIdeas() {
        var result = HeuristicEvaluator.evaluate(
                "A bean is created by the container and passed in, because that keeps classes loosely coupled.",
                List.of("bean", "container", "testing"));
        assertTrue(((String) result.get("followUp")).contains("testing"));
        assertEquals(0, HeuristicEvaluator.evaluate("no", List.of("bean")).get("score"));
    }

    @Test
    void plannerPutsWeakTopicsFirstAndNeverRepeatsAProblem() {
        var problems = List.of(
                new RoadmapPlanner.Problem("a", "A", "Arrays", "Easy"),
                new RoadmapPlanner.Problem("b", "B", "Graphs", "Medium"),
                new RoadmapPlanner.Problem("c", "C", "Graphs", "Easy"),
                new RoadmapPlanner.Problem("d", "D", "Trees", "Easy"));
        var attempts = List.of(
                new RoadmapPlanner.Attempt("b", false, daysAgo(1)),
                new RoadmapPlanner.Attempt("a", true, daysAgo(5)));

        assertEquals("Graphs", RoadmapPlanner.topics(problems, attempts).get(0).topic());

        var plan = RoadmapPlanner.plan(problems, attempts, List.of(), 2, TODAY, ZoneOffset.UTC);
        var refs = ((List<?>) plan.get("days")).stream()
                .flatMap(day -> ((List<?>) ((Map<?, ?>) day).get("tasks")).stream())
                .map(task -> (Map<?, ?>) task)
                .filter(task -> task.get("type").equals("DSA"))
                .map(task -> task.get("ref"))
                .toList();
        assertEquals(3, refs.size());
        assertEquals(3L, refs.stream().distinct().count());
    }

    @Test
    void reviewIsDueAfterThreeDays() {
        var problems = List.of(new RoadmapPlanner.Problem("a", "A", "Arrays", "Easy"));
        var recent = List.of(new RoadmapPlanner.Attempt("a", true, daysAgo(2)));
        var old = List.of(new RoadmapPlanner.Attempt("a", true, daysAgo(3)));
        assertTrue(RoadmapPlanner.dueForReview(problems, recent, TODAY, ZoneOffset.UTC).isEmpty());
        assertEquals(1, RoadmapPlanner.dueForReview(problems, old, TODAY, ZoneOffset.UTC).size());
    }

    @Test
    void streakSurvivesUntilTodayEnds() {
        assertEquals(2, RoadmapPlanner.streak(List.of(daysAgo(1), daysAgo(2), daysAgo(4)), TODAY, ZoneOffset.UTC));
        assertEquals(0, RoadmapPlanner.streak(List.of(daysAgo(2)), TODAY, ZoneOffset.UTC));
    }

    @Test
    void rateLimiterResetsAfterTheWindow() {
        AtomicLong now = new AtomicLong(0);
        RateLimiter limiter = new RateLimiter(now::get);
        assertTrue(limiter.allow("k", 2, 100));
        assertTrue(limiter.allow("k", 2, 100));
        assertFalse(limiter.allow("k", 2, 100));
        now.set(100);
        assertTrue(limiter.allow("k", 2, 100));
    }

    @Test
    void snapshotKeepsNewerUpdates() {
        RoomLog log = new RoomLog(2, 1000);
        log.append(new byte[] {1});
        log.append(new byte[] {2});
        assertTrue(log.requestSnapshot("me"));
        log.append(new byte[] {3});
        assertFalse(log.applySnapshot("someone-else", new byte[] {9}));
        assertTrue(log.applySnapshot("me", new byte[] {9}));
        assertEquals(2, log.updates().size());
        assertEquals(3, (int) log.updates().get(1)[0]);
    }
}
