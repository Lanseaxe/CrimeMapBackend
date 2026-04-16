package kz.almaty.crimemap.dto;

public record TrendPointDto(
        String label,
        long offenseCount,
        long incidentCount,
        long primaryCount
) {
}
