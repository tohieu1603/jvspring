package com.example.catalog_service.interfaces.rest;

import com.example.catalog_service.application.command.attr.*;
import com.example.catalog_service.application.dto.AttrDTO;
import com.example.catalog_service.application.query.attr.*;
import com.example.catalog_service.interfaces.rest.dto.CreateAttrRequest;
import com.microservices.common.dto.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/attrs")
@Tag(name = "Attributes", description = "Product attributes management")
@RequiredArgsConstructor
public class AttrController {

    // Command Handlers
    private final CreateAttrHandler createAttrHandler;
    private final AddAttrValueHandler addAttrValueHandler;
    private final DeleteAttrHandler deleteAttrHandler;

    // Query Handlers
    private final GetAttrHandler getAttrHandler;
    private final ListAttrsHandler listAttrsHandler;

    @PostMapping
    @Operation(summary = "Create attribute with values")
    public ResponseEntity<ApiResponse<AttrDTO>> create(@Valid @RequestBody CreateAttrRequest req) {
        var cmd = CreateAttrCommand.builder()
            .code(req.getCode())
            .name(req.getName())
            .type(req.getType())
            .values(req.getValues() != null ? req.getValues().stream()
                .map(v -> CreateAttrCommand.ValCmd.builder()
                    .val(v.getVal())
                    .code(v.getCode())
                    .build())
                .toList() : null)
            .build();

        Long attrId = createAttrHandler.handle(cmd);

        var query = GetAttrQuery.builder().attrId(attrId).build();
        AttrDTO attr = getAttrHandler.handle(query);

        return ResponseEntity.status(HttpStatus.CREATED)
            .body(ApiResponse.success("Attribute created", attr));
    }

    @PostMapping("/{id}/values")
    @Operation(summary = "Add value to attribute")
    public ResponseEntity<ApiResponse<AttrDTO>> addValue(
        @PathVariable Long id,
        @RequestParam String val,
        @RequestParam(required = false) String code
    ) {
        var cmd = AddAttrValueCommand.builder()
            .attrId(id)
            .val(val)
            .code(code)
            .build();

        addAttrValueHandler.handle(cmd);

        var query = GetAttrQuery.builder().attrId(id).build();
        AttrDTO attr = getAttrHandler.handle(query);

        return ResponseEntity.ok(ApiResponse.success("Value added", attr));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get attribute by ID")
    public ResponseEntity<ApiResponse<AttrDTO>> getById(@PathVariable Long id) {
        var query = GetAttrQuery.builder().attrId(id).build();
        return ResponseEntity.ok(ApiResponse.success(getAttrHandler.handle(query)));
    }

    @GetMapping("/code/{code}")
    @Operation(summary = "Get attribute by code")
    public ResponseEntity<ApiResponse<AttrDTO>> getByCode(@PathVariable String code) {
        var query = GetAttrQuery.builder().code(code).build();
        return ResponseEntity.ok(ApiResponse.success(getAttrHandler.handle(query)));
    }

    @GetMapping
    @Operation(summary = "List all attributes")
    public ResponseEntity<ApiResponse<List<AttrDTO>>> listAll() {
        var query = ListAttrsQuery.builder().build();
        return ResponseEntity.ok(ApiResponse.success(listAttrsHandler.handle(query)));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete attribute")
    public ResponseEntity<ApiResponse<Void>> delete(@PathVariable Long id) {
        var cmd = DeleteAttrCommand.builder().attrId(id).build();
        deleteAttrHandler.handle(cmd);
        return ResponseEntity.ok(ApiResponse.success("Attribute deleted", null));
    }
}
