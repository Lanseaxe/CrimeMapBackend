package kz.almaty.crimemap.dto;

import java.time.OffsetDateTime;

public record CrimeMapPointDto(
        Long rowId,
        Long sourceId,
        String districtName,
        String fullAddress,
        Double latitude,
        Double longitude,
        OffsetDateTime occurredAt,
        String primaryLabel,
        Integer year,
        Integer period,
        String quarterText,
        String severity,
        String organ,
        String statusText,
        String article,
        String cityName,
        String crimePlace,
        long offenseCount,
        long incidentCount
) {
}
