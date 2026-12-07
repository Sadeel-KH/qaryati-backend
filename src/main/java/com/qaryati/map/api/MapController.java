package com.qaryati.map.api;

import com.qaryati.map.application.GovernorateBoundaryService;
import com.qaryati.map.application.MapService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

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

    @Operation(summary = "List villages for the map",
            description = "Returns the villages in the lightweight form used to draw map markers. Public read.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Map villages retrieved successfully")
    })
    @GetMapping("/villages")
    public List<MapVillageResponse> getVillages() {
        return mapService.getVillages();
    }

    @Operation(summary = "List landmarks for the map",
            description = "Returns the landmarks in the lightweight form used to draw map markers. Public read.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Map landmarks retrieved successfully")
    })
    @GetMapping("/landmarks")
    public List<MapLandmarkResponse> getLandmarks() {
        return mapService.getLandmarks();
    }

    @Operation(summary = "List governorates for the map",
            description = "Returns the governorates with their boundaries for drawing on the map. Public read.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Map governorates retrieved successfully")
    })
    @GetMapping("/governorates")
    public List<MapGovernorateResponse> getGovernorates() throws IOException {
        return governorateBoundaryService.getGovernoratesForMap();
    }
}