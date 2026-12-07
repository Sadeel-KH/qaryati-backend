package com.qaryati.village.api;

import com.qaryati.village.application.VillageDetailsService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/v1/villages/{villageId}")
public class VillageDetailsController {

    private final VillageDetailsService service;

    public VillageDetailsController(VillageDetailsService service) {
        this.service = service;
    }

    @Operation(summary = "List village names",
            description = "Returns the alternative names of a village "
                    + "(alternative spellings, transliterations, former and historical names).")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Village names retrieved successfully"),
            @ApiResponse(responseCode = "404", description = "Village not found")
    })
    @GetMapping("/names")
    public List<VillageNameResponse> listNames(@PathVariable Long villageId) {
        return service.listNames(villageId);
    }

    @Operation(summary = "Add a village name",
            description = "Adds an alternative name to a village. nameType is one of ALTERNATIVE_SPELLING, "
                    + "TRANSLITERATION, FORMER or HISTORICAL. Clears the village search cache.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Village name added successfully"),
            @ApiResponse(responseCode = "400", description = "Invalid village name data"),
            @ApiResponse(responseCode = "404", description = "Village not found"),
            @ApiResponse(responseCode = "409", description = "Village name already exists")
    })
    @PreAuthorize("hasAuthority('VILLAGE_UPDATE')")
    @PostMapping("/names")
    public ResponseEntity<VillageNameResponse> addName(@PathVariable Long villageId,
                                                       @Valid @RequestBody VillageNameRequest request) {
        VillageNameResponse created = service.addName(villageId, request);
        return ResponseEntity.created(URI.create("/api/v1/villages/" + villageId + "/names/" + created.id()))
                .body(created);
    }

    @Operation(summary = "Delete a village name",
            description = "Removes an alternative name from a village. Clears the village search cache, "
                    + "so the village is no longer found by the removed name.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Village name deleted successfully"),
            @ApiResponse(responseCode = "404", description = "Village or name not found")
    })
    @PreAuthorize("hasAuthority('VILLAGE_UPDATE')")
    @DeleteMapping("/names/{nameId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteName(@PathVariable Long villageId, @PathVariable Long nameId) {
        service.deleteName(villageId, nameId);
    }

    @Operation(summary = "List village relations",
            description = "Returns the relations between this village and other villages.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Village relations retrieved successfully"),
            @ApiResponse(responseCode = "404", description = "Village not found")
    })
    @GetMapping("/relations")
    public List<VillageRelationResponse> listRelations(@PathVariable Long villageId) {
        return service.listRelations(villageId);
    }

    @Operation(summary = "Add a village relation",
            description = "Links this village to another existing village with a relation type.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Village relation added successfully"),
            @ApiResponse(responseCode = "400", description = "Invalid relation data"),
            @ApiResponse(responseCode = "404", description = "Village or related village not found")
    })
    @PreAuthorize("hasAuthority('VILLAGE_UPDATE')")
    @PostMapping("/relations")
    public ResponseEntity<VillageRelationResponse> addRelation(@PathVariable Long villageId,
                                                               @Valid @RequestBody VillageRelationRequest request) {
        VillageRelationResponse created = service.addRelation(villageId, request);
        return ResponseEntity.created(URI.create("/api/v1/villages/" + villageId + "/relations/" + created.id()))
                .body(created);
    }

    @Operation(summary = "Delete a village relation",
            description = "Removes a relation between this village and another village.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Village relation deleted successfully"),
            @ApiResponse(responseCode = "404", description = "Village or relation not found")
    })
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasAuthority('VILLAGE_UPDATE')")
    @DeleteMapping("/relations/{relationId}")
    public void deleteRelation(@PathVariable Long villageId, @PathVariable Long relationId) {
        service.deleteRelation(villageId, relationId);
    }
}