package com.qaryati.village.api;

import com.qaryati.village.application.VillageDetailsService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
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

    @GetMapping("/names")
    public List<VillageNameResponse> listNames(@PathVariable Long villageId) {
        return service.listNames(villageId);
    }

    @PostMapping("/names")
    public ResponseEntity<VillageNameResponse> addName(@PathVariable Long villageId,
                                                       @Valid @RequestBody VillageNameRequest request) {
        VillageNameResponse created = service.addName(villageId, request);
        return ResponseEntity.created(URI.create("/api/v1/villages/" + villageId + "/names/" + created.id()))
                .body(created);
    }

    @DeleteMapping("/names/{nameId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteName(@PathVariable Long villageId, @PathVariable Long nameId) {
        service.deleteName(villageId, nameId);
    }

    @GetMapping("/relations")
    public List<VillageRelationResponse> listRelations(@PathVariable Long villageId) {
        return service.listRelations(villageId);
    }

    @PostMapping("/relations")
    public ResponseEntity<VillageRelationResponse> addRelation(@PathVariable Long villageId,
                                                               @Valid @RequestBody VillageRelationRequest request) {
        VillageRelationResponse created = service.addRelation(villageId, request);
        return ResponseEntity.created(URI.create("/api/v1/villages/" + villageId + "/relations/" + created.id()))
                .body(created);
    }

    @DeleteMapping("/relations/{relationId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteRelation(@PathVariable Long villageId, @PathVariable Long relationId) {
        service.deleteRelation(villageId, relationId);
    }
}