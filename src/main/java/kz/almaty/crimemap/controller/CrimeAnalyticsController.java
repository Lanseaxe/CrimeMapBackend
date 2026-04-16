package kz.almaty.crimemap.controller;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import kz.almaty.crimemap.dto.CategoryStatDto;
import kz.almaty.crimemap.dto.CrimeFilter;
import kz.almaty.crimemap.dto.CrimeMapResponseDto;
import kz.almaty.crimemap.dto.DistrictStatisticsDto;
import kz.almaty.crimemap.dto.FilterMetadataDto;
import kz.almaty.crimemap.dto.HeatmapPointDto;
import kz.almaty.crimemap.dto.SummaryDto;
import kz.almaty.crimemap.dto.TrendPointDto;
import kz.almaty.crimemap.enums.AggregationMode;
import kz.almaty.crimemap.enums.TopCrimeTarget;
import kz.almaty.crimemap.enums.TrendGroupBy;
import kz.almaty.crimemap.service.CrimeAnalyticsService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.OffsetDateTime;
import java.util.List;

@Validated
@RestController
@RequestMapping("/api/crimes")
public class CrimeAnalyticsController {

    private final CrimeAnalyticsService service;

    public CrimeAnalyticsController(CrimeAnalyticsService service) {
        this.service = service;
    }

    @GetMapping("/map")
    public CrimeMapResponseDto getMapPoints(
            @RequestParam(defaultValue = "OFFENSES") AggregationMode aggregationMode,
            @RequestParam(required = false) String districtName,
            @RequestParam(required = false) Integer year,
            @RequestParam(required = false) Integer period,
            @RequestParam(required = false) String quarterText,
            @RequestParam(required = false) String severity,
            @RequestParam(required = false) String organ,
            @RequestParam(required = false) String statusText,
            @RequestParam(required = false) String crimeName,
            @RequestParam(required = false) String article,
            @RequestParam(required = false) String cityName,
            @RequestParam(required = false) String crimePlace,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) OffsetDateTime occurredFrom,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) OffsetDateTime occurredTo,
            @RequestParam(defaultValue = "500") @Min(1) @Max(5000) Integer limit,
            @RequestParam(defaultValue = "0") @Min(0) Integer offset
    ) {
        return service.getMapPoints(buildFilter(
                aggregationMode, districtName, year, period, quarterText, severity, organ, statusText,
                crimeName, article, cityName, crimePlace, occurredFrom, occurredTo
        ), limit, offset);
    }

    @GetMapping("/filters")
    public FilterMetadataDto getFilters() {
        return service.getFilterMetadata();
    }

    @GetMapping("/summary")
    public SummaryDto getSummary(
            @RequestParam(defaultValue = "OFFENSES") AggregationMode aggregationMode,
            @RequestParam(required = false) String districtName,
            @RequestParam(required = false) Integer year,
            @RequestParam(required = false) Integer period,
            @RequestParam(required = false) String quarterText,
            @RequestParam(required = false) String severity,
            @RequestParam(required = false) String organ,
            @RequestParam(required = false) String statusText,
            @RequestParam(required = false) String crimeName,
            @RequestParam(required = false) String article,
            @RequestParam(required = false) String cityName,
            @RequestParam(required = false) String crimePlace,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) OffsetDateTime occurredFrom,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) OffsetDateTime occurredTo
    ) {
        return service.getSummary(buildFilter(
                aggregationMode, districtName, year, period, quarterText, severity, organ, statusText,
                crimeName, article, cityName, crimePlace, occurredFrom, occurredTo
        ));
    }

    @GetMapping("/statistics/districts")
    public List<DistrictStatisticsDto> getDistrictStatistics(
            @RequestParam(defaultValue = "OFFENSES") AggregationMode aggregationMode,
            @RequestParam(required = false) String districtName,
            @RequestParam(required = false) Integer year,
            @RequestParam(required = false) Integer period,
            @RequestParam(required = false) String quarterText,
            @RequestParam(required = false) String severity,
            @RequestParam(required = false) String organ,
            @RequestParam(required = false) String statusText,
            @RequestParam(required = false) String crimeName,
            @RequestParam(required = false) String article,
            @RequestParam(required = false) String cityName,
            @RequestParam(required = false) String crimePlace,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) OffsetDateTime occurredFrom,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) OffsetDateTime occurredTo,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) Integer limit
    ) {
        return service.getDistrictStatistics(buildFilter(
                aggregationMode, districtName, year, period, quarterText, severity, organ, statusText,
                crimeName, article, cityName, crimePlace, occurredFrom, occurredTo
        ), limit);
    }

    @GetMapping("/statistics/top-crimes")
    public List<CategoryStatDto> getTopCrimes(
            @RequestParam(defaultValue = "OFFENSES") AggregationMode aggregationMode,
            @RequestParam(defaultValue = "FILTERED") TopCrimeTarget target,
            @RequestParam(required = false) String districtName,
            @RequestParam(required = false) Integer year,
            @RequestParam(required = false) Integer period,
            @RequestParam(required = false) String quarterText,
            @RequestParam(required = false) String severity,
            @RequestParam(required = false) String organ,
            @RequestParam(required = false) String statusText,
            @RequestParam(required = false) String crimeName,
            @RequestParam(required = false) String article,
            @RequestParam(required = false) String cityName,
            @RequestParam(required = false) String crimePlace,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) OffsetDateTime occurredFrom,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) OffsetDateTime occurredTo,
            @RequestParam(defaultValue = "10") @Min(1) @Max(100) Integer limit
    ) {
        return service.getTopCrimes(buildFilter(
                aggregationMode, districtName, year, period, quarterText, severity, organ, statusText,
                crimeName, article, cityName, crimePlace, occurredFrom, occurredTo
        ), target, limit);
    }

    @GetMapping("/statistics/crime-types")
    public List<CategoryStatDto> getCrimeTypeStatistics(
            @RequestParam(defaultValue = "OFFENSES") AggregationMode aggregationMode,
            @RequestParam(required = false) String districtName,
            @RequestParam(required = false) Integer year,
            @RequestParam(required = false) Integer period,
            @RequestParam(required = false) String quarterText,
            @RequestParam(required = false) String severity,
            @RequestParam(required = false) String organ,
            @RequestParam(required = false) String statusText,
            @RequestParam(required = false) String article,
            @RequestParam(required = false) String cityName,
            @RequestParam(required = false) String crimePlace,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) OffsetDateTime occurredFrom,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) OffsetDateTime occurredTo,
            @RequestParam(defaultValue = "20") @Min(1) @Max(200) Integer limit
    ) {
        return service.getCrimeTypeStatistics(buildFilter(
                aggregationMode, districtName, year, period, quarterText, severity, organ, statusText,
                null, article, cityName, crimePlace, occurredFrom, occurredTo
        ), limit);
    }

    @GetMapping("/statistics/severity")
    public List<CategoryStatDto> getSeverityStatistics(
            @RequestParam(defaultValue = "OFFENSES") AggregationMode aggregationMode,
            @RequestParam(required = false) String districtName,
            @RequestParam(required = false) Integer year,
            @RequestParam(required = false) Integer period,
            @RequestParam(required = false) String quarterText,
            @RequestParam(required = false) String organ,
            @RequestParam(required = false) String statusText,
            @RequestParam(required = false) String crimeName,
            @RequestParam(required = false) String article,
            @RequestParam(required = false) String cityName,
            @RequestParam(required = false) String crimePlace,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) OffsetDateTime occurredFrom,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) OffsetDateTime occurredTo,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) Integer limit
    ) {
        return service.getSeverityStatistics(buildFilter(
                aggregationMode, districtName, year, period, quarterText, null, organ, statusText,
                crimeName, article, cityName, crimePlace, occurredFrom, occurredTo
        ), limit);
    }

    @GetMapping("/statistics/heatmap")
    public List<HeatmapPointDto> getHeatmap(
            @RequestParam(defaultValue = "OFFENSES") AggregationMode aggregationMode,
            @RequestParam(required = false) String districtName,
            @RequestParam(required = false) Integer year,
            @RequestParam(required = false) Integer period,
            @RequestParam(required = false) String quarterText,
            @RequestParam(required = false) String severity,
            @RequestParam(required = false) String organ,
            @RequestParam(required = false) String statusText,
            @RequestParam(required = false) String crimeName,
            @RequestParam(required = false) String article,
            @RequestParam(required = false) String cityName,
            @RequestParam(required = false) String crimePlace,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) OffsetDateTime occurredFrom,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) OffsetDateTime occurredTo,
            @RequestParam(defaultValue = "3") @Min(2) @Max(5) Integer precision,
            @RequestParam(defaultValue = "3000") @Min(1) @Max(10000) Integer limit
    ) {
        return service.getHeatmap(buildFilter(
                aggregationMode, districtName, year, period, quarterText, severity, organ, statusText,
                crimeName, article, cityName, crimePlace, occurredFrom, occurredTo
        ), precision, limit);
    }

    @GetMapping("/statistics/trends")
    public List<TrendPointDto> getTrends(
            @RequestParam(defaultValue = "OFFENSES") AggregationMode aggregationMode,
            @RequestParam(defaultValue = "YEAR") TrendGroupBy groupBy,
            @RequestParam(required = false) String districtName,
            @RequestParam(required = false) Integer year,
            @RequestParam(required = false) Integer period,
            @RequestParam(required = false) String quarterText,
            @RequestParam(required = false) String severity,
            @RequestParam(required = false) String organ,
            @RequestParam(required = false) String statusText,
            @RequestParam(required = false) String crimeName,
            @RequestParam(required = false) String article,
            @RequestParam(required = false) String cityName,
            @RequestParam(required = false) String crimePlace,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) OffsetDateTime occurredFrom,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) OffsetDateTime occurredTo
    ) {
        return service.getTrends(buildFilter(
                aggregationMode, districtName, year, period, quarterText, severity, organ, statusText,
                crimeName, article, cityName, crimePlace, occurredFrom, occurredTo
        ), groupBy);
    }

    private CrimeFilter buildFilter(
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
        return new CrimeFilter(
                aggregationMode,
                districtName,
                year,
                period,
                quarterText,
                severity,
                organ,
                statusText,
                crimeName,
                article,
                cityName,
                crimePlace,
                occurredFrom,
                occurredTo
        );
    }
}
