
package com.qaryati.map.application;

import java.io.IOException;
import java.io.InputStream;

import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;
import java.util.List;
import com.qaryati.map.api.MapGovernorateResponse;
import java.util.ArrayList;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import com.qaryati.village.domain.Governorate;
import com.qaryati.village.infra.GovernorateRepository;

@Service
public class GovernorateBoundaryService {

    private final JsonMapper jsonMapper = new JsonMapper();
    private final GovernorateRepository governorateRepository;

public GovernorateBoundaryService(
        GovernorateRepository governorateRepository
) {
    this.governorateRepository = governorateRepository;
}

    public JsonNode readBoundaries() throws IOException {
        ClassPathResource resource =
                new ClassPathResource("map/palestine-governorates.geojson");

        try (InputStream input = resource.getInputStream()) {
            return jsonMapper.readTree(input);
        }
    }
    public List<Governorate> findGovernoratesForBoundaries() throws IOException {
    JsonNode boundaries = readBoundaries();

    List<Governorate> governorates = governorateRepository.findAll();

    return governorates.stream()
            .filter(governorate ->
                    governorate.getNameEn() != null
                    && containsBoundaryFor(governorate.getNameEn(), boundaries))
            .toList();
}

private boolean containsBoundaryFor(String databaseName, JsonNode boundaries) {
    for (JsonNode feature : boundaries.get("features")) {
        String shapeIso = feature.get("properties")
                .get("shapeISO").asText();

        if (databaseName.equals(
                GovernorateBoundaryNames.databaseName(shapeIso))) {
            return true;
        }
    }

    return false;
}
public List<MapGovernorateResponse> getGovernoratesForMap() throws IOException {
    JsonNode boundaries = readBoundaries();
    List<Governorate> governorates = governorateRepository.findAll();

    List<MapGovernorateResponse> result = new ArrayList<>();

    for (Governorate governorate : governorates) {
        if (governorate.getNameEn() == null) {
            continue;
        }

        for (JsonNode feature : boundaries.get("features")) {
            String shapeIso = feature.get("properties")
                    .get("shapeISO").asText();

            String databaseName =
                    GovernorateBoundaryNames.databaseName(shapeIso);

            if (governorate.getNameEn().equals(databaseName)) {
                result.add(new MapGovernorateResponse(
                        governorate.getId(),
                        governorate.getNameAr(),
                        governorate.getNameEn(),
                        feature.get("geometry")
                ));
                break;
            }
        }
    }

    return result;
}
}