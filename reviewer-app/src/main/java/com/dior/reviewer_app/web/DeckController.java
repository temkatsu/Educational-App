package com.dior.reviewer_app.web;

import com.dior.reviewer_app.content.ContentLoader;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class DeckController {

    private final ContentLoader content;

    public DeckController(ContentLoader content) {
        this.content = content;
    }

    @GetMapping("/")
    public String list(Model model) {
        model.addAttribute("decks", content.all());
        return "deck-list";
    }
}