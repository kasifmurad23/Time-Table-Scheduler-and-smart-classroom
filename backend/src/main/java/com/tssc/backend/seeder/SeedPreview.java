package com.tssc.backend.seeder;

import java.util.Map;

public record SeedPreview(String datasetKey, Map<String, Integer> expectedRecords,
                          Map<String, Integer> alreadyTracked, Map<String, Integer> expectedToCreate,
                          int partiallyVerifiedOfferings, int demoOnlyOfferings) {
    public SeedPreview {
        expectedRecords = Map.copyOf(expectedRecords);
        alreadyTracked = Map.copyOf(alreadyTracked);
        expectedToCreate = Map.copyOf(expectedToCreate);
    }

    public int expectedRecordTotal() {
        return expectedRecords.values().stream().mapToInt(Integer::intValue).sum();
    }

    public int expectedCreateTotal() {
        return expectedToCreate.values().stream().mapToInt(Integer::intValue).sum();
    }
}
