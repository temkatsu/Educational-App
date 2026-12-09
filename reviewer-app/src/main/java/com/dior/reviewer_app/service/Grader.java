package com.dior.reviewer_app.service;

import com.dior.reviewer_app.content.Step;
import org.springframework.stereotype.Service;

import java.util.Locale;

@Service
public class Grader {

    public record Grade(boolean correct, String message) {}

    public Grade grade(Step step, String raw) {
        String submitted = raw == null ? "" : raw.trim();
        if (submitted.isEmpty()) return new Grade(false, "Type an answer first.");

        return switch (step.kind()) {
            case NUMERIC -> gradeNumeric(step, submitted);
            case TEXT    -> gradeText(step, submitted);
            case CHOICE  -> gradeText(step, submitted);
        };
    }

    private Grade gradeNumeric(Step step, String submitted) {
        double expected, actual;
        try {
            expected = Double.parseDouble(step.expected().replace(",", ""));
            actual   = Double.parseDouble(submitted.replace(",", "").replace(" ", ""));
        } catch (NumberFormatException e) {
            return new Grade(false, "That doesn't look like a number. Digits, a dot, and an optional e-notation only.");
        }
        double tol = step.tolerance() != null
            ? step.tolerance()
            : Math.max(Math.abs(expected) * 0.01, 1e-9);

        if (Math.abs(actual - expected) <= tol) {
            return new Grade(true, step.explanation());
        }
        // Don't reveal the answer, but nudge based on magnitude.
        String hint = actual == 0 ? "Check for a missing factor."
            : Math.abs(actual) > Math.abs(expected) * 10 ? "That's about 10× too large — check your unit conversion."
            : Math.abs(actual) < Math.abs(expected) / 10 ? "That's about 10× too small — check your unit conversion."
            : "Close in magnitude — recheck the arithmetic.";
        return new Grade(false, "Not quite. " + hint);
    }

    private Grade gradeText(Step step, String submitted) {
        String norm = normalize(submitted);
        if (norm.equals(normalize(step.expected()))
            || step.aliases().stream().anyMatch(a -> normalize(a).equals(norm))) {
            return new Grade(true, step.explanation());
        }
        return new Grade(false, "Not the answer I'm looking for. Try again.");
    }

    private String normalize(String s) {
        return s.trim().toLowerCase(Locale.ROOT).replaceAll("\\s+", " ");
    }
}