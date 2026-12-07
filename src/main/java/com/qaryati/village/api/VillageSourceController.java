package com.qaryati.village.api;

import com.qaryati.village.application.VillageSourceService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Pattern;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/villages/{villageId}")
@Validated
public class VillageSourceController {

    private final VillageSourceService service;

    public VillageSourceController(VillageSourceService service) {
        this.service = service;
    }

    @Operation(summary = "List village sources",
            description = "Returns the sources linked to a village, each with the type of "
                    + "information it supports.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Village sources retrieved successfully"),
            @ApiResponse(responseCode = "404", description = "Village not found")
    })
    @GetMapping("/sources")
    public List<SourceLinkResponse> getVillageSources(
            @PathVariable Long villageId
    ) {
        return service.getVillageSources(villageId);
    }

    @Operation(summary = "Link a source to a village",
            description = "Links an existing source to a village for a given type of information. "
                    + "The change is written to the audit log.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Source linked successfully"),
            @ApiResponse(responseCode = "400", description = "Invalid source link data"),
            @ApiResponse(responseCode = "404", description = "Village or source not found"),
            @ApiResponse(responseCode = "409", description = "Source is already linked for this information type")
    })
    @PostMapping("/sources")
    @PreAuthorize("hasAuthority('VILLAGE_UPDATE')")
    @ResponseStatus(HttpStatus.CREATED)
    public SourceLinkResponse addVillageSource(
            @PathVariable Long villageId,
            @Valid @RequestBody VillageSourceRequest request
    ) {
        return service.addVillageSource(villageId, request);
    }

    @Operation(summary = "Unlink a source from a village",
            description = "Removes the link between a source and a village for the given information type "
                    + "(NAME_ORIGIN, OVERVIEW, LOCATION, GEOGRAPHY or OTHER). "
                    + "The change is written to the audit log.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Source unlinked successfully"),
            @ApiResponse(responseCode = "400", description = "Invalid information type"),
            @ApiResponse(responseCode = "404", description = "Village, source or link not found")
    })
    @DeleteMapping("/sources/{sourceId}")
    @PreAuthorize("hasAuthority('VILLAGE_UPDATE')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void removeVillageSource(
            @PathVariable Long villageId,
            @PathVariable Long sourceId,
            @RequestParam
            @Pattern(
                regexp = "NAME_ORIGIN|OVERVIEW|LOCATION|GEOGRAPHY|OTHER"
            )
            String informationType
    ) {
        service.removeVillageSource(
                villageId, sourceId, informationType
        );
    }

    @Operation(summary = "List sources of a village name",
            description = "Returns the sources linked to an alternative name of a village.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Name sources retrieved successfully"),
            @ApiResponse(responseCode = "404", description = "Village or name not found")
    })
    @GetMapping("/names/{nameId}/sources")
    public List<SourceLinkResponse> getNameSources(
            @PathVariable Long villageId,
            @PathVariable Long nameId
    ) {
        return service.getNameSources(villageId, nameId);
    }

    @Operation(summary = "Link a source to a village name",
            description = "Links an existing source to an alternative name of a village. "
                    + "The change is written to the audit log.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Source linked successfully"),
            @ApiResponse(responseCode = "400", description = "Invalid source link data"),
            @ApiResponse(responseCode = "404", description = "Village, name or source not found"),
            @ApiResponse(responseCode = "409", description = "Source is already linked to this name")
    })
    @PostMapping("/names/{nameId}/sources")
    @PreAuthorize("hasAuthority('VILLAGE_UPDATE')")
    @ResponseStatus(HttpStatus.CREATED)
    public SourceLinkResponse addNameSource(
            @PathVariable Long villageId,
            @PathVariable Long nameId,
            @Valid @RequestBody VillageNameSourceRequest request
    ) {
        return service.addNameSource(villageId, nameId, request);
    }

    @Operation(summary = "Unlink a source from a village name",
            description = "Removes the link between a source and an alternative name of a village. "
                    + "The change is written to the audit log.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Source unlinked successfully"),
            @ApiResponse(responseCode = "404", description = "Village, name, source or link not found")
    })
    @DeleteMapping("/names/{nameId}/sources/{sourceId}")
    @PreAuthorize("hasAuthority('VILLAGE_UPDATE')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void removeNameSource(
            @PathVariable Long villageId,
            @PathVariable Long nameId,
            @PathVariable Long sourceId
    ) {
        service.removeNameSource(
                villageId, nameId, sourceId
        );
    }
}