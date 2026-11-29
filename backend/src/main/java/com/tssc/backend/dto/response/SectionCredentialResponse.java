package com.tssc.backend.dto.response;

public record SectionCredentialResponse(String id, String name, String code, String programName,
                                        String departmentName, String academicYear, Integer semester,
                                        Integer strength, Integer batchCount, boolean accessActive,
                                        boolean passkeySet) {
}
