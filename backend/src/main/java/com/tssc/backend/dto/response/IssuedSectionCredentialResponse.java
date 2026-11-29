package com.tssc.backend.dto.response;

public record IssuedSectionCredentialResponse(String sectionId, String sectionName,
                                              String sectionCode, String passkey) {
}
