package com.perfeccity.wallcraft.tps.internal.web;

import com.perfeccity.wallcraft.tps.api.TpsDocumentReference;
import com.perfeccity.wallcraft.tps.api.TpsGenerationApi;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Download of generated TPS documents (Project PDF screen). Generation itself is requested by the Project module. */
@RestController
@RequestMapping("/api/tps/documents")
class TpsController {

    private final TpsGenerationApi tps;

    TpsController(TpsGenerationApi tps) {
        this.tps = tps;
    }

    @GetMapping("/{documentId}")
    ResponseEntity<TpsDocumentReference> metadata(@PathVariable String documentId) {
        return ResponseEntity.of(tps.find(documentId));
    }

    @GetMapping("/{documentId}/content")
    ResponseEntity<byte[]> content(@PathVariable String documentId) {
        return tps.content(documentId)
                .map(bytes -> ResponseEntity.ok()
                        .contentType(MediaType.APPLICATION_PDF)
                        .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.inline()
                                .filename(documentId + ".pdf").build().toString())
                        .body(bytes))
                .orElse(ResponseEntity.notFound().build());
    }
}
