package vn.travelmate.adapter.out.jdbc;

import java.util.List;
import java.util.Optional;
import org.springframework.jdbc.core.simple.JdbcClient;
import vn.travelmate.application.port.out.AttractionCatalog;
import vn.travelmate.domain.Attraction;
import vn.travelmate.domain.Destination;

public final class JdbcAttractionCatalog implements AttractionCatalog {
    private final JdbcClient jdbc;

    public JdbcAttractionCatalog(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public List<Attraction> findActive() {
        return jdbc.sql("""
                SELECT a.id, a.destination_id, a.name, a.interest, a.visit_minutes,
                       a.estimated_cost_vnd, a.active
                FROM attractions a JOIN destinations d ON a.destination_id = d.id
                WHERE a.active AND d.active
                ORDER BY a.name, a.id
                """)
                .query(Attraction.class)
                .list();
    }

    @Override
    public Optional<Attraction> findAttraction(String id) {
        return jdbc.sql("SELECT * FROM attractions WHERE id = :id")
                .param("id", id)
                .query(Attraction.class)
                .optional();
    }

    @Override
    public List<Destination> findDestinations() {
        return jdbc.sql("SELECT id, name, active FROM destinations ORDER BY name, id")
                .query(Destination.class)
                .list();
    }

    @Override
    public List<Attraction> findAttractions() {
        return jdbc.sql("SELECT * FROM attractions ORDER BY name, id")
                .query(Attraction.class)
                .list();
    }

    @Override
    public Optional<Destination> findDestination(String id) {
        return jdbc.sql("SELECT id, name, active FROM destinations WHERE id = :id")
                .param("id", id)
                .query(Destination.class)
                .optional();
    }

    @Override
    public void addDestination(Destination destination) {
        jdbc.sql("INSERT INTO destinations (id, name, active) VALUES (:id, :name, TRUE)")
                .paramSource(destination)
                .update();
    }

    @Override
    public void addAttraction(Attraction attraction) {
        jdbc.sql("""
                INSERT INTO attractions
                    (id, destination_id, name, interest, visit_minutes, estimated_cost_vnd, active)
                VALUES (:id, :destinationId, :name, :interest, :visitMinutes, :estimatedCostVnd, TRUE)
                """)
                .paramSource(attraction)
                .update();
    }

    @Override
    public boolean renameDestination(String id, String name) {
        return jdbc.sql("UPDATE destinations SET name = :name WHERE id = :id")
                .param("name", name)
                .param("id", id)
                .update() > 0;
    }

    @Override
    public boolean updateAttraction(Attraction attraction) {
        return jdbc.sql("""
                UPDATE attractions
                SET destination_id = :destinationId, name = :name, interest = :interest,
                    visit_minutes = :visitMinutes, estimated_cost_vnd = :estimatedCostVnd
                WHERE id = :id
                """)
                .paramSource(attraction)
                .update() > 0;
    }

    @Override
    public boolean deactivateDestination(String id) {
        return jdbc.sql("UPDATE destinations SET active = FALSE WHERE id = :id")
                .param("id", id)
                .update() > 0;
    }

    @Override
    public boolean deactivateAttraction(String id) {
        return jdbc.sql("UPDATE attractions SET active = FALSE WHERE id = :id")
                .param("id", id)
                .update() > 0;
    }
}
