package com.perfeccity.wallcraft.product.internal.service;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.ErrorResponseException;

import java.util.List;

/** RFC 7807 problem raised by the product module when it rejects a command. */
public class ProductProblem extends ErrorResponseException {

    public ProductProblem(HttpStatus status, String code, String detail, List<String> violations) {
        super(status, body(status, code, detail, violations), null);
    }

    private static ProblemDetail body(HttpStatus status, String code, String detail, List<String> violations) {
        ProblemDetail pd = ProblemDetail.forStatusAndDetail(status, detail);
        pd.setTitle(code);
        pd.setProperty("code", code);
        pd.setProperty("module", "product");
        pd.setProperty("violations", List.copyOf(violations));
        return pd;
    }

    public static ProductProblem notFound(String what) {
        return new ProductProblem(HttpStatus.NOT_FOUND, "NOT_FOUND", what + " not found", List.of());
    }

    public static ProductProblem conflict(String code, String detail) {
        return new ProductProblem(HttpStatus.CONFLICT, code, detail, List.of());
    }

    public static ProductProblem rejected(String code, String detail, List<String> violations) {
        return new ProductProblem(HttpStatus.UNPROCESSABLE_ENTITY, code, detail, violations);
    }

    @Override
    public String getMessage() {
        return getBody().getDetail();
    }
}
