package kz.almaty.crimemap.dto;

import java.util.List;

public record FilterMetadataDto(
        List<String> districts,
        List<String> crimeNames,
        List<Integer> years,
        List<Integer> periods,
        List<String> quarterTexts,
        List<String> severities,
        List<String> statuses,
        List<String> organs,
        List<String> crimePlaces
) {
}
