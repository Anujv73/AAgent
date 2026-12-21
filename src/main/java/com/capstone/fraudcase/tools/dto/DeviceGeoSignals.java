package com.capstone.fraudcase.tools.dto;

/** Device and geolocation comparison against recent known customer patterns. */
public record DeviceGeoSignals(
        String customerRef,
        String transactionRef,
        boolean newDevice,
        long distanceKm,
        boolean impossibleTravel,
        boolean geoAnomaly,
        double confidence,
        String detail,
        String provenance) {
}
