package kz.almaty.crimemap.dto;

import kz.almaty.crimemap.enums.AggregationMode;

public record SummaryDto(
        AggregationMode aggregationMode,
        long totalOffenseRows,
        long totalIncidents,
        long primaryCount,
        long districtCount,
        CategoryStatDto topCrime,
        CategoryStatDto topDistrict
) {
}
