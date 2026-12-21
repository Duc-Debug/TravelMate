package vn.travelmate.adapter.out.jdbc;

import java.util.List;
import java.util.Optional;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.transaction.support.TransactionOperations;
import vn.travelmate.application.port.out.ItineraryStore;
import vn.travelmate.domain.SavedItinerary;
import vn.travelmate.domain.SavedItinerary.Visit;

public final class JdbcItineraryStore implements ItineraryStore {
    private final JdbcClient jdbc;
    private final TransactionOperations transactions;

    public JdbcItineraryStore(JdbcClient jdbc, TransactionOperations transactions) {
        this.jdbc = jdbc;
        this.transactions = transactions;
    }

    @Override
    public void save(SavedItinerary itinerary) {
        transactions.executeWithoutResult(status -> {
            jdbc.sql("INSERT INTO saved_itineraries (id, title) VALUES (:id, :title)")
                    .paramSource(itinerary)
                    .update();

            List<Visit> visits = itinerary.visits();
            for (int position = 0; position < visits.size(); position++) {
                Visit visit = visits.get(position);
                jdbc.sql("""
                        INSERT INTO saved_visits
                            (itinerary_id, visit_position, attraction_id, name, interest, visit_minutes, estimated_cost_vnd)
                        VALUES (:itineraryId, :position, :attractionId, :name, :interest, :visitMinutes, :estimatedCostVnd)
                        """)
                        .param("itineraryId", itinerary.id())
                        .param("position", position)
                        .param("attractionId", visit.attractionId())
                        .param("name", visit.name())
                        .param("interest", visit.interest())
                        .param("visitMinutes", visit.visitMinutes())
                        .param("estimatedCostVnd", visit.estimatedCostVnd())
                        .update();
            }
        });
    }

    @Override
    public Optional<SavedItinerary> find(String id) {
        return jdbc.sql("SELECT title FROM saved_itineraries WHERE id = :id")
                .param("id", id)
                .query(String.class)
                .optional()
                .map(title -> new SavedItinerary(id, title, findVisits(id)));
    }

    private List<Visit> findVisits(String id) {
        return jdbc.sql("""
                SELECT attraction_id, name, interest, visit_minutes, estimated_cost_vnd
                FROM saved_visits WHERE itinerary_id = :id ORDER BY visit_position
                """)
                .param("id", id)
                .query(Visit.class)
                .list();
    }
}
