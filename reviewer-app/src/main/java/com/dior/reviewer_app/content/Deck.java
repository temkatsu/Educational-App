package com.dior.reviewer_app.content;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
public record Deck(String id, String title, String description, List<String> tags) {
    public Deck {
        tags = tags == null ? List.of() : tags;
    }
}
