package com.perfeccity.wallcraft.tps.internal.generation;

import com.perfeccity.wallcraft.infrastructure.api.ObjectStorageApi;
import com.perfeccity.wallcraft.infrastructure.api.ObjectStorageApi.StorageOwner;
import com.perfeccity.wallcraft.infrastructure.api.PdfRenderingApi;
import com.perfeccity.wallcraft.tps.api.TpsDocumentReference;
import com.perfeccity.wallcraft.tps.api.TpsGenerationApi;
import com.perfeccity.wallcraft.tps.api.TpsGenerationRequest;
import com.perfeccity.wallcraft.tps.internal.document.TpsDocumentAssembler;
import com.perfeccity.wallcraft.tps.internal.storage.TpsDocument;
import com.perfeccity.wallcraft.tps.internal.storage.TpsDocumentRepository;
import com.perfeccity.wallcraft.tps.internal.validation.TpsRequestValidator;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Optional;

/** TPS generation sequence steps 6–9 (S2 §8.4): validate, generate PDF, store, return the document reference. */
@Service
@Transactional
public class TpsGenerationService implements TpsGenerationApi {

    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("yyyyMMdd").withZone(ZoneOffset.UTC);

    private final TpsRequestValidator validator;
    private final TpsDocumentAssembler assembler;
    private final PdfRenderingApi pdf;
    private final ObjectStorageApi storage;
    private final TpsDocumentRepository documents;

    public TpsGenerationService(TpsRequestValidator validator, TpsDocumentAssembler assembler, PdfRenderingApi pdf,
                                ObjectStorageApi storage, TpsDocumentRepository documents) {
        this.validator = validator;
        this.assembler = assembler;
        this.pdf = pdf;
        this.storage = storage;
        this.documents = documents;
    }

    @Override
    public TpsDocumentReference generate(TpsGenerationRequest request) {
        List<String> problems = validator.validate(request);
        if (!problems.isEmpty()) {
            throw new TpsRequestRejectedException(problems);
        }
        Instant now = Instant.now();
        String documentId = "TPS-" + DAY.format(now) + "-" + String.format("%05d", documents.nextDocumentNumber());
        byte[] content = pdf.render(assembler.assemble(documentId, request, now));
        String key = "documents/" + documentId + ".pdf";
        ObjectStorageApi.StoredObject stored = storage.put(StorageOwner.TPS, key, content, "application/pdf");
        TpsDocument doc = documents.save(new TpsDocument(documentId, OFFICIAL_TITLE, request.configurationDesignId(),
                request.protectionReference(), key, "application/pdf", stored.sizeBytes(), stored.sha256(), now));
        return reference(doc);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<TpsDocumentReference> find(String documentId) {
        return documents.findById(documentId).map(TpsGenerationService::reference);
    }

    @Override
    @Transactional(readOnly = true)
    public List<TpsDocumentReference> findAll(List<String> documentIds) {
        return documents.findAllById(documentIds).stream().map(TpsGenerationService::reference).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<byte[]> content(String documentId) {
        return documents.findById(documentId).flatMap(d -> storage.get(StorageOwner.TPS, d.getStorageKey()));
    }

    private static TpsDocumentReference reference(TpsDocument d) {
        return new TpsDocumentReference(d.getDocumentId(), d.getTitle(), d.getRequestSubjectId(),
                d.getProtectionReference(), d.getSizeBytes(), d.getSha256(), d.getGeneratedAt());
    }

    /** Technical input validation failed (BR-61). */
    public static class TpsRequestRejectedException extends org.springframework.web.ErrorResponseException {
        public TpsRequestRejectedException(List<String> problems) {
            super(org.springframework.http.HttpStatus.UNPROCESSABLE_ENTITY, problem(problems), null);
        }

        private static org.springframework.http.ProblemDetail problem(List<String> problems) {
            var pd = org.springframework.http.ProblemDetail.forStatusAndDetail(
                    org.springframework.http.HttpStatus.UNPROCESSABLE_ENTITY, "The TPS generation request is incomplete");
            pd.setTitle("TPS_REQUEST_INVALID");
            pd.setProperty("code", "TPS_REQUEST_INVALID");
            pd.setProperty("module", "tps");
            pd.setProperty("violations", problems);
            return pd;
        }
    }
}
