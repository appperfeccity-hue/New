package com.perfeccity.wallcraft.project.internal.service;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.ErrorResponseException;

import java.util.List;

/** RFC 7807 problem raised by the project module when it rejects a command. */
public class ProjectProblem extends ErrorResponseException {

    public ProjectProblem(HttpStatus status, String code, String detail, List<String> violations) {
        super(status, body(status, code, detail, violations), null);
    }

    private static ProblemDetail body(HttpStatus status, String code, String detail, List<String> violations) {
        ProblemDetail pd = ProblemDetail.forStatusAndDetail(status, detail);
        pd.setTitle(code);
        pd.setProperty("code", code);
        pd.setProperty("module", "project");
        pd.setProperty("violations", List.copyOf(violations));
        return pd;
    }

    public static ProjectProblem notFound(String what) {
        return new ProjectProblem(HttpStatus.NOT_FOUND, "NOT_FOUND", what + " not found", List.of());
    }

    public static ProjectProblem conflict(String code, String detail) {
        return new ProjectProblem(HttpStatus.CONFLICT, code, detail, List.of());
    }

    public static ProjectProblem rejected(String code, String detail, List<String> violations) {
        return new ProjectProblem(HttpStatus.UNPROCESSABLE_ENTITY, code, detail, violations);
    }

    @Override
    public String getMessage() {
        return getBody().getDetail() + " " + getBody().getProperties();
    }
}
