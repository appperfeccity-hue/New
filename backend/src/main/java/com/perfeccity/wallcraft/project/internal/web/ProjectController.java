package com.perfeccity.wallcraft.project.internal.web;

import com.perfeccity.wallcraft.bomcalculation.api.BomCalculationResult;
import com.perfeccity.wallcraft.project.internal.service.ProjectCommands;
import com.perfeccity.wallcraft.project.internal.service.ProjectProblem;
import com.perfeccity.wallcraft.project.internal.service.ProjectQueryService;
import com.perfeccity.wallcraft.project.internal.service.ProjectService;
import com.perfeccity.wallcraft.project.internal.service.ProjectViews;
import com.perfeccity.wallcraft.tps.api.TpsDocumentReference;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** REST API of the Consultant workspace (Consultant Canvas, Project PDF). */
@RestController
@RequestMapping("/api/project")
class ProjectController {

    private final ProjectService service;
    private final ProjectQueryService query;

    ProjectController(ProjectService service, ProjectQueryService query) {
        this.service = service;
        this.query = query;
    }

    record ActualBomRequest(List<ProjectCommands.ActualBomLineCommand> lines) {
        List<ProjectCommands.ActualBomLineCommand> safeLines() {
            return lines == null ? List.of() : lines;
        }
    }

    @GetMapping("/projects")
    List<ProjectViews.ProjectSummary> list() {
        return query.listSummaries();
    }

    @PostMapping("/projects")
    @ResponseStatus(HttpStatus.CREATED)
    ProjectViews.ProjectDetail create(@RequestBody ProjectCommands.CreateProject c) {
        return query.detail(service.create(c));
    }

    @GetMapping("/projects/{id}")
    ProjectViews.ProjectDetail get(@PathVariable String id) {
        return query.detail(id);
    }

    @PutMapping("/projects/{id}")
    ProjectViews.ProjectDetail update(@PathVariable String id, @RequestBody ProjectCommands.UpdateProject c) {
        return query.detail(service.update(id, c));
    }

    @PutMapping("/projects/{id}/customer-wall")
    ProjectViews.ProjectDetail stateWall(@PathVariable String id, @RequestBody ProjectCommands.StateWall c) {
        return query.detail(service.stateWall(id, c));
    }

    @PutMapping("/projects/{id}/layouts/{layoutId}/wall")
    ProjectViews.ProjectDetail enterWall(@PathVariable String id, @PathVariable long layoutId,
                                         @RequestBody ProjectCommands.EnterWall c) {
        service.enterWall(id, layoutId, c);
        return query.detail(id);
    }

    @PutMapping("/projects/{id}/layouts/{layoutId}/zones")
    ProjectViews.ProjectDetail resizeZones(@PathVariable String id, @PathVariable long layoutId,
                                           @RequestBody ProjectCommands.ResizeZones c) {
        service.resizeZones(id, layoutId, c);
        return query.detail(id);
    }

    @PutMapping("/projects/{id}/placements/{placementId}/colour")
    ProjectViews.ProjectDetail chooseColour(@PathVariable String id, @PathVariable long placementId,
                                            @RequestBody ProjectCommands.ChooseColour c) {
        service.chooseColour(id, placementId, c);
        return query.detail(id);
    }

    @PutMapping("/projects/{id}/wall-items/{wallItemId}/included")
    ProjectViews.ProjectDetail includeItem(@PathVariable String id, @PathVariable long wallItemId,
                                           @RequestBody ProjectCommands.IncludeItem c) {
        service.includeItem(id, wallItemId, c);
        return query.detail(id);
    }

    @PutMapping("/projects/{id}/furniture-check")
    ProjectViews.ProjectDetail checkFurniture(@PathVariable String id, @RequestBody ProjectCommands.CheckFurniture c) {
        return query.detail(service.checkFurniture(id, c));
    }

    @PostMapping("/projects/{id}/adaptations")
    ProjectViews.ProjectDetail addAdaptation(@PathVariable String id, @RequestBody ProjectCommands.AddAdaptation c) {
        service.addAdaptation(id, c);
        return query.detail(id);
    }

    @DeleteMapping("/projects/{id}/adaptations/{adaptationId}")
    ProjectViews.ProjectDetail removeAdaptation(@PathVariable String id, @PathVariable long adaptationId) {
        service.removeAdaptation(id, adaptationId);
        return query.detail(id);
    }

    @PostMapping("/projects/{id}/actual-bom/copy-reference")
    ProjectViews.ProjectDetail copyReference(@PathVariable String id) {
        service.copyReferenceBom(id);
        return query.detail(id);
    }

    @PostMapping("/projects/{id}/actual-bom/preview")
    BomCalculationResult preview(@PathVariable String id, @RequestBody ActualBomRequest r) {
        return service.previewActualBom(id, r.safeLines());
    }

    @PutMapping("/projects/{id}/actual-bom")
    ProjectViews.ProjectDetail saveBom(@PathVariable String id, @RequestBody ActualBomRequest r) {
        service.saveActualBom(id, r.safeLines());
        return query.detail(id);
    }

    @GetMapping("/projects/{id}/actual-bom/variance")
    BomCalculationResult.VarianceReport variance(@PathVariable String id) {
        return service.variance(id);
    }

    @PostMapping("/projects/{id}/actual-bom/validate")
    ProjectViews.ProjectDetail validate(@PathVariable String id) {
        return query.detail(service.validate(id));
    }

    @PostMapping("/projects/{id}/actual-bom/approve")
    ProjectViews.ProjectDetail approve(@PathVariable String id) {
        return query.detail(service.approve(id));
    }

    @PostMapping("/projects/{id}/actual-bom/protect")
    ProjectViews.ProjectDetail protect(@PathVariable String id,
                                       @RequestBody(required = false) ProjectCommands.ProtectBom c) {
        return query.detail(service.protect(id, c));
    }

    @GetMapping(value = "/projects/{id}/quotation-list")
    ResponseEntity<byte[]> quotationList(@PathVariable String id) {
        byte[] content = service.quotationList(id);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"" + id + "-quotation-list.pdf\"")
                .contentType(MediaType.APPLICATION_PDF).body(content);
    }

    @PostMapping("/projects/{id}/actual-bom/reopen")
    ProjectViews.ProjectDetail reopen(@PathVariable String id) {
        return query.detail(service.reopen(id));
    }

    @PostMapping("/projects/{id}/tps")
    @ResponseStatus(HttpStatus.CREATED)
    TpsDocumentReference generateTps(@PathVariable String id) {
        return service.generateTps(id);
    }

    @GetMapping(value = "/projects/{id}/tps/{documentId}/content", produces = MediaType.APPLICATION_PDF_VALUE)
    ResponseEntity<byte[]> tpsContent(@PathVariable String id, @PathVariable String documentId) {
        byte[] pdf = query.tpsContent(id, documentId)
                .orElseThrow(() -> ProjectProblem.notFound("TPS document " + documentId));
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"" + documentId + ".pdf\"")
                .contentType(MediaType.APPLICATION_PDF).body(pdf);
    }
}
