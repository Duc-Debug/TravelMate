package vn.travelmate.adapter.out.jdbc;

import java.util.List;
import org.springframework.jdbc.core.simple.JdbcClient;
import vn.travelmate.application.port.out.AttractionCatalog;
import vn.travelmate.domain.Attraction;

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
}
