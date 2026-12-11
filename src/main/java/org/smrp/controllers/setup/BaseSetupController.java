package org.smrp.controllers.setup;

import java.util.Map;

import org.smrp.Constants;
import org.smrp.dtos.CommonSetupDto;
import org.smrp.dtos.KeywordDto;
import org.smrp.models.CommonSetup;
import org.smrp.models.CustomUserDetails;
import org.smrp.models.Pager;
import org.smrp.repository.CommonSetupRepository;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.web.server.ResponseStatusException;

import jakarta.validation.Valid;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;


public abstract class BaseSetupController {
    
    private final CommonSetupRepository commonSetupRepository;
    private final String table;

    public BaseSetupController(CommonSetupRepository commonSetupRepository, String table) {
        this.commonSetupRepository = commonSetupRepository;
        this.table = table;
    }

    public Flux<CommonSetup> lookupList() {
        return commonSetupRepository.findAll(table, 0, 0, "", "");
    }

    public Flux<CommonSetup> list(
        Integer page,
        Integer limit,
        String sorts,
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

    public Flux<CommonSetup> searchList(
        @Valid KeywordDto data,
        Integer page,
        Integer limit,
        String sorts,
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
        
        return commonSetupRepository.countByKeyword(table, key)
            .flatMapMany(total -> {
                Pager pg = Pager.from(total, page, limit);
                response.getHeaders().add(Constants.X_TOTAL_COUNT, String.valueOf(total));
                response.getHeaders().add(Constants.X_TOTAL_PAGE, String.valueOf(pg.getTotalPages()));
                return commonSetupRepository.findByKeyword(key, pg.getLowerBound(), pg.getPageSize(), fsortBy, fsortDir, table);
            });
    }

    public Mono<ResponseEntity<?>> create(
        @Valid CommonSetupDto data,
        CustomUserDetails userDetails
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

    public Mono<CommonSetup> edit(Long id) {
        return commonSetupRepository.findById(id, table)
            .switchIfEmpty(Mono.error(new ResponseStatusException(HttpStatus.NOT_FOUND, "Record not found")));
    }

    public Mono<ResponseEntity<?>> update(
        Long id,
        @Valid CommonSetupDto data,
        CustomUserDetails userDetails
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

    public Mono<ResponseEntity<?>> delete(
        Long id,
        CustomUserDetails userDetails
    ) {
        Long userId = userDetails.getId();
        ResponseEntity<?> response = ResponseEntity.ok(Map.of("success", 1));
        return commonSetupRepository.deleteById(id, userId, table)
            .thenReturn(response);
    }
}
