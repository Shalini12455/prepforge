package com.prepforge.roadmap;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

/**
 * Pure planning logic: finds weak areas from coding attempts and interview
 * results, then builds a seven-day plan. No framework or database code here, so
 * it is easy to unit test.
 */
public final class RoadmapPlanner {
    private RoadmapPlanner() {}

    public record Problem(String id, String title, String topic, String difficulty) {}

    public record Attempt(String problemId, boolean solved, long createdAt) {}

    public record Interview(String category, int score, double fillersPer100, int wpm, long createdAt) {}

    public record Topic(String topic, int solved, int total, int attempts, int mastery, String status) {}

    private static final List<String> CATEGORIES =
            List.of("behavioral", "dsa-concepts", "java-spring", "react", "databases-oop", "system-design");
    private static final Map<String, Integer> DIFFICULTY = Map.of("Easy", 0, "Medium", 1, "Hard", 2);

    /** Mastery (0-100) = 60% share of problems solved + 40% share of attempts that passed. */
    public static List<Topic> topics(List<Problem> problems, List<Attempt> attempts) {
        Map<String, List<Problem>> byTopic = new LinkedHashMap<>();
        for (Problem p : problems) byTopic.computeIfAbsent(p.topic(), k -> new ArrayList<>()).add(p);
        Set<String> solvedIds = solvedIds(attempts);

        List<Topic> result = new ArrayList<>();
        byTopic.forEach((topic, list) -> {
            Set<String> ids = new HashSet<>();
            list.forEach(p -> ids.add(p.id()));
            int solved = (int) ids.stream().filter(solvedIds::contains).count();
            List<Attempt> mine = attempts.stream().filter(a -> ids.contains(a.problemId())).toList();
            double success = mine.isEmpty() ? 0 : (double) mine.stream().filter(Attempt::solved).count() / mine.size();
            int mastery = (int) Math.round(60.0 * solved / list.size() + 40 * success);
            String status = mine.isEmpty() ? "Not started" : mastery < 50 ? "Weak" : mastery < 75 ? "Improving" : "Strong";
            result.add(new Topic(topic, solved, list.size(), mine.size(), mastery, status));
        });
        // Struggling topics first, then untouched ones, then the rest; lowest mastery first.
        List<String> order = List.of("Weak", "Not started", "Improving", "Strong");
        result.sort(Comparator.comparingInt((Topic t) -> order.indexOf(t.status())).thenComparingInt(Topic::mastery));
        return result;
    }

    /** Spaced repetition: revisit solved problems after 3, then 7, then 21 days. */
    public static List<Problem> dueForReview(List<Problem> problems, List<Attempt> attempts, LocalDate today, ZoneId zone) {
        Map<String, TreeSet<LocalDate>> passDays = new HashMap<>();
        for (Attempt a : attempts) {
            if (a.solved()) {
                passDays.computeIfAbsent(a.problemId(), k -> new TreeSet<>()).add(date(a.createdAt(), zone));
            }
        }
        return problems.stream().filter(p -> {
            TreeSet<LocalDate> days = passDays.get(p.id());
            if (days == null) return false;
            int interval = days.size() == 1 ? 3 : days.size() == 2 ? 7 : 21;
            return ChronoUnit.DAYS.between(days.last(), today) >= interval;
        }).toList();
    }

    /** Consecutive active days ending today, or yesterday if today has no activity yet. */
    public static int streak(List<Long> activity, LocalDate today, ZoneId zone) {
        Set<LocalDate> days = new HashSet<>();
        activity.forEach(t -> days.add(date(t, zone)));
        LocalDate day = days.contains(today) ? today : today.minusDays(1);
        int count = 0;
        while (days.contains(day)) {
            count++;
            day = day.minusDays(1);
        }
        return count;
    }

    public static Map<String, Object> plan(List<Problem> problems, List<Attempt> attempts, List<Interview> interviews,
                                           int problemsPerDay, LocalDate today, ZoneId zone) {
        List<Topic> topics = topics(problems, attempts);
        Set<String> solved = solvedIds(attempts);

        // Unsolved problems, grouped by topic in weakness order, easiest first.
        List<List<Problem>> queues = new ArrayList<>();
        for (Topic topic : topics) {
            List<Problem> open = new ArrayList<>(problems.stream()
                    .filter(p -> p.topic().equals(topic.topic()) && !solved.contains(p.id()))
                    .sorted(Comparator.comparingInt(p -> DIFFICULTY.getOrDefault(p.difficulty(), 1)))
                    .toList());
            if (!open.isEmpty()) queues.add(open);
        }

        List<Problem> reviews = new ArrayList<>(dueForReview(problems, attempts, today, zone));
        List<String> categories = rankCategories(interviews);
        List<String> speechDrills = speechDrills(interviews);

        List<Map<String, Object>> days = new ArrayList<>();
        // Rotate through the three weakest topics, replacing each one when it is used up.
        int turn = 0;
        for (int d = 0; d < 7; d++) {
            List<Map<String, Object>> tasks = new ArrayList<>();
            for (int i = 0; i < problemsPerDay && !queues.isEmpty(); i++) {
                int slot = turn++ % Math.min(3, queues.size());
                Problem p = queues.get(slot).remove(0);
                Topic t = topics.stream().filter(x -> x.topic().equals(p.topic())).findFirst().orElseThrow();
                tasks.add(task(d, tasks.size(), "DSA", "Solve: " + p.title(), p.id(),
                        t.topic() + " is " + t.status().toLowerCase() + " (" + t.mastery() + "% mastery)"));
                if (queues.get(slot).isEmpty()) queues.remove(slot);
            }
            if (!reviews.isEmpty()) {
                Problem p = reviews.remove(0);
                tasks.add(task(d, tasks.size(), "REVIEW", "Re-solve: " + p.title(), p.id(), "Due for spaced repetition"));
            }
            if (d == 1 || d == 3 || d == 5) {
                String category = categories.get((d / 2) % categories.size());
                tasks.add(task(d, tasks.size(), "INTERVIEW", "Mock interview: " + category, category,
                        reason(interviews, category)));
            }
            if ((d == 2 || d == 4) && !speechDrills.isEmpty()) {
                tasks.add(task(d, tasks.size(), "SPEECH", speechDrills.get((d / 2 - 1) % speechDrills.size()), "",
                        "Based on your recent spoken answers"));
            }
            if (d == 6) {
                tasks.add(task(d, tasks.size(), "INTERVIEW", "Full mock interview and review the week",
                        categories.get(0), "Check progress and then generate a new plan"));
            }
            days.add(Map.of("day", d + 1, "date", today.plusDays(d).toString(), "tasks", tasks));
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("focus", topics.stream().filter(t -> !t.status().equals("Strong")).limit(3).map(Topic::topic).toList());
        result.put("days", days);
        return result;
    }

    /** Untried categories rank like a score of 50, so clearly weak ones come first. */
    private static List<String> rankCategories(List<Interview> interviews) {
        return CATEGORIES.stream()
                .sorted(Comparator.comparingDouble(c -> interviews.stream().filter(i -> i.category().equals(c))
                        .mapToInt(Interview::score).average().orElse(50)))
                .toList();
    }

    private static String reason(List<Interview> interviews, String category) {
        var average = interviews.stream().filter(i -> i.category().equals(category)).mapToInt(Interview::score).average();
        return average.isPresent()
                ? "Your average score here is " + Math.round(average.getAsDouble())
                : "You have not practised this category yet";
    }

    private static List<String> speechDrills(List<Interview> interviews) {
        List<Interview> recent = interviews.stream()
                .sorted(Comparator.comparingLong(Interview::createdAt).reversed()).limit(5).toList();
        List<String> drills = new ArrayList<>();
        if (recent.stream().mapToDouble(Interview::fillersPer100).average().orElse(0) > 3) {
            drills.add("Record a 2-minute answer and replace every filler word with a pause");
        }
        double wpm = recent.stream().mapToInt(Interview::wpm).filter(w -> w > 0).average().orElse(0);
        if (wpm > 170) drills.add("Retell one project slowly, aiming for 140 words per minute");
        if (wpm > 0 && wpm < 110) drills.add("Retell one project fluently, aiming for 130 words per minute");
        return drills;
    }

    private static Map<String, Object> task(int day, int index, String type, String title, String ref, String reason) {
        Map<String, Object> task = new LinkedHashMap<>();
        task.put("id", "d" + (day + 1) + "-" + index);
        task.put("type", type);
        task.put("title", title);
        task.put("ref", ref);
        task.put("reason", reason);
        task.put("done", false);
        return task;
    }

    private static Set<String> solvedIds(List<Attempt> attempts) {
        Set<String> ids = new HashSet<>();
        attempts.stream().filter(Attempt::solved).forEach(a -> ids.add(a.problemId()));
        return ids;
    }

    public static LocalDate date(long millis, ZoneId zone) {
        return Instant.ofEpochMilli(millis).atZone(zone).toLocalDate();
    }
}
