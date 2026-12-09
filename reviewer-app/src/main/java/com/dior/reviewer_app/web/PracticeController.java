package com.dior.reviewer_app.web;

import com.dior.reviewer_app.content.ContentLoader;
import com.dior.reviewer_app.content.PracticeProblem;
import com.dior.reviewer_app.content.Problem;
import com.dior.reviewer_app.content.Step;
import com.dior.reviewer_app.service.Grader;
import com.dior.reviewer_app.service.PracticeGenerator;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.concurrent.ThreadLocalRandom;

@Controller
@RequestMapping("/quiz/{deckId}/practice")
public class PracticeController {

    private final ContentLoader content;
    private final Grader grader;
    private final PracticeGenerator generator;

    public PracticeController(ContentLoader content, Grader grader, PracticeGenerator generator) {
        this.content = content;
        this.grader = grader;
        this.generator = generator;
    }

    @GetMapping("/{practiceId}")
    public String start(@PathVariable String deckId, @PathVariable String practiceId, Model m) {
        long seed = ThreadLocalRandom.current().nextLong();
        PracticeProblem template = content.getPractice(deckId, practiceId);
        Problem p = generator.generate(template, seed);
        if (p.steps().isEmpty()) throw new ResponseStatusException(HttpStatus.NOT_FOUND);

        m.addAttribute("deck", content.get(deckId).deck());
        m.addAttribute("problem", p);
        m.addAttribute("firstStep", p.steps().get(0));
        m.addAttribute("total", p.steps().size());
        m.addAttribute("deckId", deckId);
        m.addAttribute("problemId", practiceId);
        m.addAttribute("formAction", "/quiz/" + deckId + "/practice/" + practiceId + "/step/");
        m.addAttribute("seed", seed);
        return "problem";
    }

    @PostMapping("/{practiceId}/step/{idx}")
    public String submit(@PathVariable String deckId, @PathVariable String practiceId,
                         @PathVariable int idx,
                         @RequestParam(required = false) String seed,
                         @RequestParam(required = false) String answer,
                         Model m) {
        long seedVal;
        try { seedVal = Long.parseLong(seed == null ? "" : seed); }
        catch (NumberFormatException e) {
            return "redirect:/quiz/" + deckId + "/practice/" + practiceId;
        }

        PracticeProblem template = content.getPractice(deckId, practiceId);
        Problem p = generator.generate(template, seedVal);
        int total = p.steps().size();
        if (idx < 1 || idx > total) throw new ResponseStatusException(HttpStatus.NOT_FOUND);

        Step step = p.steps().get(idx - 1);
        Grader.Grade g = grader.grade(step, answer);

        m.addAttribute("deckId", deckId);
        m.addAttribute("problemId", practiceId);
        m.addAttribute("formAction", "/quiz/" + deckId + "/practice/" + practiceId + "/step/");
        m.addAttribute("seed", seedVal);
        m.addAttribute("total", total);
        m.addAttribute("step", step);
        m.addAttribute("idx", idx);

        if (!g.correct()) {
            m.addAttribute("error", g.message());
            m.addAttribute("value", answer == null ? "" : answer);
            return "fragments/steps :: active";
        }

        m.addAttribute("userAnswer", answer);
        m.addAttribute("nextStep", idx < total ? p.steps().get(idx) : null);
        return "fragments/steps :: result";
    }
}