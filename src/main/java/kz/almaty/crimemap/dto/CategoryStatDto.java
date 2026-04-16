package kz.almaty.crimemap.dto;

public record CategoryStatDto(
        String label,
        long offenseCount,
        long incidentCount,
        long primaryCount
) {
}
