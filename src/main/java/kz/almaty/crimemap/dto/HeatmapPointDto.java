package kz.almaty.crimemap.dto;

public record HeatmapPointDto(
        double latitude,
        double longitude,
        long offenseCount,
        long incidentCount,
        long primaryCount
) {
}
