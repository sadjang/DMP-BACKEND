package com.campost.dmp.referentiel.config;



import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

import com.campost.dmp.referentiel.repository.PaysRepository;
import com.campost.dmp.referentiel.repository.SubdivisionRepository;
import com.campost.dmp.referentiel.repository.ZoneRepository;
import com.campost.dmp.referentiel.service.WorldImportService;

import java.util.List;

@Component
public class StartupDataInitializer implements ApplicationRunner {
    private static final Logger log = LoggerFactory.getLogger(StartupDataInitializer.class);

    private final PaysRepository paysRepo;
    private final ZoneRepository zoneRepo;
    private final SubdivisionRepository subdivRepo;
    private final WorldImportService importService;

    public StartupDataInitializer(PaysRepository paysRepo, ZoneRepository zoneRepo, SubdivisionRepository subdivRepo, WorldImportService importService) {
        this.paysRepo = paysRepo;
        this.zoneRepo = zoneRepo;
        this.subdivRepo = subdivRepo;
        this.importService = importService;
    }

    @Override
    @org.springframework.transaction.annotation.Transactional
    public void run(ApplicationArguments args) throws Exception {
        // No-op
    }
}
