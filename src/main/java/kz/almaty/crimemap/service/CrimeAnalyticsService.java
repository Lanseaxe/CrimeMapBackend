package kz.almaty.crimemap.service;

import kz.almaty.crimemap.dto.CategoryStatDto;
import kz.almaty.crimemap.dto.CrimeFilter;
import kz.almaty.crimemap.dto.CrimeMapResponseDto;
import kz.almaty.crimemap.dto.FilterMetadataDto;
import kz.almaty.crimemap.dto.HeatmapPointDto;
import kz.almaty.crimemap.dto.SummaryDto;
import kz.almaty.crimemap.dto.TrendPointDto;
import kz.almaty.crimemap.dto.DistrictStatisticsDto;
import kz.almaty.crimemap.enums.AggregationMode;
import kz.almaty.crimemap.enums.TopCrimeTarget;
import kz.almaty.crimemap.enums.TrendGroupBy;
import kz.almaty.crimemap.repository.CrimeAnalyticsRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class CrimeAnalyticsService {

    private final CrimeAnalyticsRepository repository;

    public CrimeAnalyticsService(CrimeAnalyticsRepository repository) {
        this.repository = repository;
    }

    public CrimeMapResponseDto getMapPoints(CrimeFilter filter, Integer limit, Integer offset) {
        int safeLimit = limit == null ? 500 : Math.min(Math.max(limit, 1), 5000);
        int safeOffset = offset == null ? 0 : Math.max(offset, 0);
        long total = repository.countMapPoints(filter);
        return new CrimeMapResponseDto(
                filter.aggregationMode(),
                total,
                safeLimit,
                safeOffset,
                repository.findMapPoints(filter, safeLimit, safeOffset)
        );
    }

    public SummaryDto getSummary(CrimeFilter filter) {
        CrimeAnalyticsRepository.TotalsDto totals = repository.getTotals(filter);
        CategoryStatDto topCrime = repository.findTopCrimes(filter, 1).stream()
                .findFirst()
                .orElse(new CategoryStatDto(null, 0, 0, 0));
        CategoryStatDto topDistrict = repository.findTopDistrict(filter);
        long primaryCount = filter.aggregationMode() == AggregationMode.INCIDENTS
                ? totals.totalIncidents()
                : totals.totalOffenseRows();

        return new SummaryDto(
                filter.aggregationMode(),
                totals.totalOffenseRows(),
                totals.totalIncidents(),
                primaryCount,
                totals.districtCount(),
                topCrime,
                topDistrict
        );
    }

    public FilterMetadataDto getFilterMetadata() {
        return repository.getFilterMetadata();
    }

    public List<DistrictStatisticsDto> getDistrictStatistics(CrimeFilter filter, Integer limit) {
        int safeLimit = limit == null ? 20 : Math.min(Math.max(limit, 1), 100);
        return repository.findDistrictStatistics(filter, safeLimit);
    }

    public List<CategoryStatDto> getTopCrimes(CrimeFilter filter, TopCrimeTarget target, Integer limit) {
        int safeLimit = limit == null ? 10 : Math.min(Math.max(limit, 1), 100);
        CrimeFilter resolvedFilter = switch (target) {
            case FILTERED -> filter;
            case DISTRICT -> filter;
            case MOST_DANGEROUS_DISTRICT -> {
                CrimeFilter noDistrictFilter = withDistrict(filter, null);
                String mostDangerousDistrict = repository.findTopDistrict(noDistrictFilter).label();
                yield withDistrict(filter, mostDangerousDistrict);
            }
        };
        return repository.findTopCrimes(resolvedFilter, safeLimit);
    }

    public List<CategoryStatDto> getCrimeTypeStatistics(CrimeFilter filter, Integer limit) {
        int safeLimit = limit == null ? 20 : Math.min(Math.max(limit, 1), 200);
        return repository.findTopCrimes(filter, safeLimit);
    }

    public List<CategoryStatDto> getSeverityStatistics(CrimeFilter filter, Integer limit) {
        int safeLimit = limit == null ? 20 : Math.min(Math.max(limit, 1), 100);
        return repository.findSeverityStatistics(filter, safeLimit);
    }

    public List<HeatmapPointDto> getHeatmap(CrimeFilter filter, Integer precision, Integer limit) {
        int safePrecision = precision == null ? 3 : Math.min(Math.max(precision, 2), 5);
        int safeLimit = limit == null ? 3000 : Math.min(Math.max(limit, 1), 10000);
        return repository.findHeatmap(filter, safePrecision, safeLimit);
    }

    public List<TrendPointDto> getTrends(CrimeFilter filter, TrendGroupBy groupBy) {
        TrendGroupBy safeGroupBy = groupBy == null ? TrendGroupBy.YEAR : groupBy;
        return repository.findTrends(filter, safeGroupBy);
    }

    private CrimeFilter withDistrict(CrimeFilter filter, String districtName) {
        return new CrimeFilter(
                filter.aggregationMode(),
                districtName,
                filter.year(),
                filter.period(),
                filter.quarterText(),
                filter.severity(),
                filter.organ(),
                filter.statusText(),
                filter.crimeName(),
                filter.article(),
                filter.cityName(),
                filter.crimePlace(),
                filter.occurredFrom(),
                filter.occurredTo()
        );
    }
}
