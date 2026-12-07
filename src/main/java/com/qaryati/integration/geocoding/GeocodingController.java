package com.qaryati.integration.geocoding;

import com.qaryati.common.error.ResourceNotFoundException;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import org.springframework.security.access.prepost.PreAuthorize;

/**
 * Helper for editors: finds coordinates for a village name. It only SUGGESTS values,
 * it never overwrites village data (data quality policy: no silent overwrite).
 */
@RestController
@RequestMapping("/api/v1/geocoding")
@PreAuthorize("hasAuthority('GEOCODING_USE')")
public class GeocodingController {

    private final GeocodingService service;

    public GeocodingController(GeocodingService service) {
        this.service = service;
    }

    @Operation(summary = "Search coordinates by name",
            description = "Suggests coordinates for a place name. Suggestions only: village data is never "
                    + "overwritten. Requires the GEOCODING_USE permission.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Suggestions retrieved successfully"),
            @ApiResponse(responseCode = "400", description = "Invalid query or limit"),
            @ApiResponse(responseCode = "401", description = "Not authenticated"),
            @ApiResponse(responseCode = "403", description = "Missing GEOCODING_USE permission")
    })
    @GetMapping("/search")
    public List<GeoLocationResponse> search(
            @RequestParam @NotBlank @Size(max = 200) String q,
            @RequestParam(defaultValue = "5") @Min(1) @Max(GeocodingService.MAX_LIMIT) int limit) {
        return service.search(q, limit).stream().map(GeoLocationResponse::from).toList();
    }

    @Operation(summary = "Find a place by coordinates",
            description = "Suggests the place at the given latitude and longitude. Suggestion only. "
                    + "Requires the GEOCODING_USE permission.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Location retrieved successfully"),
            @ApiResponse(responseCode = "400", description = "Invalid coordinates"),
            @ApiResponse(responseCode = "401", description = "Not authenticated"),
            @ApiResponse(responseCode = "403", description = "Missing GEOCODING_USE permission"),
            @ApiResponse(responseCode = "404", description = "No location found for these coordinates")
    })
    @GetMapping("/reverse")
    public GeoLocationResponse reverse(
            @RequestParam @DecimalMin("-90.0") @DecimalMax("90.0") double lat,
            @RequestParam @DecimalMin("-180.0") @DecimalMax("180.0") double lon) {
        return service.reverse(lat, lon)
                .map(GeoLocationResponse::from)
                .orElseThrow(() -> new ResourceNotFoundException("Location", lat + "," + lon));
    }

    public record GeoLocationResponse(String displayName, double latitude, double longitude, String provider) {
        static GeoLocationResponse from(GeoLocation l) {
            return new GeoLocationResponse(l.displayName(), l.latitude(), l.longitude(), l.provider());
        }
    }
}