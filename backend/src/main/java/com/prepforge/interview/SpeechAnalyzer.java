package com.prepforge.interview;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/** Delivery metrics from a transcript: filler words, speaking pace and clarity. */
public final class SpeechAnalyzer {
    private SpeechAnalyzer() {}

    private static final Set<String> SINGLE_FILLERS =
            Set.of("um", "umm", "uh", "uhh", "erm", "hmm", "basically", "actually", "literally", "like");
    private static final Set<String> PHRASE_FILLERS = Set.of("you know", "i mean", "kind of", "sort of");
    /** "like" after one of these words is normally a verb or comparison, not a filler. */
    private static final Set<String> REAL_LIKE_PREFIX = Set.of(
            "i", "we", "you", "they", "would", "i'd", "we'd", "look", "looks", "looked", "feel", "feels",
            "something", "anything", "things", "just", "don't", "really", "more", "much");

    public static Map<String, Object> analyze(String transcript, double durationSeconds) {
        String[] raw = transcript.toLowerCase(Locale.ROOT).replace('’', '\'').split("[^a-z0-9'+#]+");
        List<String> words = new ArrayList<>();
        for (String w : raw) {
            if (!w.isBlank()) words.add(w);
        }

        Map<String, Integer> fillers = new LinkedHashMap<>();
        int repeats = 0;
        for (int i = 0; i < words.size(); i++) {
            String word = words.get(i);
            String previous = i > 0 ? words.get(i - 1) : "";
            if (SINGLE_FILLERS.contains(word) && !(word.equals("like") && REAL_LIKE_PREFIX.contains(previous))) {
                fillers.merge(word, 1, Integer::sum);
            }
            String pair = previous + " " + word;
            if (PHRASE_FILLERS.contains(pair)) {
                fillers.merge(pair, 1, Integer::sum);
            }
            if (word.equals(previous)) repeats++;
        }

        int wordCount = words.size();
        int fillerCount = fillers.values().stream().mapToInt(Integer::intValue).sum();
        double per100 = wordCount == 0 ? 0 : Math.round(fillerCount * 1000.0 / wordCount) / 10.0;
        // Pace is only meaningful for spoken answers of a few seconds or more.
        int wpm = durationSeconds >= 5 ? (int) Math.round(wordCount * 60.0 / durationSeconds) : 0;
        String pace = wpm == 0 ? "not measured" : wpm < 110 ? "slow" : wpm > 170 ? "fast" : "good";

        double clarity = 100;
        clarity -= Math.min(40, per100 * 5);
        if (wpm > 0 && wpm < 110) clarity -= Math.min(25, (110 - wpm) * 0.5);
        if (wpm > 170) clarity -= Math.min(25, (wpm - 170) * 0.5);
        clarity -= Math.min(15, repeats * 3);
        if (wordCount < 30) clarity -= 25;

        List<String> tips = new ArrayList<>();
        if (per100 > 3) tips.add("Replace filler words with a short silent pause.");
        if (pace.equals("slow")) tips.add("Speed up slightly; aim for 110 to 170 words per minute.");
        if (pace.equals("fast")) tips.add("Slow down and pause between ideas.");
        if (repeats > 1) tips.add("You repeated words back to back. Plan the sentence before speaking.");
        if (wordCount < 30) tips.add("The answer is very short. Add context, your action and the result.");
        if (tips.isEmpty()) tips.add("Delivery was clear. Keep this pace.");

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("words", wordCount);
        result.put("fillerCount", fillerCount);
        result.put("fillersPer100", per100);
        result.put("fillers", fillers);
        result.put("wpm", wpm);
        result.put("pace", pace);
        result.put("clarity", (int) Math.max(0, Math.round(clarity)));
        result.put("tips", tips);
        return result;
    }
}
