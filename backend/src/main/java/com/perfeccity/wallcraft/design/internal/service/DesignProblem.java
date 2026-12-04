package com.perfeccity.wallcraft.design.internal.service;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.ErrorResponseException;

import java.util.List;

/** RFC 7807 problem raised by the design module when it rejects a command. */
public class DesignProblem extends ErrorResponseException {

    public DesignProblem(HttpStatus status, String code, String detail, List<String> violations) {
        super(status, body(status, code, detail, violations), null);
    }

    private static ProblemDetail body(HttpStatus status, String code, String detail, List<String> violations) {
        ProblemDetail pd = ProblemDetail.forStatusAndDetail(status, detail);
        pd.setTitle(code);
        pd.setProperty("code", code);
        pd.setProperty("module", "design");
        pd.setProperty("violations", List.copyOf(violations));
        return pd;
    }

    public static DesignProblem notFound(String what) {
        return new DesignProblem(HttpStatus.NOT_FOUND, "NOT_FOUND", what + " not found", List.of());
    }

    public static DesignProblem conflict(String code, String detail) {
        return new DesignProblem(HttpStatus.CONFLICT, code, detail, List.of());
    }

    public static DesignProblem rejected(String code, String detail, List<String> violations) {
        return new DesignProblem(HttpStatus.UNPROCESSABLE_ENTITY, code, detail, violations);
    }

    @Override
    public String getMessage() {
        return getBody().getDetail() + " " + getBody().getProperties();
    }
}
