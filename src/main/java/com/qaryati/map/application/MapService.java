package com.qaryati.map.application;

import com.qaryati.map.api.MapVillageResponse;
import com.qaryati.village.infra.VillageRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.qaryati.map.api.MapLandmarkResponse;
import com.qaryati.map.infra.MapLandmarkRepository;

import java.util.List;

@Service
public class MapService {
    private final MapLandmarkRepository landmarkRepository;

    private final VillageRepository villageRepository;

    public MapService(
        VillageRepository villageRepository,
        MapLandmarkRepository landmarkRepository
) {
    this.villageRepository = villageRepository;
    this.landmarkRepository = landmarkRepository;
}

    @Transactional(readOnly = true)
    public List<MapVillageResponse> getVillages() {
        return villageRepository.findAllForMap()
                .stream()
                .map(village -> new MapVillageResponse(
                        village.getId(),
                        village.getNameAr(),
                        village.getNameEn(),
                        village.getGovernorateId(),
                        village.getGovernorateNameAr(),
                        village.getLatitude(),
                        village.getLongitude()
                ))
                .toList();
    }
    @Transactional(readOnly = true)
    public List<MapLandmarkResponse> getLandmarks() {
    return landmarkRepository.findAllForMap()
            .stream()
            .map(landmark -> new MapLandmarkResponse(
                    landmark.getId(),
                    landmark.getVillageId(),
                    landmark.getNameAr(),
                    landmark.getNameEn(),
                    landmark.getLandmarkType(),
                    landmark.getLatitude(),
                    landmark.getLongitude()
            ))
            .toList();
}
}