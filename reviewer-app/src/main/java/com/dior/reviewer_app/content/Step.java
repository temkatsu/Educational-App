package com.dior.reviewer_app.content;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)

public record Step(
    String id,
    String prompt,
    AnswerKind kind,
    String expected,      // canonical answer, as a string
    List<String> aliases, // extra accepted TEXT answers
    Double tolerance,     // absolute tolerance for NUMERIC (null = 1% of expected)
    String unit,          // displayed next to the input, not typed by the user
    String hint,
    String explanation
) {
    public Step {
        aliases = aliases == null ? List.of() : aliases;
    }
}