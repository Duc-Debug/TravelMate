package vn.travelmate.application.port.out;

import java.util.List;
import vn.travelmate.domain.model.AttractionDetail;

public interface RecommendationAttractionSource {
    List<AttractionDetail> findAll();
}
