package com.prepforge.interview;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Built-in questions with the key ideas a good answer usually touches. */
public final class QuestionBank {
    private QuestionBank() {}

    public record Question(String text, List<String> keywords) {}

    private static Question q(String text, String... keywords) {
        return new Question(text, List.of(keywords));
    }

    private static final Map<String, List<Question>> BANK = new LinkedHashMap<>();

    static {
        BANK.put("behavioral", List.of(
                q("Tell me about yourself and why you are interested in this role.", "project", "experience", "role", "learn"),
                q("Describe a difficult bug or problem you solved.", "problem", "debug", "solution", "result"),
                q("Tell me about a disagreement in a team and how you handled it.", "team", "listen", "decision", "result"),
                q("Describe a time you missed a deadline or failed. What changed afterwards?", "deadline", "learned", "communicate", "plan"),
                q("Which project are you most proud of, and what was your own contribution?", "built", "my", "challenge", "impact"),
                q("How do you learn a new technology quickly?", "documentation", "practice", "project", "feedback")));
        BANK.put("java-spring", List.of(
                q("What is dependency injection and why does Spring use it?", "bean", "container", "constructor", "testing"),
                q("How does a HashMap work internally in Java?", "hash", "bucket", "collision", "equals"),
                q("Explain the lifecycle of a request in a Spring Boot REST API.", "filter", "dispatcher", "controller", "service"),
                q("How would you secure a Spring Boot API with JWT?", "token", "signature", "expiry", "filter"),
                q("What is the difference between checked and unchecked exceptions?", "compile", "runtime", "throws", "handle"),
                q("How do threads share data safely in Java?", "synchronized", "lock", "volatile", "concurrent")));
        BANK.put("react", List.of(
                q("What causes a React component to re-render?", "state", "props", "parent", "context"),
                q("When do you use useEffect, and what mistakes are common?", "dependency", "cleanup", "fetch", "render"),
                q("Why do lists need keys in React?", "identity", "reconciliation", "index", "update"),
                q("How would you improve a slow React page?", "profile", "memo", "lazy", "network"),
                q("How do you manage state shared by many components?", "context", "lift", "store", "server"),
                q("Where would you store an authentication token in a React app and why?", "xss", "cookie", "storage", "expiry")));
        BANK.put("dsa-concepts", List.of(
                q("Compare arrays and linked lists. When would you choose each?", "index", "insert", "memory", "complexity"),
                q("How do you detect a cycle in a graph?", "visited", "depth", "stack", "directed"),
                q("Explain dynamic programming with an example.", "subproblem", "memo", "overlap", "table"),
                q("When is binary search applicable and what is its complexity?", "sorted", "mid", "log", "boundary"),
                q("How does a heap work and where is it useful?", "priority", "insert", "log", "top"),
                q("What is the difference between BFS and DFS?", "queue", "stack", "level", "shortest")));
        BANK.put("system-design", List.of(
                q("Design a URL shortener.", "database", "unique", "cache", "scale"),
                q("Design a real-time chat application.", "websocket", "message", "queue", "storage"),
                q("How would you design a rate limiter?", "window", "token", "redis", "distributed"),
                q("What is caching and what problems can it introduce?", "invalidation", "ttl", "stale", "latency"),
                q("How would you scale a read-heavy service?", "replica", "cache", "load balancer", "index"),
                q("How would you make a payment API safe to retry?", "idempotency", "key", "transaction", "status")));
        BANK.put("databases-oop", List.of(
                q("What is a database index and what does it cost?", "lookup", "write", "tree", "storage"),
                q("Explain database transactions and ACID.", "atomic", "consistent", "isolation", "durable"),
                q("Compare SQL and document databases such as Firestore.", "schema", "join", "scale", "query"),
                q("Explain the four main ideas of object-oriented programming.", "encapsulation", "inheritance", "polymorphism", "abstraction"),
                q("What is normalization and when would you denormalize?", "duplicate", "join", "performance", "integrity"),
                q("Composition or inheritance: how do you decide?", "reuse", "coupling", "interface", "change")));
    }

    public static boolean hasCategory(String category) {
        return BANK.containsKey(category);
    }

    public static List<Question> pick(String category, int count) {
        List<Question> copy = new ArrayList<>(BANK.get(category));
        Collections.shuffle(copy);
        return copy.subList(0, Math.min(count, copy.size()));
    }
}
