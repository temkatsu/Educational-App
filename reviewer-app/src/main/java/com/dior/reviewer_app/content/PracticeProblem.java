package com.dior.reviewer_app.content;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.util.List;
import java.util.Map;

@JsonIgnoreProperties(ignoreUnknown = true)
public record PracticeProblem(
    String id,
    String title,
    String statementTemplate,
    List<String> tags,
    Map<String, PracticeVariable> variables,
    List<PracticeStep> steps
) {
    public PracticeProblem {
        tags = tags == null ? List.of() : tags;
        variables = variables == null ? Map.of() : variables;
    }
}