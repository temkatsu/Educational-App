package com.dior.reviewer_app.web;

import com.dior.reviewer_app.content.ContentLoader;
import com.dior.reviewer_app.content.Problem;
import com.dior.reviewer_app.content.Step;
import com.dior.reviewer_app.service.Grader;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@Controller
@RequestMapping("/quiz")
public class QuizController {

    private final ContentLoader content;
    private final Grader grader;

    public QuizController(ContentLoader content, Grader grader) {
        this.content = content;
        this.grader = grader;
    }

    @GetMapping("/{deckId}")
    public String problems(@PathVariable String deckId, Model m) {
        var bundle = content.get(deckId);
        m.addAttribute("deck", bundle.deck());
        m.addAttribute("problems", bundle.problems());
        m.addAttribute("practiceProblems", bundle.practiceProblems());
        return "quiz-index";
    }

    @GetMapping("/{deckId}/{problemId}")
    public String problem(@PathVariable String deckId, @PathVariable String problemId, Model m) {
        Problem p = content.getProblem(deckId, problemId);
        if (p.steps().isEmpty()) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "No steps");
        m.addAttribute("deck", content.get(deckId).deck());
        m.addAttribute("problem", p);
        m.addAttribute("firstStep", p.steps().get(0));
        m.addAttribute("total", p.steps().size());
        m.addAttribute("deckId", deckId);
        m.addAttribute("problemId", problemId);
        m.addAttribute("formAction", "/quiz/" + deckId + "/" + problemId + "/step/");
        return "problem";
    }

    @PostMapping("/{deckId}/{problemId}/step/{idx}")
    public String submit(@PathVariable String deckId, @PathVariable String problemId,
                         @PathVariable int idx, @RequestParam String answer, Model m) {
        Problem p = content.getProblem(deckId, problemId);
        int total = p.steps().size();
        if (idx < 1 || idx > total) throw new ResponseStatusException(HttpStatus.NOT_FOUND);

        Step step = p.steps().get(idx - 1);
        Grader.Grade g = grader.grade(step, answer);

        m.addAttribute("deckId", deckId);
        m.addAttribute("problemId", problemId);
        m.addAttribute("formAction", "/quiz/" + deckId + "/" + problemId + "/step/");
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