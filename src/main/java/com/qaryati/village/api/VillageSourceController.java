
package com.qaryati.village.api;

import com.qaryati.village.application.VillageSourceService;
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

    @GetMapping("/sources")
    public List<SourceLinkResponse> getVillageSources(
            @PathVariable Long villageId
    ) {
        return service.getVillageSources(villageId);
    }

    @PostMapping("/sources")
    @PreAuthorize("hasAuthority('VILLAGE_UPDATE')")
    @ResponseStatus(HttpStatus.CREATED)
    public SourceLinkResponse addVillageSource(
            @PathVariable Long villageId,
            @Valid @RequestBody VillageSourceRequest request
    ) {
        return service.addVillageSource(villageId, request);
    }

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

    @GetMapping("/names/{nameId}/sources")
    public List<SourceLinkResponse> getNameSources(
            @PathVariable Long villageId,
            @PathVariable Long nameId
    ) {
        return service.getNameSources(villageId, nameId);
    }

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

