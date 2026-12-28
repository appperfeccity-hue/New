package com.perfeccity.wallcraft.design.internal.web;

import com.perfeccity.wallcraft.bomcalculation.api.BomCalculationResult;
import com.perfeccity.wallcraft.design.internal.geometry.GeometryInput;
import com.perfeccity.wallcraft.design.internal.geometry.dxf.DxfDocument;
import com.perfeccity.wallcraft.design.internal.service.DesignCommands;
import com.perfeccity.wallcraft.design.internal.service.DesignQueryService;
import com.perfeccity.wallcraft.design.internal.service.DesignService;
import com.perfeccity.wallcraft.design.internal.service.DesignViews;
import com.perfeccity.wallcraft.design.internal.template.WallType;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.math.BigDecimal;
import java.util.List;

/** REST API of the Designer workspace (Designer Canvas / Mini CAD, Design Library — Designer). */
@RestController
@RequestMapping("/api/design")
class DesignController {

    private final DesignService service;
    private final DesignQueryService query;

    DesignController(DesignService service, DesignQueryService query) {
        this.service = service;
        this.query = query;
    }

    record CreateRequest(String name, String description, WallType wallType) {
    }

    record UpdateRequest(String name, String description) {
    }

    record CopyRequest(String name) {
    }

    record ResizeRequest(BigDecimal widthMm, BigDecimal heightMm, boolean confirmReset) {
    }

    record GeometryRequest(List<String> entityIds, GeometryInput.SourceUnit unit, double originX, double originY,
                           boolean confirmReset) {
    }

    record ReferenceBomRequest(List<DesignCommands.ReferenceBomLineCommand> lines) {
        List<DesignCommands.ReferenceBomLineCommand> safeLines() {
            return lines == null ? List.of() : lines;
        }
    }

    record DxfEntityView(String id, String type, String layer, boolean supported, double[] bounds, Object geometry) {
    }

    record DxfView(String unit, boolean unitDeclared, List<DxfEntityView> entities) {
        static DxfView of(DxfDocument doc) {
            return new DxfView(doc.unit().name(), doc.unitDeclared(), doc.entities().stream()
                    .map(e -> new DxfEntityView(e.id(), e.type(), e.layer(), e.supported(), e.bounds(), e.primitive()))
                    .toList());
        }
    }

    @GetMapping("/designs")
    List<DesignViews.DesignSummary> list() {
        return query.listAll();
    }

    @PostMapping("/designs")
    @ResponseStatus(HttpStatus.CREATED)
    DesignViews.DesignDetail create(@RequestBody CreateRequest r) {
        return query.detail(service.create(new DesignCommands.CreateDesign(r.name(), r.description(), r.wallType()))
                .getDesignId());
    }

    @GetMapping("/designs/{designId}")
    DesignViews.DesignDetail get(@PathVariable String designId) {
        return query.detail(designId);
    }

    @PutMapping("/designs/{designId}")
    DesignViews.DesignDetail update(@PathVariable String designId, @RequestBody UpdateRequest r) {
        service.update(designId, new DesignCommands.UpdateDesign(r.name(), r.description()));
        return query.detail(designId);
    }

    @DeleteMapping("/designs/{designId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void delete(@PathVariable String designId) {
        service.delete(designId);
    }

    @PutMapping("/designs/{designId}/facts")
    DesignViews.DesignDetail describe(@PathVariable String designId, @RequestBody DesignCommands.DescribeDesign r) {
        service.describe(designId, r);
        return query.detail(designId);
    }

    @PutMapping("/designs/{designId}/layouts/{layoutId}/wall")
    DesignViews.DesignDetail wall(@PathVariable String designId, @PathVariable long layoutId,
                                  @RequestBody DesignCommands.PlaceOnWall r) {
        service.placeOnWall(designId, layoutId, r);
        return query.detail(designId);
    }

    @PostMapping("/designs/{designId}/layouts/{layoutId}/wall-items")
    @ResponseStatus(HttpStatus.CREATED)
    DesignViews.DesignDetail addWallItem(@PathVariable String designId, @PathVariable long layoutId,
                                         @RequestBody DesignCommands.WallItemCommand r) {
        service.addWallItem(designId, layoutId, r);
        return query.detail(designId);
    }

    @PutMapping("/designs/{designId}/wall-items/{wallItemId}")
    DesignViews.DesignDetail updateWallItem(@PathVariable String designId, @PathVariable long wallItemId,
                                            @RequestBody DesignCommands.WallItemCommand r) {
        service.updateWallItem(designId, wallItemId, r);
        return query.detail(designId);
    }

    @DeleteMapping("/designs/{designId}/wall-items/{wallItemId}")
    DesignViews.DesignDetail deleteWallItem(@PathVariable String designId, @PathVariable long wallItemId) {
        service.deleteWallItem(designId, wallItemId);
        return query.detail(designId);
    }

    @PutMapping("/designs/{designId}/zones/{zoneId}/limits")
    DesignViews.DesignDetail limits(@PathVariable String designId, @PathVariable long zoneId,
                                    @RequestBody DesignCommands.LimitZone r) {
        service.limitZone(designId, zoneId, r);
        return query.detail(designId);
    }

    @PutMapping("/designs/{designId}/placements/{placementId}/colours")
    DesignViews.DesignDetail colours(@PathVariable String designId, @PathVariable long placementId,
                                     @RequestBody DesignCommands.OfferColours r) {
        service.offerColours(designId, placementId, r);
        return query.detail(designId);
    }

    @PutMapping("/designs/{designId}/layouts/{layoutId}")
    DesignViews.DesignDetail resize(@PathVariable String designId, @PathVariable long layoutId,
                                    @RequestBody ResizeRequest r) {
        service.resize(designId, layoutId, new DesignCommands.ResizeLayout(r.widthMm(), r.heightMm(), r.confirmReset()));
        return query.detail(designId);
    }

    @PostMapping(path = "/designs/{designId}/layouts/{layoutId}/dxf", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    DxfView uploadDxf(@PathVariable String designId, @PathVariable long layoutId,
                      @RequestParam("file") MultipartFile file) throws IOException {
        return DxfView.of(service.uploadDxf(designId, layoutId, file.getOriginalFilename(), file.getBytes()));
    }

    @GetMapping("/designs/{designId}/layouts/{layoutId}/dxf")
    DxfView dxf(@PathVariable String designId, @PathVariable long layoutId) {
        return DxfView.of(service.dxf(designId, layoutId));
    }

    @PostMapping("/designs/{designId}/layouts/{layoutId}/geometry")
    DesignViews.DesignDetail geometry(@PathVariable String designId, @PathVariable long layoutId,
                                      @RequestBody GeometryRequest r) {
        service.processGeometry(designId, layoutId, new DesignCommands.ProcessGeometry(r.entityIds(), r.unit(),
                r.originX(), r.originY(), r.confirmReset()));
        return query.detail(designId);
    }

    @PostMapping("/designs/{designId}/zones/{zoneId}/placements")
    @ResponseStatus(HttpStatus.CREATED)
    DesignViews.DesignDetail addPlacement(@PathVariable String designId, @PathVariable long zoneId,
                                          @RequestBody DesignCommands.PlacementCommand r) {
        service.addPlacement(designId, zoneId, r);
        return query.detail(designId);
    }

    @PutMapping("/designs/{designId}/placements/{placementId}")
    DesignViews.DesignDetail updatePlacement(@PathVariable String designId, @PathVariable long placementId,
                                             @RequestBody DesignCommands.PlacementCommand r) {
        service.updatePlacement(designId, placementId, r);
        return query.detail(designId);
    }

    @DeleteMapping("/designs/{designId}/placements/{placementId}")
    DesignViews.DesignDetail deletePlacement(@PathVariable String designId, @PathVariable long placementId) {
        service.deletePlacement(designId, placementId);
        return query.detail(designId);
    }

    @PostMapping("/designs/{designId}/reference-bom/validate")
    BomCalculationResult validateReferenceBom(@PathVariable String designId, @RequestBody ReferenceBomRequest r) {
        return service.previewReferenceBom(designId, r.safeLines());
    }

    @PutMapping("/designs/{designId}/reference-bom")
    DesignViews.DesignDetail saveReferenceBom(@PathVariable String designId, @RequestBody ReferenceBomRequest r) {
        service.saveReferenceBom(designId, r.safeLines());
        return query.detail(designId);
    }

    @PostMapping("/designs/{designId}/publish")
    DesignViews.DesignDetail publish(@PathVariable String designId) {
        service.publish(designId);
        return query.detail(designId);
    }

    @PostMapping("/designs/{designId}/copy")
    @ResponseStatus(HttpStatus.CREATED)
    DesignViews.DesignDetail copy(@PathVariable String designId, @RequestBody(required = false) CopyRequest r) {
        return query.detail(service.copy(designId, new DesignCommands.CopyDesign(r == null ? null : r.name()))
                .getDesignId());
    }

    @PostMapping("/designs/{designId}/unpublish")
    DesignViews.DesignDetail unpublish(@PathVariable String designId) {
        service.unpublish(designId);
        return query.detail(designId);
    }
}
