package com.dior.reviewer_app.content;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
public record Problem(
    String id,
    String title,
    String statement,
    List<String> tags,
    List<Step> steps
) {
    public Problem {
        tags = tags == null ? List.of() : tags;
    }
}
