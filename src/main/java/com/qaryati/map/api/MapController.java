package com.qaryati.map.api;

import com.qaryati.map.application.MapService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.qaryati.map.application.GovernorateBoundaryService;
import java.io.IOException;

import java.util.List;

@RestController
@RequestMapping("/api/v1/map")
public class MapController {
    private final GovernorateBoundaryService governorateBoundaryService;

    private final MapService mapService;

public MapController(
        MapService mapService,
        GovernorateBoundaryService governorateBoundaryService
) {
    this.mapService = mapService;
    this.governorateBoundaryService = governorateBoundaryService;
}

    @GetMapping("/villages")
    public List<MapVillageResponse> getVillages() {
        return mapService.getVillages();
    }
    @GetMapping("/landmarks")
public List<MapLandmarkResponse> getLandmarks() {
    return mapService.getLandmarks();
}
@GetMapping("/governorates")
public List<MapGovernorateResponse> getGovernorates() throws IOException {
    return governorateBoundaryService.getGovernoratesForMap();
}
}