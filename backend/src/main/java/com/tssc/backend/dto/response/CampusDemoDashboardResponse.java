package com.tssc.backend.dto.response;

import java.util.List;

public record CampusDemoDashboardResponse(
        String datasetKey,
        long institutions,
        long departments,
        long programs,
        long academicSchemes,
        long semesterCount,
        long programSemesterCount,
        long courses,
        long courseOfferings,
        long faculty,
        long facultyQualifications,
        long sections,
        long studentStrength,
        long studentBatches,
        long classrooms,
        long laboratories,
        long firstShiftSlots,
        long secondShiftSlots,
        long schedulingConstraints,
        long provenanceRecords,
        List<ProgramSemesterCourses> coursesByProgramSemester
) {
    public record ProgramSemesterCourses(
            String institution,
            String department,
            String program,
            String schemeYear,
            int semester,
            long courses,
            long officialVerified,
            long partiallyVerified,
            long unverified,
            long demoOnly
    ) { }
}
