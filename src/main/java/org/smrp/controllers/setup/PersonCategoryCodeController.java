package org.smrp.controllers.setup;

import java.util.Map;

import org.smrp.Constants;
import org.smrp.dtos.*;
import org.smrp.models.*;
import org.smrp.repository.CommonSetupRepository;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import reactor.core.publisher.*;


@Tag(name = "Setup/Person Category Code") 
@SecurityRequirement(name = "BearerAuth")
@RestController
@RequestMapping("/api")
public class PersonCategoryCodeController {
    
    private final CommonSetupRepository commonSetupRepository;
    private final String table = "person_category_code";
    
    public PersonCategoryCodeController(CommonSetupRepository commonSetupRepository) {
        this.commonSetupRepository = commonSetupRepository;
    }
    
    @Schema(implementation = CommonSetup[].class)
    @GetMapping("/lookup/person-category-codes")
    public Flux<CommonSetup> lookupList() {
        return commonSetupRepository.findAll(table, 0, 0, "", "");
    }

    @Schema(implementation = CommonSetup[].class)
    @GetMapping("/person-category-codes")
    public Flux<CommonSetup> list(
        @RequestParam(name = "_page", defaultValue = "1") Integer page,
        @RequestParam(name = "_limit", defaultValue = "10") Integer limit,
        @RequestParam(name = "sort", required = false) String sorts,
        ServerHttpResponse response
    ) {
        String sortBy = "code";
        String sortDir = "asc";

        if (sorts != null && !sorts.isEmpty()) {
            String[] lis = sorts.split("\\$");
            String s = lis[0];
            String[] arr = s.split(":");
            sortBy = arr[0];
            sortDir = arr[1];
        }

        final String fsortBy = sortBy;
        final String fsortDir = sortDir;

        return commonSetupRepository.count(table)
            .flatMapMany(total -> {
                Pager pg = Pager.from(total, page, limit);
                response.getHeaders().add(Constants.X_TOTAL_COUNT, String.valueOf(total));
                response.getHeaders().add(Constants.X_TOTAL_PAGE, String.valueOf(pg.getTotalPages()));
                return commonSetupRepository.findAll(table, pg.getLowerBound(), pg.getPageSize(), fsortBy, fsortDir);
            });
    }

    @Schema(implementation = CommonSetup[].class)
    @PostMapping("/person-category-codes")
    public Flux<CommonSetup> searchList(
        @Valid  @RequestBody KeywordDto data,
        @RequestParam(name = "_page", defaultValue = "1") Integer page,
        @RequestParam(name = "_limit", defaultValue = "10") Integer limit,
        @RequestParam(name = "sort", required = false) String sorts,
        ServerHttpResponse response
    ) {
        String sortBy = "code";
        String sortDir = "asc";

        if (sorts != null && !sorts.isEmpty()) {
            String[] lis = sorts.split("\\$");
            String s = lis[0];
            String[] arr = s.split(":");
            sortBy = arr[0];
            sortDir = arr[1];
        }

        final String key = String.format("%%%s%%", data.getKeyword());
        final String fsortBy = sortBy;
        final String fsortDir = sortDir;
        
        return commonSetupRepository.countByKeyword(key, table)
            .flatMapMany(total -> {
                Pager pg = Pager.from(total, page, limit);
                response.getHeaders().add(Constants.X_TOTAL_COUNT, String.valueOf(total));
                response.getHeaders().add(Constants.X_TOTAL_PAGE, String.valueOf(pg.getTotalPages()));
                return commonSetupRepository.findByKeyword(key, pg.getLowerBound(), pg.getPageSize(), fsortBy, fsortDir, table);
            });
    }

    @PostMapping("/person-category-code")
    public Mono<ResponseEntity<?>> create(
        @Valid @RequestBody CommonSetupDto data,
        @AuthenticationPrincipal CustomUserDetails userDetails
    ) {
        Long userId = userDetails.getId();
        CommonSetup o = new CommonSetup();
        o.setCode(data.code());
        o.setDesc(data.desc());
        o.setRef(data.ref());
        o.setCreatedBy(userId);
        ResponseEntity<?> response = ResponseEntity.ok(Map.of("success", 1));
        return commonSetupRepository.save(o, table)
            .thenReturn(response);
    }

    @GetMapping("/person-category-code/{id}")
    public Mono<CommonSetup> edit(@PathVariable Long id) {
        return commonSetupRepository.findById(id, table)
            .switchIfEmpty(Mono.error(new ResponseStatusException(HttpStatus.NOT_FOUND, "Record not found")));
    }

    @PutMapping("/person-category-code/{id}")
    public Mono<ResponseEntity<?>> update(
        @PathVariable Long id,
        @Valid @RequestBody CommonSetupDto data,
        @AuthenticationPrincipal CustomUserDetails userDetails
    ) {
        Long userId = userDetails.getId();
        return commonSetupRepository.findById(id, table)
            .switchIfEmpty(Mono.error(new ResponseStatusException(HttpStatus.NOT_FOUND, "Record not found")))
            .flatMap(item -> {
                item.setCode(data.code());
                item.setDesc(data.desc());
                item.setRef(data.ref());
                item.setModifiedBy(userId);
                ResponseEntity<?> response = ResponseEntity.ok(Map.of("success", 1));
                return commonSetupRepository.update(item, table)
                    .thenReturn(response);
            });
    }

    @DeleteMapping("/person-category-code/{id}")
    public Mono<ResponseEntity<?>> delete(
        @PathVariable Long id,
        @AuthenticationPrincipal CustomUserDetails userDetails
    ) {
        Long userId = userDetails.getId();
        ResponseEntity<?> response = ResponseEntity.ok(Map.of("success", 1));
        return commonSetupRepository.deleteById(id, userId, table)
            .thenReturn(response);
    }
}
