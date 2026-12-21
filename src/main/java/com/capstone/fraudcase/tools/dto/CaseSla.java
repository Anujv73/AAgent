package com.capstone.fraudcase.tools.dto;

/** Target handling time derived from the recommended route and case attributes. */
public record CaseSla(
        String queue,
        String targetDateTime,
        long targetHours,
        String explanation,
        String provenance) {
}
