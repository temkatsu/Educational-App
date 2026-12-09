package com.dior.reviewer_app.content;

public record PracticeStep(
    String id,
    String promptTemplate,
    String expression,       // SpEL formula for the expected value
    double toleranceRel,     // relative tolerance, e.g. 0.02 = ±2%
    String unitTemplate,
    String hintTemplate,
    String explanationTemplate
) {}