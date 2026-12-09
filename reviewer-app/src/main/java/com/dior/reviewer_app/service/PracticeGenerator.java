package com.dior.reviewer_app.service;

import com.dior.reviewer_app.content.*;
import org.springframework.context.expression.MapAccessor;
import org.springframework.expression.Expression;
import org.springframework.expression.ExpressionParser;
import org.springframework.expression.spel.standard.SpelExpressionParser;
import org.springframework.expression.spel.support.StandardEvaluationContext;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class PracticeGenerator {

    private static final ExpressionParser PARSER = new SpelExpressionParser();
    private static final Pattern PLACEHOLDER = Pattern.compile("\\{([^}]+)\\}");

    public Problem generate(PracticeProblem template, long seed) {
        Random rng = new Random(seed);
        Map<String, Double> vars = new HashMap<>();
        for (var e : template.variables().entrySet()) {
            vars.put(e.getKey(), pickValue(e.getValue(), rng));
        }

        Map<String, Double> rawResults = new HashMap<>();
        List<Step> steps = new ArrayList<>();

        for (PracticeStep ps : template.steps()) {
            double expectedRaw = eval(ps.expression(), vars, rawResults);
            rawResults.put(ps.id(), expectedRaw);

            String prompt      = substitute(ps.promptTemplate(), vars, rawResults);
            String unit        = substitute(ps.unitTemplate(), vars, rawResults);
            String hint        = substitute(ps.hintTemplate(), vars, rawResults);
            String explanation = substitute(ps.explanationTemplate(), vars, rawResults);

            double tolAbs = Math.max(Math.abs(expectedRaw) * ps.toleranceRel(), 1e-9);

            steps.add(new Step(
                ps.id(), prompt, AnswerKind.NUMERIC,
                format(expectedRaw), List.of(), tolAbs,
                unit, hint, explanation
            ));
        }

        String statement = substitute(template.statementTemplate(), vars, rawResults);
        return new Problem(template.id(), template.title(), statement, template.tags(), steps);
    }

    private double pickValue(PracticeVariable v, Random rng) {
        double raw = v.min() + rng.nextDouble() * (v.max() - v.min());
        if (v.precision() <= 0) return Math.round(raw);
        double scale = Math.pow(10, v.precision());
        return Math.round(raw * scale) / scale;
    }

    /** Bare names (mass, s1, volA) resolve via MapAccessor + map-as-root. */
    private double eval(String expr, Map<String, Double> vars, Map<String, Double> results) {
        Map<String, Double> scope = new HashMap<>(vars);
        scope.putAll(results);
        StandardEvaluationContext ctx = new StandardEvaluationContext(scope);
        ctx.addPropertyAccessor(new MapAccessor());
        Expression e = PARSER.parseExpression(expr);
        Number n = e.getValue(ctx, Number.class);
        return n == null ? 0.0 : n.doubleValue();
    }

    /** Supports {expr} and {expr|Nf} (N decimal places, e.g. {concA|3f}). */
    private String substitute(String template, Map<String, Double> vars, Map<String, Double> results) {
        if (template == null || template.isEmpty()) return template;
        Matcher m = PLACEHOLDER.matcher(template);
        StringBuilder sb = new StringBuilder();
        while (m.find()) {
            String inner = m.group(1).trim();
            String expr = inner;
            int digits = -1;
            int bar = inner.lastIndexOf('|');
            if (bar > 0 && inner.endsWith("f")) {
                expr = inner.substring(0, bar).trim();
                try { digits = Integer.parseInt(inner.substring(bar + 1, inner.length() - 1).trim()); }
                catch (NumberFormatException ignored) {}
            }
            try {
                double val = eval(expr, vars, results);
                String rendered = digits >= 0 ? String.format("%." + digits + "f", val) : format(val);
                m.appendReplacement(sb, Matcher.quoteReplacement(rendered));
            } catch (Exception ex) {
                System.err.println("Unresolved placeholder {" + inner + "}: " + ex.getMessage());
                m.appendReplacement(sb, m.group(0));
            }
        }
        m.appendTail(sb);
        return sb.toString();
    }

    private String format(double value) {
        if (value == 0) return "0";
        if (Math.abs(value) >= 1e-6 && Math.abs(value) < 1e9) {
            String s = String.format("%.6f", value);
            if (s.contains(".")) s = s.replaceAll("0+$", "").replaceAll("\\.$", "");
            return s;
        }
        return String.format("%.4e", value);
    }
}