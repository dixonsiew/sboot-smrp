package org.smrp.repository;

import org.smrp.models.CommonSetup;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.stereotype.Repository;

import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;


@Repository
public class CommonSetupRepository {
    
    private final DatabaseClient databaseClient;
    
    public CommonSetupRepository(DatabaseClient databaseClient) {
        this.databaseClient = databaseClient;
    }

    public Mono<CommonSetup> findById(Long id, String table) {
        String q = "select id, code, \"desc\", ref, created_by, created_date, modified_by, modified_date, deleted, deleted_by, deleted_date from %s where id = $1 limit 1";
        q = String.format(q, table);
        return databaseClient.sql(q)
                .bind(0, id)
                .map((row, metadata) -> CommonSetup.fromRow(row))
                .one();
    }

    public Mono<CommonSetup> findByDesc(String desc, String table) {
        String q = "select t.id, t.code, t.desc, t.ref, t.created_by, t.created_date, t.modified_by, t.modified_date, t.deleted, t.deleted_by, t.deleted_date from %s t where lower(t.desc) = lower($1) limit 1";
        q = String.format(q, table);
        return databaseClient.sql(q)
                .bind(0, desc)
                .map((row, metadata) -> CommonSetup.fromRow(row))
                .one();
    }
    
    public Flux<CommonSetup> findAll(String table, int offset, int limit, String sortBy, String sortDir) {
        if (limit > 0) {
            String q = "select t.id, t.code, t.desc, t.ref, t.created_by, t.created_date, t.modified_by, t.modified_date, t.deleted, t.deleted_by, t.deleted_date from %s t where t.deleted is not true order by \"%s\" %s offset $1 limit $2";
            q = String.format(q, table, sortBy, sortDir);
            return databaseClient.sql(q)
                    .bind(0, offset)
                    .bind(1, limit)
                    .map((row, metadata) -> CommonSetup.fromRow(row))
                    .all();

        } else {
            String q = "select t.id, t.code, t.desc, t.ref, t.created_by, t.created_date, t.modified_by, t.modified_date, t.deleted, t.deleted_by, t.deleted_date from %s t where t.desc <> '' and t.deleted is not true order by t.code";
            q = String.format(q, table);
            return databaseClient.sql(q)
                    .map((row, metadata) -> CommonSetup.fromRow(row))
                    .all();
        }
    }

    public Mono<Long> count(String table) {
        String q = "select count(id) from %s t where t.deleted is not true";
        q = String.format(q, table);
        return databaseClient.sql(q)
                .map((row, metadata) -> row.get(0, Long.class))
                .one();
    }

    public Flux<CommonSetup> findByKeyword(String keyword, int offset, int limit, String sortBy, String sortDir, String table) {
        String q = "select t.id, t.code, t.desc, t.ref, t.created_by, t.created_date, t.modified_by, t.modified_date, t.deleted, t.deleted_by, t.deleted_date from %s t where (t.code ilike $1 or t.desc ilike $2 or t.ref ilike $3) and t.deleted is not true order by \"%s\" %s offset $4 limit $5";
        q = String.format(q, table, sortBy, sortDir);
        return databaseClient.sql(q)
                .bind(0, keyword)
                .bind(1, keyword)
                .bind(2, keyword)
                .bind(3, offset)
                .bind(4, limit)
                .map((row, metadata) -> CommonSetup.fromRow(row))
                .all();
    }

    public Mono<Long> countByKeyword(String keyword, String table) {
        String q = "select count(id) from %s t where (t.code ilike $1 or t.desc ilike $2 or t.ref ilike $3) and t.deleted is not true";
        q = String.format(q, table);
        return databaseClient.sql(q)
                .bind(0, keyword)
                .bind(1, keyword)
                .bind(2, keyword)
                .map((row, metadata) -> row.get(0, Long.class))
                .one();
    }

    public Mono<Void> save(CommonSetup o, String table) {
        String q = "insert into %s (id, code, \"desc\", ref, created_by, created_date) values(nextval('%s_id_seq'),$1,$2,$3,$4,now())";
        q = String.format(q, table, table);
        return databaseClient.sql(q)
                .bind(0, o.getCode())
                .bind(1, o.getDesc())
                .bind(2, o.getRef())
                .bind(3, o.getCreatedBy())
                .then();
    }

    public Mono<Void> update(CommonSetup o, String table) {
        String q = "update %s set code = $1, \"desc\" = $2, ref = $3, modified_by = $4, modified_date = now() where id = $5";
        q = String.format(q, table);
        return databaseClient.sql(q)
                .bind(0, o.getCode())
                .bind(1, o.getDesc())
                .bind(2, o.getRef())
                .bind(3, o.getModifiedBy())
                .bind(4, o.getId())
                .then();
    }

    public Mono<Void> deleteById(Long id, Long userId, String table) {
        String q = "update %s set deleted = true, deleted_by = $1, deleted_date = now() where id = $2";
        q = String.format(q, table);
        return databaseClient.sql(q)
                .bind(0, userId)
                .bind(1, id)
                .then();
    }
}
