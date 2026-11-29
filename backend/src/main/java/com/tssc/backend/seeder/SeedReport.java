package com.tssc.backend.seeder;

import java.util.Map;

public record SeedReport(String datasetKey, Map<String, Integer> created, Map<String, Integer> skipped) {
    public SeedReport {
        created = Map.copyOf(created);
        skipped = Map.copyOf(skipped);
    }

    public int createdTotal() {
        return created.values().stream().mapToInt(Integer::intValue).sum();
    }

    public int skippedTotal() {
        return skipped.values().stream().mapToInt(Integer::intValue).sum();
    }
}
