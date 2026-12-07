package org.smrp.repository;

import org.smrp.models.Role;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.stereotype.Repository;

import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;


@Repository
public class RoleRepository {
    
    private final DatabaseClient databaseClient;
    
    public RoleRepository(DatabaseClient databaseClient) {
        this.databaseClient = databaseClient;
    }

    public Flux<Role> findAll(String sortBy, String sortDir) {
        String q = "select id, name from role order by %s %s";
        q = String.format(q, sortBy, sortDir);
        return databaseClient.sql(q)
                .map((row, metadata) -> Role.fromRow(row))
                .all();
    }

    public Mono<Role> findById(Long id) {
        String q = "select id, name from role where id = $1 limit 1";
        return databaseClient.sql(q)
                .bind(0, id)
                .map((row, metadata) -> Role.fromRow(row))
                .one();
    }
}
