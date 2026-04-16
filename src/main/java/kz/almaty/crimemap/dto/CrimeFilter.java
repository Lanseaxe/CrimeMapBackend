package kz.almaty.crimemap.dto;

import kz.almaty.crimemap.enums.AggregationMode;

import java.time.OffsetDateTime;

public record CrimeFilter(
        AggregationMode aggregationMode,
        String districtName,
        Integer year,
        Integer period,
        String quarterText,
        String severity,
        String organ,
        String statusText,
        String crimeName,
        String article,
        String cityName,
        String crimePlace,
        OffsetDateTime occurredFrom,
        OffsetDateTime occurredTo
) {
}
