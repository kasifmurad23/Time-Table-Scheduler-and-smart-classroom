package com.tssc.backend.seeder;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

@Component
@Profile("dev")
@ConditionalOnProperty(prefix = "app.seed", name = "campus-demo-data", havingValue = "true")
public class CampusDemoSeedRunner implements ApplicationRunner {
    private static final Logger log = LoggerFactory.getLogger(CampusDemoSeedRunner.class);
    private final CampusDemoSeeder seeder;

    public CampusDemoSeedRunner(CampusDemoSeeder seeder) {
        this.seeder = seeder;
    }

    @Override
    public void run(ApplicationArguments args) {
        SeedPreview preview = seeder.preview();
        log.info("Campus demo seed preview dataset={} expected-records={} planned-new-from-provenance={} "
                        + "partially-verified-offerings={} demo-only-offerings={}. Exact existing natural-key matches are reused.",
                preview.datasetKey(), preview.expectedRecordTotal(), preview.expectedCreateTotal(),
                preview.partiallyVerifiedOfferings(), preview.demoOnlyOfferings());
        preview.expectedToCreate().forEach((type, count) ->
                log.info("Campus demo seed preview planned-new {}={}", type, count));
        SeedReport report = seeder.seed();
        log.info("Campus demo seed {}: created={} records across {} types; skipped={} existing records across {} types.",
                report.datasetKey(), report.createdTotal(), report.created().size(),
                report.skippedTotal(), report.skipped().size());
        report.created().forEach((type, count) -> log.info("Campus demo seed created {}={}", type, count));
        report.skipped().forEach((type, count) -> log.info("Campus demo seed skipped {}={}", type, count));
    }
}
