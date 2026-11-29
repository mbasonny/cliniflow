package com.cliniflow.migration;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.io.IOException;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/migration")
@Tag(name = "Migration", description = "Reprise de données depuis l'ancien système")
public class MigrationController {

    private final MigrationPatientsService service;

    public MigrationController(MigrationPatientsService service) {
        this.service = service;
    }

    @PostMapping(path = "/patients", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "Importer des patients depuis un export CSV d'Access")
    public RapportMigration importerPatients(@RequestParam("fichier") MultipartFile fichier) throws IOException {
        return service.importer(fichier.getInputStream());
    }
}
