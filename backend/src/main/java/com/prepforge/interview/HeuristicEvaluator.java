package com.prepforge.interview;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Fallback scoring used when no AI key is set. It checks coverage, not correctness. */
public final class HeuristicEvaluator {
    private HeuristicEvaluator() {}

    private static final List<String> STRUCTURE =
            List.of("for example", "for instance", "because", "result", "first", "then", "finally", "trade");

    public static Map<String, Object> evaluate(String answer, List<String> keywords) {
        String text = answer.toLowerCase(Locale.ROOT);
        int words = text.isBlank() ? 0 : text.trim().split("\\s+").length;
        List<String> covered = keywords.stream().filter(text::contains).toList();
        List<String> missed = keywords.stream().filter(k -> !text.contains(k)).toList();
        long signals = STRUCTURE.stream().filter(text::contains).count();

        int length = Math.min(35, words * 35 / 90);
        int coverage = keywords.isEmpty() ? 20 : 40 * covered.size() / keywords.size();
        int structure = (int) Math.min(25, signals * 9);
        int score = words < 5 ? 0 : length + coverage + structure;

        List<String> strengths = new ArrayList<>();
        List<String> improvements = new ArrayList<>();
        if (words >= 70) strengths.add("Gave a developed answer.");
        else improvements.add("Expand the answer to about one or two minutes of speech.");
        if (!covered.isEmpty()) strengths.add("Covered: " + String.join(", ", covered) + ".");
        if (!missed.isEmpty()) improvements.add("Consider discussing: " + String.join(", ", missed) + ".");
        if (signals >= 2) strengths.add("Used reasoning or examples.");
        else improvements.add("Add a concrete example and explain why.");

        String followUp;
        if (words < 15) {
            followUp = "Could you explain that in more detail, with a specific example?";
        } else if (!missed.isEmpty()) {
            followUp = "You did not mention \"" + missed.get(0) + "\". How does it relate to your answer?";
        } else if (!covered.isEmpty()) {
            followUp = "You mentioned \"" + covered.get(0) + "\". Describe a trade-off or failure case involving it.";
        } else {
            followUp = "What would you do differently if the requirements were ten times larger?";
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("score", score);
        result.put("strengths", strengths);
        result.put("improvements", improvements);
        result.put("followUp", followUp);
        return result;
    }
}
