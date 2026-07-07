package org.stevan.holycodetask.dao;

import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.jdbc.core.namedparam.SqlParameterSource;
import org.springframework.stereotype.Repository;
import org.stevan.holycodetask.model.Release;
import org.stevan.holycodetask.model.Status;

import java.sql.ResultSet;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public class ReleaseDaoImpl implements ReleaseDao {

    private final NamedParameterJdbcTemplate jdbc;

    public ReleaseDaoImpl(NamedParameterJdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    private static final RowMapper<Release> ROW_MAPPER = (ResultSet rs, int rowNum) -> new Release(
            rs.getLong("id"),
            rs.getString("name"),
            rs.getString("description"),
            Status.valueOf(rs.getString("status")),
            rs.getObject("release_date", LocalDate.class),
            rs.getObject("created_at", LocalDateTime.class),
            rs.getObject("last_updated_at", LocalDateTime.class)
    );

    @Override
    public List<Release> findByFilters(Status status, String name) {
        // A null filter is disabled. Parameters are cast to VARCHAR so PostgreSQL
        // can infer the type even when the bound value is null.
        String sql = """
                SELECT * FROM releases
                WHERE (CAST(:status AS VARCHAR) IS NULL OR status = CAST(:status AS VARCHAR))
                  AND (CAST(:name AS VARCHAR) IS NULL
                       OR LOWER(name) LIKE LOWER('%' || CAST(:name AS VARCHAR) || '%'))
                ORDER BY id
                """;
        SqlParameterSource params = new MapSqlParameterSource()
                .addValue("status", status != null ? status.name() : null)
                .addValue("name", name);
        return jdbc.query(sql, params, ROW_MAPPER);
    }

    @Override
    public Optional<Release> findById(Long id) {
        String sql = "SELECT * FROM releases WHERE id = :id";
        SqlParameterSource params = new MapSqlParameterSource("id", id);
        return jdbc.query(sql, params, ROW_MAPPER).stream().findFirst();
    }

    @Override
    public Release insert(Release release) {
        String sql = """
                INSERT INTO releases (name, description, status, release_date)
                VALUES (:name, :description, :status, :releaseDate)
                RETURNING *
                """;
        SqlParameterSource params = new MapSqlParameterSource()
                .addValue("name", release.name())
                .addValue("description", release.description())
                .addValue("status", release.status().name())
                .addValue("releaseDate", release.releaseDate());
        return jdbc.queryForObject(sql, params, ROW_MAPPER);
    }

    @Override
    public void update(Release release) {
        String sql = """
                UPDATE releases
                SET name = :name,
                    description = :description,
                    status = :status,
                    release_date = :releaseDate,
                    last_updated_at = now()
                WHERE id = :id
                """;
        SqlParameterSource params = new MapSqlParameterSource()
                .addValue("id", release.id())
                .addValue("name", release.name())
                .addValue("description", release.description())
                .addValue("status", release.status().name())
                .addValue("releaseDate", release.releaseDate());
        jdbc.update(sql, params);
    }

    @Override
    public boolean existsById(Long id) {
        String sql = "SELECT EXISTS(SELECT 1 FROM releases WHERE id = :id)";
        SqlParameterSource params = new MapSqlParameterSource("id", id);
        return Boolean.TRUE.equals(jdbc.queryForObject(sql, params, Boolean.class));
    }

    @Override
    public void deleteById(Long id) {
        String sql = "DELETE FROM releases WHERE id = :id";
        SqlParameterSource params = new MapSqlParameterSource("id", id);
        jdbc.update(sql, params);
    }

    @Override
    public long count() {
        Long count = jdbc.queryForObject(
                "SELECT count(*) FROM releases", new MapSqlParameterSource(), Long.class);
        return count != null ? count : 0L;
    }

    @Override
    public void deleteAll() {
        jdbc.update("DELETE FROM releases", new MapSqlParameterSource());
    }
}
