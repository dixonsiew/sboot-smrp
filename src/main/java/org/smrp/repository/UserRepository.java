package org.smrp.repository;

import java.util.List;
import java.util.stream.Collectors;

import org.mindrot.jbcrypt.BCrypt;
import org.smrp.models.Role;
import org.smrp.models.User;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.reactive.TransactionalOperator;

import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;


@Repository
public class UserRepository {
    
    private final DatabaseClient databaseClient;
    private final TransactionalOperator transactionalOperator;
    
    public UserRepository(DatabaseClient databaseClient, TransactionalOperator transactionalOperator) {
        this.databaseClient = databaseClient;
        this.transactionalOperator = transactionalOperator;
    }
    
    public Mono<User> findById(Long id) {
        String q = "select id, username, first_name, last_name, password, last_login from app_user where id = $1 limit 1";
        return databaseClient.sql(q)
                .bind(0, id)
                .map((row, metadata) -> User.fromRow(row))
                .one()
                .flatMap(this::setRole);
    }

    public Mono<User> findByUsername(String username) {
        String q = "select id, username, first_name, last_name, password, last_login from app_user where username = $1 limit 1";
        return databaseClient.sql(q)
                .bind(0, username)
                .map((row, metadata) -> User.fromRow(row))
                .one()
                .flatMap(this::setRole);
    }

    public Flux<User> findAll(int offset, int limit, String sortBy, String sortDir) {
        String q = "select t.id, t.username, t.first_name, t.last_name, t.password, t.last_login from app_user t order by %s %s offset $1 limit $2";
        q = String.format(q, sortBy, sortDir);
        return databaseClient.sql(q)
                .bind(0, offset)
                .bind(1, limit)
                .map((row, metadata) -> User.fromRow(row))
                .all()
                .flatMap(this::setRole);
    }

    public Mono<Long> count() {
        String q = "select count(id) from app_user";
        return databaseClient.sql(q)
                .map((row, metadata) -> row.get(0, Long.class))
                .one();
    }

    public Mono<Boolean> existsByOtherUsername(String username, Long id) {
        String q = "select exists (select 1 from app_user t where t.username = $1 and t.id <> $2)";
        return databaseClient.sql(q)
                .bind(0, username)
                .bind(1, id)
                .map((row, metadata) -> row.get(0, Boolean.class) ? Boolean.TRUE : Boolean.FALSE)
                .one();
    }

    public Mono<Boolean> existsByUsername(String username) {
        String q = "select exists (select 1 from app_user t where t.username = $1)";
        return databaseClient.sql(q)
                .bind(0, username)
                .map((row, metadata) -> row.get(0, Boolean.class) ? Boolean.TRUE : Boolean.FALSE)
                .one();
    }

    public Flux<User> findByKeyword(String keyword, int offset, int limit, String sortBy, String sortDir) {
        String q = "select t.id, t.username, t.first_name, t.last_name, t.password, t.last_login from app_user t where (t.username ilike $1 or t.first_name ilike $2 or t.last_name ilike $3) order by %s %s offset $4 limit $5";
        q = String.format(q, sortBy, sortDir);
        return databaseClient.sql(q)
                .bind(0, keyword)
                .bind(1, keyword)
                .bind(2, keyword)
                .bind(3, offset)
                .bind(4, limit)
                .map((row, metadata) -> User.fromRow(row))
                .all()
                .flatMap(user -> setRole(user));
    }

    public Mono<Long> countByKeyword(String keyword) {
        String q = "select count(id) from app_user t where (t.username ilike $1 or t.first_name ilike $2 or t.last_name ilike $3)";
        return databaseClient.sql(q)
                .bind(0, keyword)
                .bind(1, keyword)
                .bind(2, keyword)
                .map((row, metadata) -> row.get(0, Long.class))
                .one();
    }

    public Mono<Void> save(User o) {
        String pwd = BCrypt.hashpw(o.getPassword(), BCrypt.gensalt());
        Mono<Long> v1 = databaseClient.sql("insert into app_user (id, username, password, first_name, last_name, active) values(nextval('app_user_id_seq'),$1,$2,$3,$4,$5) returning id as app_user_id")
                .bind(0, o.getUsername())
                .bind(1, pwd)
                .bind(2, o.getFirstName())
                .bind(3, o.getLastName())
                .bind(4, true)
                .map((row, metadata) -> row.get("app_user_id", Long.class))
                .one();
        Mono<Void> u1 = v1.flatMap(id -> {
            List<Mono<Void>> unis = o.getRoles().stream().map(role -> 
                databaseClient.sql("insert into app_user_roles (app_user_id, roles_id) values($1, $2)")
                        .bind(0, id)
                        .bind(1, role.getId())
                        .then()).collect(Collectors.toList());
            return Flux.concat(unis).then();
        });
        return transactionalOperator.transactional(u1);
    }

    public Mono<Void> update(User o) {
        Mono<Void> u1;

        if (o.getPassword() != null && !o.getPassword().isEmpty()) {
            String pwd = BCrypt.hashpw(o.getPassword(), BCrypt.gensalt());
            u1 = databaseClient.sql("update app_user set password = $1, first_name = $2, last_name = $3 where id = $4")
                    .bind(0, pwd)
                    .bind(1, o.getFirstName())
                    .bind(2, o.getLastName())
                    .bind(3, o.getId())
                    .then();
        } else {
            u1 = databaseClient.sql("update app_user set first_name = $1, last_name = $2 where id = $3")
                    .bind(0, o.getFirstName())
                    .bind(1, o.getLastName())
                    .bind(2, o.getId())
                    .then();
        }

        Mono<Void> u2 = databaseClient.sql("delete from app_user_roles where app_user_id = $1")
                .bind(0, o.getId())
                .then();

        List<Mono<Void>> unis = o.getRoles().stream().map(role -> 
            databaseClient.sql("insert into app_user_roles (app_user_id, roles_id) values($1,$2)")
                .bind(0, o.getId())
                .bind(1, role.getId())
                .then()).collect(Collectors.toList());
        Mono<Void> u3 = Flux.concat(unis).then();

        Mono<Void> flow = u1.then(u2).then(u3);
        return transactionalOperator.transactional(flow);
    }

    public Mono<Void> deleteById(Long id) {
        String q1 = "delete from app_user_roles where app_user_id = $1";
        String q2 = "delete from app_user where id = $1";
        Mono<Void> flow = databaseClient.sql(q1)
                .bind(0, id)
                .then()
                .then(databaseClient.sql(q2)
                        .bind(0, id)
                        .then());
        return transactionalOperator.transactional(flow);
    }

    public Mono<Void> updateLastLogin(Long id) {
        String q = "update app_user set last_login = now() where id = $1";
        return databaseClient.sql(q)
                .bind(0, id)
                .then();
    }

    public Mono<Void> updatePassword(User o) {
        String pwd = BCrypt.hashpw(o.getPassword(), BCrypt.gensalt());
        String q = "update app_user set password = $1 where id = $2";
        return databaseClient.sql(q)
                .bind(0, pwd)
                .bind(1, o.getId())
                .then();
    }

    public boolean validateCredentials(User user, String password) {
        return BCrypt.checkpw(password, user.getPassword());
    }

    private Mono<User> setRole(User o) {
        String q = "select r.id, r.name from app_user_roles aur inner join role r on aur.roles_id = r.id where aur.app_user_id = $1";
        return databaseClient.sql(q)
                .bind(0, o.getId())
                .map((row, metadata) -> Role.fromRow(row))
                .all()
                .collectList()
                .map(items -> {
                    o.setRoles(items);
                    return o;
                });
    }
}
