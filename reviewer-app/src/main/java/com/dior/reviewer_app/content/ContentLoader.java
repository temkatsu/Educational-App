package com.dior.reviewer_app.content;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.annotation.PostConstruct;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.InputStream;
import java.util.*;

@Component
public class ContentLoader {

    // ← NEW third field
    public record DeckBundle(Deck deck, List<Problem> problems, List<PracticeProblem> practiceProblems) {}

    private final ObjectMapper mapper = new ObjectMapper();
    private final PathMatchingResourcePatternResolver resolver = new PathMatchingResourcePatternResolver();
    private final Map<String, DeckBundle> decks = new LinkedHashMap<>();

    @PostConstruct
    public void load() throws IOException {
        Map<String, Resource> deckFiles     = byFolder("classpath*:content/decks/*/deck.json");
        Map<String, Resource> problemFiles  = byFolder("classpath*:content/decks/*/problems.json");
        Map<String, Resource> practiceFiles = byFolder("classpath*:content/decks/*/practice.json"); // ← NEW

        for (var entry : deckFiles.entrySet()) {
            Deck deck = read(entry.getValue(), new TypeReference<>() {});

            Resource pr   = problemFiles.get(entry.getKey());
            Resource prac = practiceFiles.get(entry.getKey());

            List<Problem> problems         = pr   == null ? List.of() : read(pr,   new TypeReference<>() {});
            List<PracticeProblem> practice = prac == null ? List.of() : read(prac, new TypeReference<>() {});

            decks.put(deck.id(), new DeckBundle(deck, problems, practice));
        }
        decks.forEach((id, b) ->
            System.out.println("Loaded deck '" + id + "' with "
                + b.problems().size() + " problem(s) and "
                + b.practiceProblems().size() + " practice template(s)"));
    }

    public Collection<DeckBundle> all() { return decks.values(); }

    public DeckBundle get(String deckId) {
        DeckBundle b = decks.get(deckId);
        if (b == null) throw new NoSuchElementException("Unknown deck: " + deckId);
        return b;
    }

    public Problem getProblem(String deckId, String problemId) {
        return get(deckId).problems().stream()
            .filter(p -> p.id().equals(problemId))
            .findFirst()
            .orElseThrow(() -> new NoSuchElementException("Unknown problem: " + problemId));
    }

    // ← NEW
    public PracticeProblem getPractice(String deckId, String practiceId) {
        return get(deckId).practiceProblems().stream()
            .filter(p -> p.id().equals(practiceId))
            .findFirst()
            .orElseThrow(() -> new NoSuchElementException("Unknown practice problem: " + practiceId));
    }

    private <T> T read(Resource res, TypeReference<T> type) throws IOException {
        try (InputStream in = res.getInputStream()) { return mapper.readValue(in, type); }
    }

    private Map<String, Resource> byFolder(String pattern) throws IOException {
        Map<String, Resource> out = new HashMap<>();
        for (Resource r : resolver.getResources(pattern)) {
            String[] parts = r.getURL().toString().split("/");
            out.put(parts[parts.length - 2], r);
        }
        return out;
    }
}