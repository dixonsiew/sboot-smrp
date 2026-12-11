package org.smrp.controllers.setup;

import org.smrp.dtos.*;
import org.smrp.models.*;
import org.smrp.repository.CommonSetupRepository;

import org.springframework.http.ResponseEntity;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;

import jakarta.validation.Valid;
import reactor.core.publisher.*;


@Tag(name = "Setup/MaritalStatus") 
@SecurityRequirement(name = "BearerAuth")
@RestController
@RequestMapping("/api")
public class MaritalStatusController extends BaseSetupController {
    
    public MaritalStatusController(CommonSetupRepository commonSetupRepository) {
        super(commonSetupRepository, "marital_status");
    }
    
    @Schema(implementation = CommonSetup[].class)
    @GetMapping("/lookup/marital-statuses")
    public Flux<CommonSetup> lookupList() {
        return super.lookupList();
    }

    @Schema(implementation = CommonSetup[].class)
    @GetMapping("/marital-statuses")
    public Flux<CommonSetup> list(
        @RequestParam(name = "_page", defaultValue = "1") Integer page,
        @RequestParam(name = "_limit", defaultValue = "10") Integer limit,
        @RequestParam(name = "sort", required = false) String sorts,
        ServerHttpResponse response
    ) {
        return super.list(page, limit, sorts, response);
    }

    @Schema(implementation = CommonSetup[].class)
    @PostMapping("/marital-statuses")
    public Flux<CommonSetup> searchList(
        @Valid @RequestBody KeywordDto data,
        @RequestParam(name = "_page", defaultValue = "1") Integer page,
        @RequestParam(name = "_limit", defaultValue = "10") Integer limit,
        @RequestParam(name = "sort", required = false) String sorts,
        ServerHttpResponse response
    ) {
        return super.searchList(data, page, limit, sorts, response);
    }

    @PostMapping("/marital-status")
    public Mono<ResponseEntity<?>> create(
        @Valid @RequestBody CommonSetupDto data,
        @AuthenticationPrincipal CustomUserDetails userDetails
    ) {
        return super.create(data, userDetails);
    }

    @GetMapping("/marital-status/{id}")
    public Mono<CommonSetup> edit(@PathVariable Long id) {
        return super.edit(id);
    }

    @PutMapping("/marital-status/{id}")
    public Mono<ResponseEntity<?>> update(
        @PathVariable Long id,
        @Valid @RequestBody CommonSetupDto data,
        @AuthenticationPrincipal CustomUserDetails userDetails
    ) {
        return super.update(id, data, userDetails);
    }

    @DeleteMapping("/marital-status/{id}")
    public Mono<ResponseEntity<?>> delete(
        @PathVariable Long id,
        @AuthenticationPrincipal CustomUserDetails userDetails
    ) {
        return super.delete(id, userDetails);
    }
}
