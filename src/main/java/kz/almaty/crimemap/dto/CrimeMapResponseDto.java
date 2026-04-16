package kz.almaty.crimemap.dto;

import kz.almaty.crimemap.enums.AggregationMode;

import java.util.List;

public record CrimeMapResponseDto(
        AggregationMode aggregationMode,
        long total,
        int limit,
        int offset,
        List<CrimeMapPointDto> items
) {
}
