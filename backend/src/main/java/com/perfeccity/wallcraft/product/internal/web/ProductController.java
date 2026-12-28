package com.perfeccity.wallcraft.product.internal.web;

import com.perfeccity.wallcraft.product.api.OptionLighting;
import com.perfeccity.wallcraft.product.api.ProductClearance;
import com.perfeccity.wallcraft.product.api.ProductQueryApi;
import com.perfeccity.wallcraft.product.api.ProductRole;
import com.perfeccity.wallcraft.product.api.ProductSpecification;
import com.perfeccity.wallcraft.product.api.ProductSpecification.BomClassification;
import com.perfeccity.wallcraft.product.internal.persistence.MasterRecord;
import com.perfeccity.wallcraft.product.internal.service.MasterDataService;
import com.perfeccity.wallcraft.product.internal.service.MasterDataService.MasterType;
import com.perfeccity.wallcraft.product.internal.service.ProductQueryService;
import com.perfeccity.wallcraft.product.internal.service.SkuCommands;
import com.perfeccity.wallcraft.product.internal.service.SkuService;
import com.perfeccity.wallcraft.product.internal.sku.Sku;
import com.perfeccity.wallcraft.product.internal.attributes.SkuAttributes;
import com.perfeccity.wallcraft.product.internal.sku.SkuStatus;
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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/** REST API of the Admin workspace: SKU Master, New/Edit SKU, masters, CPD definitions. */
@RestController
@RequestMapping("/api/product")
class ProductController {

    private final SkuService skuService;
    private final MasterDataService masterData;
    private final ProductQueryService query;

    ProductController(SkuService skuService, MasterDataService masterData, ProductQueryService query) {
        this.skuService = skuService;
        this.masterData = masterData;
        this.query = query;
    }

    record SkuRequest(String familyCode, String categoryCode, String profileCode, String variantCode, String name,
                      String description, BigDecimal widthMm, BigDecimal heightMm, BigDecimal thicknessMm,
                      BigDecimal coverageSqm, String unitOfMeasure, String finishCode, String colourName,
                      String colourHex, String material, boolean installationProduct,
                      Set<BomClassification> permittedClassifications, Map<String, String> technicalSpecifications,
                      ProductRole primaryRole, String colourOfSkuId, ProductClearance clearance,
                      OptionLighting optionLighting) {

        SkuAttributes attributes() {
            return new SkuAttributes(name, description, widthMm, heightMm, thicknessMm, coverageSqm, unitOfMeasure,
                    finishCode, colourName, colourHex, material, installationProduct, permittedClassifications,
                    technicalSpecifications, primaryRole, colourOfSkuId, clearance, optionLighting);
        }
    }

    /** {@code roleLocked}: a published design uses the SKU as PRIMARY, so its role can no longer change. */
    record SkuView(ProductSpecification specification, boolean hasImage, boolean roleLocked, Instant createdAt,
                   Instant updatedAt) {
    }

    record StatusRequest(SkuStatus status) {
    }

    record MasterRequest(String code, String name, String description, Boolean active) {
    }

    record MasterView(String code, String name, String description, boolean active) {
        static MasterView of(MasterRecord r) {
            return new MasterView(r.getCode(), r.getName(), r.getDescription(), r.isActive());
        }
    }

    @GetMapping("/skus")
    List<SkuView> listSkus() {
        List<Sku> all = skuService.list();
        Set<String> locked = skuService.lockedRoles(all.stream().map(Sku::getSkuId).toList());
        return all.stream().map(s -> view(s, locked.contains(s.getSkuId()))).toList();
    }

    @GetMapping("/skus/{skuId}")
    SkuView getSku(@PathVariable String skuId) {
        return view(skuService.get(skuId));
    }

    @GetMapping("/skus/{skuId}/variants")
    List<ProductSpecification> variants(@PathVariable String skuId) {
        return query.findVariantsOf(skuId);
    }

    @PostMapping("/skus")
    @ResponseStatus(HttpStatus.CREATED)
    SkuView create(@RequestBody SkuRequest r) {
        return view(skuService.create(new SkuCommands.CreateSku(r.familyCode(), r.categoryCode(), r.profileCode(),
                r.variantCode(), r.attributes())));
    }

    @PutMapping("/skus/{skuId}")
    SkuView update(@PathVariable String skuId, @RequestBody SkuRequest r) {
        return view(skuService.update(skuId, new SkuCommands.UpdateSku(r.familyCode(), r.categoryCode(),
                r.profileCode(), r.variantCode(), r.attributes())));
    }

    @PutMapping("/skus/{skuId}/status")
    SkuView status(@PathVariable String skuId, @RequestBody StatusRequest r) {
        return view(skuService.changeStatus(skuId, r.status()));
    }

    @DeleteMapping("/skus/{skuId}")
    SkuView retire(@PathVariable String skuId) {
        return view(skuService.retire(skuId));
    }

    @PostMapping(path = "/skus/{skuId}/image", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    SkuView uploadImage(@PathVariable String skuId, @RequestParam("file") MultipartFile file) throws IOException {
        return view(skuService.attachImage(skuId, file.getBytes(), file.getContentType()));
    }

    @GetMapping("/skus/{skuId}/image")
    ResponseEntity<byte[]> image(@PathVariable String skuId) {
        return skuService.image(skuId)
                .map(bytes -> ResponseEntity.ok().contentType(MediaType.APPLICATION_OCTET_STREAM).body(bytes))
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/masters/{type}")
    List<MasterView> masters(@PathVariable String type) {
        return masterData.list(masterType(type)).stream().map(MasterView::of).toList();
    }

    @PostMapping("/masters/{type}")
    @ResponseStatus(HttpStatus.CREATED)
    MasterView createMaster(@PathVariable String type, @RequestBody MasterRequest r) {
        return MasterView.of(masterData.create(masterType(type), r.code(), r.name(), r.description()));
    }

    @PutMapping("/masters/{type}/{code}")
    MasterView updateMaster(@PathVariable String type, @PathVariable String code, @RequestBody MasterRequest r) {
        return MasterView.of(masterData.update(masterType(type), code, r.name(), r.description(),
                r.active() == null || r.active()));
    }

    @GetMapping("/parameters")
    List<ProductQueryApi.ParameterDefinition> parameters() {
        return query.parameterDefinitions();
    }

    private SkuView view(Sku sku) {
        return view(sku, !skuService.lockedRoles(List.of(sku.getSkuId())).isEmpty());
    }

    private SkuView view(Sku sku, boolean roleLocked) {
        return new SkuView(query.toSpecification(sku), sku.getImageKey() != null, roleLocked, sku.getCreatedAt(),
                sku.getUpdatedAt());
    }

    private static MasterType masterType(String type) {
        try {
            return MasterType.valueOf(type.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw com.perfeccity.wallcraft.product.internal.service.ProductProblem.notFound("Master type " + type);
        }
    }
}
