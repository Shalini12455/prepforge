package com.prepforge.resume;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Transparent, rule-based resume scoring (100 points). It estimates how well a
 * resume would survive keyword screening; real ATS products differ.
 */
public final class AtsAnalyzer {
    private AtsAnalyzer() {}

    private static final List<String> SKILLS = List.of(
            "java", "python", "javascript", "typescript", "c++", "c#", "golang", "kotlin", "rust", "php", "sql",
            "html", "css", "react", "angular", "vue", "next.js", "redux", "tailwind", "node.js", "express",
            "spring boot", "spring", "hibernate", "django", "flask", "fastapi", ".net",
            "mysql", "postgresql", "mongodb", "firebase", "firestore", "redis", "oracle", "dynamodb",
            "aws", "azure", "gcp", "docker", "kubernetes", "jenkins", "github actions", "ci/cd", "terraform", "linux",
            "git", "rest", "graphql", "microservices", "kafka", "rabbitmq", "websocket", "jwt", "oauth",
            "junit", "mockito", "jest", "selenium", "testing", "agile", "scrum", "jira",
            "data structures", "algorithms", "system design", "oop", "machine learning", "deep learning",
            "tensorflow", "pytorch", "pandas", "numpy", "power bi", "tableau", "excel", "figma", "communication");

    private static final List<String> ACTION_VERBS = List.of(
            "achieved", "analyzed", "automated", "built", "collaborated", "created", "delivered", "deployed",
            "designed", "developed", "engineered", "implemented", "improved", "increased", "integrated", "launched",
            "led", "managed", "mentored", "migrated", "optimized", "reduced", "refactored", "resolved", "scaled",
            "shipped", "tested");

    private static final Pattern EMAIL = Pattern.compile("[\\w.+-]+@[\\w-]+\\.[\\w.-]+");
    private static final Pattern PHONE = Pattern.compile("(\\+?\\d[\\d ()-]{8,}\\d)");
    private static final Pattern METRIC = Pattern.compile(
            "(\\d+(\\.\\d+)?\\s?(%|x\\b|\\+|k\\b|ms\\b))|(\\d+\\s+(users|requests|students|customers|projects|members|apis|tests|hours|seconds))");

    public static Map<String, Object> analyze(String resumeText, String jobDescription) {
        String text = resumeText.toLowerCase(Locale.ROOT);
        String job = jobDescription == null ? "" : jobDescription.toLowerCase(Locale.ROOT);
        List<Map<String, Object>> breakdown = new ArrayList<>();
        List<String> suggestions = new ArrayList<>();

        // 1. Contact details (10)
        int contact = 0;
        if (EMAIL.matcher(text).find()) contact += 4;
        else suggestions.add("Add a professional email address.");
        if (PHONE.matcher(text).find()) contact += 3;
        else suggestions.add("Add a phone number.");
        if (text.contains("linkedin") || text.contains("github")) contact += 3;
        else suggestions.add("Add your LinkedIn and GitHub links as visible text.");
        breakdown.add(part("Contact details", contact, 10, "Email, phone and profile links"));

        // 2. Standard sections (20)
        Map<String, String> sections = new LinkedHashMap<>();
        sections.put("Education", "education|academic");
        sections.put("Experience", "experience|internship|employment");
        sections.put("Skills", "skills|technologies");
        sections.put("Projects", "projects?");
        int sectionScore = 0;
        List<String> found = new ArrayList<>();
        for (var entry : sections.entrySet()) {
            // A heading is a short line containing the section word.
            Pattern heading = Pattern.compile("(?m)^[^\\n]{0,25}\\b(" + entry.getValue() + ")\\b[^\\n]{0,25}$");
            if (heading.matcher(text).find()) {
                sectionScore += 5;
                found.add(entry.getKey());
            } else {
                suggestions.add("Add a clearly titled \"" + entry.getKey() + "\" section.");
            }
        }
        breakdown.add(part("Sections", sectionScore, 20,
                found.isEmpty() ? "No standard headings found" : "Found: " + String.join(", ", found)));

        // 3. Action verbs (15)
        long verbs = ACTION_VERBS.stream().filter(v -> containsTerm(text, v)).count();
        int verbScore = (int) Math.min(15, Math.round(verbs * 15.0 / 8));
        if (verbs < 8) suggestions.add("Start bullet points with varied action verbs such as Built, Optimized or Deployed.");
        breakdown.add(part("Action verbs", verbScore, 15, verbs + " different action verbs"));

        // 4. Measurable impact (15)
        Matcher metrics = METRIC.matcher(text);
        int metricCount = 0;
        while (metrics.find()) metricCount++;
        int metricScore = Math.min(15, metricCount * 3);
        if (metricCount < 5) suggestions.add("Quantify results, for example \"reduced load time by 40%\". Use only numbers you can defend.");
        breakdown.add(part("Measurable impact", metricScore, 15, metricCount + " quantified results"));

        // 5. Length (10)
        int words = text.isBlank() ? 0 : text.trim().split("\\s+").length;
        int lengthScore = words >= 250 && words <= 900 ? 10 : words >= 150 && words <= 1200 ? 6 : 2;
        if (words < 250) suggestions.add("The resume is short. Add detail about projects and your own contribution.");
        if (words > 900) suggestions.add("The resume is long. Early-career resumes usually fit on one page.");
        breakdown.add(part("Length", lengthScore, 10, words + " words"));

        // 6. Keywords (30)
        List<String> matched = new ArrayList<>();
        List<String> missing = new ArrayList<>();
        Set<String> wanted = new LinkedHashSet<>();
        for (String skill : SKILLS) {
            if (containsTerm(job, skill)) wanted.add(skill);
        }
        int keywordScore;
        String keywordDetail;
        if (!wanted.isEmpty()) {
            for (String skill : wanted) {
                (containsTerm(text, skill) ? matched : missing).add(skill);
            }
            keywordScore = Math.round(30f * matched.size() / wanted.size());
            keywordDetail = matched.size() + " of " + wanted.size() + " job-description skills";
            if (!missing.isEmpty()) {
                suggestions.add("If you truly have these skills, mention them: " + String.join(", ", missing) + ".");
            }
        } else {
            for (String skill : SKILLS) {
                if (containsTerm(text, skill)) matched.add(skill);
            }
            keywordScore = Math.min(30, matched.size() * 3);
            keywordDetail = matched.size() + " recognised skills";
            suggestions.add(job.isBlank()
                    ? "Paste a job description to get a targeted keyword match."
                    : "No known technical skills were found in the job description, so general skills were scored.");
        }
        breakdown.add(part("Keywords", keywordScore, 30, keywordDetail));

        int score = contact + sectionScore + verbScore + metricScore + lengthScore + keywordScore;
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("score", score);
        result.put("breakdown", breakdown);
        result.put("matchedKeywords", matched);
        result.put("missingKeywords", missing);
        result.put("suggestions", suggestions);
        return result;
    }

    /** Whole-term match that also works for names like "c++", "c#" and ".net". */
    static boolean containsTerm(String text, String term) {
        String start = Character.isLetterOrDigit(term.charAt(0)) ? "(?<![a-z0-9])" : "(?<![a-z])";
        return Pattern.compile(start + Pattern.quote(term) + "(?![a-z0-9+#])").matcher(text).find();
    }

    private static Map<String, Object> part(String name, int score, int max, String detail) {
        return Map.of("name", name, "score", score, "max", max, "detail", detail);
    }
}
