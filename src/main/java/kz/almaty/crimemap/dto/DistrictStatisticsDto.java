package kz.almaty.crimemap.dto;

public record DistrictStatisticsDto(
        String districtName,
        long offenseCount,
        long incidentCount,
        long primaryCount,
        double sharePercent
) {
}
