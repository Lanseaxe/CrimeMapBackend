package kz.almaty.crimemap.repository;

import kz.almaty.crimemap.dto.CategoryStatDto;
import kz.almaty.crimemap.dto.CrimeFilter;
import kz.almaty.crimemap.dto.CrimeMapPointDto;
import kz.almaty.crimemap.dto.DistrictStatisticsDto;
import kz.almaty.crimemap.dto.FilterMetadataDto;
import kz.almaty.crimemap.dto.HeatmapPointDto;
import kz.almaty.crimemap.dto.TrendPointDto;
import kz.almaty.crimemap.enums.AggregationMode;
import kz.almaty.crimemap.enums.TrendGroupBy;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;

@Repository
public class CrimeAnalyticsRepository {

    private static final String CRIME_LABEL = "COALESCE(crime_name, crime_code, 'Unknown')";
    private final NamedParameterJdbcTemplate jdbcTemplate;

    public CrimeAnalyticsRepository(NamedParameterJdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public long countMapPoints(CrimeFilter filter) {
        String sql;
        if (filter.aggregationMode() == AggregationMode.INCIDENTS) {
            sql = """
                    SELECT COUNT(DISTINCT source_id)
                    FROM crimes
                    WHERE latitude IS NOT NULL
                      AND longitude IS NOT NULL
                    """ + buildWhereClause(filter);
        } else {
            sql = """
                    SELECT COUNT(*)
                    FROM crimes
                    WHERE latitude IS NOT NULL
                      AND longitude IS NOT NULL
                    """ + buildWhereClause(filter);
        }

        Long result = jdbcTemplate.queryForObject(sql, buildParams(filter), Long.class);
        return result == null ? 0L : result;
    }

    public List<CrimeMapPointDto> findMapPoints(CrimeFilter filter, int limit, int offset) {
        String sql;

        if (filter.aggregationMode() == AggregationMode.INCIDENTS) {
            sql = """
                    SELECT
                        NULL::bigint AS row_id,
                        source_id,
                        MAX(district_name) AS district_name,
                        MAX(full_address) AS full_address,
                        MAX(latitude) AS latitude,
                        MAX(longitude) AS longitude,
                        MIN(occurred_at) AS occurred_at,
                    """
                    + "    STRING_AGG(DISTINCT " + CRIME_LABEL + ", ', ') AS primary_label,\n"
                    + """
                        MAX(year) AS year,
                        MAX(period) AS period,
                        MAX(quarter_text) AS quarter_text,
                        MAX(severity) AS severity,
                        MAX(organ) AS organ,
                        MAX(status_text) AS status_text,
                        STRING_AGG(DISTINCT article, ', ') AS article,
                        MAX(city_name) AS city_name,
                        MAX(crime_place) AS crime_place,
                        COUNT(*) AS offense_count,
                        COUNT(DISTINCT source_id) AS incident_count
                    FROM crimes
                    WHERE latitude IS NOT NULL
                      AND longitude IS NOT NULL
                    """
                    + buildWhereClause(filter)
                    + """
                    GROUP BY source_id
                    ORDER BY MIN(occurred_at) DESC NULLS LAST, source_id DESC
                    LIMIT :limit OFFSET :offset
                    """;
        } else {
            sql = """
                    SELECT
                        row_id,
                        source_id,
                        district_name,
                        full_address,
                        latitude,
                        longitude,
                        occurred_at,
                    """
                    + "    " + CRIME_LABEL + " AS primary_label,\n"
                    + """
                        year,
                        period,
                        quarter_text,
                        severity,
                        organ,
                        status_text,
                        article,
                        city_name,
                        crime_place,
                        1 AS offense_count,
                        1 AS incident_count
                    FROM crimes
                    WHERE latitude IS NOT NULL
                      AND longitude IS NOT NULL
                    """
                    + buildWhereClause(filter)
                    + """
                    ORDER BY occurred_at DESC NULLS LAST, row_id DESC
                    LIMIT :limit OFFSET :offset
                    """;
        }

        MapSqlParameterSource params = buildParams(filter)
                .addValue("limit", limit)
                .addValue("offset", offset);

        return jdbcTemplate.query(sql, params, (rs, rowNum) -> mapCrimeMapPoint(rs));
    }

    public List<DistrictStatisticsDto> findDistrictStatistics(CrimeFilter filter, int limit) {
        String primaryCountExpr = primaryCountExpression("source_id", filter.aggregationMode());

        String sql = """
                WITH filtered AS (
                    SELECT *
                    FROM crimes
                    WHERE district_name IS NOT NULL AND district_name <> ''
                """
                + buildWhereClause(filter)
                + """
                ),
                totals AS (
                """
                + "    SELECT " + primaryCountExpr + " AS primary_total\n"
                + """
                    FROM filtered
                )
                SELECT
                    district_name,
                    COUNT(*) AS offense_count,
                    COUNT(DISTINCT source_id) AS incident_count,
                """
                + "    " + primaryCountExpr + " AS primary_count,\n"
                + """
                    CASE
                        WHEN MAX(t.primary_total) = 0 THEN 0
                        ELSE ROUND(
                """
                + "            (" + primaryCountExpr + ") * 100.0 / MAX(t.primary_total), 2)\n"
                + """
                    END AS share_percent
                FROM filtered
                CROSS JOIN totals t
                GROUP BY district_name
                ORDER BY primary_count DESC, offense_count DESC, district_name
                LIMIT :limit
                """;

        return jdbcTemplate.query(
                sql,
                buildParams(filter).addValue("limit", limit),
                (rs, rowNum) -> new DistrictStatisticsDto(
                        rs.getString("district_name"),
                        rs.getLong("offense_count"),
                        rs.getLong("incident_count"),
                        rs.getLong("primary_count"),
                        rs.getDouble("share_percent")
                )
        );
    }

    public CategoryStatDto findTopDistrict(CrimeFilter filter) {
        String primaryCountExpr = primaryCountExpression("source_id", filter.aggregationMode());

        String sql = """
                SELECT
                    district_name AS label,
                    COUNT(*) AS offense_count,
                    COUNT(DISTINCT source_id) AS incident_count,
                """
                + "    " + primaryCountExpr + " AS primary_count\n"
                + """
                FROM crimes
                WHERE district_name IS NOT NULL AND district_name <> ''
                """
                + buildWhereClause(filter)
                + """
                GROUP BY district_name
                ORDER BY primary_count DESC, offense_count DESC, district_name
                LIMIT 1
                """;

        List<CategoryStatDto> results = jdbcTemplate.query(sql, buildParams(filter), (rs, rowNum) -> mapCategoryStat(rs));
        return results.isEmpty() ? new CategoryStatDto(null, 0, 0, 0) : results.get(0);
    }

    public List<CategoryStatDto> findTopCrimes(CrimeFilter filter, int limit) {
        String primaryCountExpr = primaryCountExpression("source_id", filter.aggregationMode());

        String sql = """
                SELECT
                """
                + "    " + CRIME_LABEL + " AS label,\n"
                + """
                    COUNT(*) AS offense_count,
                    COUNT(DISTINCT source_id) AS incident_count,
                """
                + "    " + primaryCountExpr + " AS primary_count\n"
                + """
                FROM crimes
                WHERE 1 = 1
                """
                + buildWhereClause(filter)
                + "\nGROUP BY " + CRIME_LABEL + "\n"
                + """
                ORDER BY primary_count DESC, offense_count DESC, label
                LIMIT :limit
                """;

        return jdbcTemplate.query(
                sql,
                buildParams(filter).addValue("limit", limit),
                (rs, rowNum) -> mapCategoryStat(rs)
        );
    }

    public List<CategoryStatDto> findSeverityStatistics(CrimeFilter filter, int limit) {
        String primaryCountExpr = primaryCountExpression("source_id", filter.aggregationMode());

        String sql = """
                SELECT
                    COALESCE(severity, 'Unknown') AS label,
                    COUNT(*) AS offense_count,
                    COUNT(DISTINCT source_id) AS incident_count,
                """
                + "    " + primaryCountExpr + " AS primary_count\n"
                + """
                FROM crimes
                WHERE 1 = 1
                """
                + buildWhereClause(filter)
                + """
                GROUP BY COALESCE(severity, 'Unknown')
                ORDER BY primary_count DESC, offense_count DESC, label
                LIMIT :limit
                """;

        return jdbcTemplate.query(
                sql,
                buildParams(filter).addValue("limit", limit),
                (rs, rowNum) -> mapCategoryStat(rs)
        );
    }

    public List<HeatmapPointDto> findHeatmap(CrimeFilter filter, int precision, int limit) {
        MapSqlParameterSource params = buildParams(filter)
                .addValue("precision", precision)
                .addValue("limit", limit);

        String sql;

        if (filter.aggregationMode() == AggregationMode.INCIDENTS) {
            sql = """
                    WITH incident_points AS (
                        SELECT
                            source_id,
                            MAX(latitude) AS latitude,
                            MAX(longitude) AS longitude,
                            COUNT(*) AS offense_count
                        FROM crimes
                        WHERE latitude IS NOT NULL
                          AND longitude IS NOT NULL
                    """
                    + buildWhereClause(filter)
                    + """
                        GROUP BY source_id
                    )
                    SELECT
                        ROUND(latitude::numeric, 4)::double precision AS latitude,
                        ROUND(longitude::numeric, 4)::double precision AS longitude,
                        SUM(offense_count) AS offense_count,
                        COUNT(*) AS incident_count,
                        COUNT(*) AS primary_count
                    FROM incident_points
                    GROUP BY ROUND(latitude::numeric, 4), ROUND(longitude::numeric, 4)
                    ORDER BY primary_count DESC
                    LIMIT :limit
                    """;
        } else {
            sql = """
                    SELECT
                        ROUND(latitude::numeric, 4)::double precision AS latitude,
                        ROUND(longitude::numeric, 4)::double precision AS longitude,
                        COUNT(*) AS offense_count,
                        COUNT(DISTINCT source_id) AS incident_count,
                        COUNT(*) AS primary_count
                    FROM crimes
                    WHERE latitude IS NOT NULL
                      AND longitude IS NOT NULL
                    """
                    + buildWhereClause(filter)
                    + """
                    GROUP BY ROUND(latitude::numeric, 4), ROUND(longitude::numeric, 4)
                    ORDER BY primary_count DESC
                    LIMIT :limit
                    """;
        }

        return jdbcTemplate.query(sql, params, (rs, rowNum) -> new HeatmapPointDto(
                rs.getDouble("latitude"),
                rs.getDouble("longitude"),
                rs.getLong("offense_count"),
                rs.getLong("incident_count"),
                rs.getLong("primary_count")
        ));
    }

    public List<TrendPointDto> findTrends(CrimeFilter filter, TrendGroupBy groupBy) {
        TrendSqlParts trendSqlParts = resolveTrendSql(groupBy);
        String primaryCountExpr = primaryCountExpression("source_id", filter.aggregationMode());

        String sql = """
                SELECT
                """
                + "    " + trendSqlParts.labelExpression() + " AS label,\n"
                + """
                    COUNT(*) AS offense_count,
                    COUNT(DISTINCT source_id) AS incident_count,
                """
                + "    " + primaryCountExpr + " AS primary_count,\n"
                + "    " + trendSqlParts.sortExpression() + " AS sort_key\n"
                + """
                FROM crimes
                WHERE 1 = 1
                """
                + buildWhereClause(filter)
                + "\nGROUP BY " + trendSqlParts.labelExpression() + ", " + trendSqlParts.sortExpression() + "\n"
                + "ORDER BY " + trendSqlParts.sortExpression() + " NULLS LAST, " + trendSqlParts.labelExpression() + "\n";

        return jdbcTemplate.query(sql, buildParams(filter), (rs, rowNum) -> new TrendPointDto(
                rs.getString("label"),
                rs.getLong("offense_count"),
                rs.getLong("incident_count"),
                rs.getLong("primary_count")
        ));
    }

    public TotalsDto getTotals(CrimeFilter filter) {
        String sql = """
                SELECT
                    COUNT(*) AS total_offense_rows,
                    COUNT(DISTINCT source_id) AS total_incidents,
                    COUNT(DISTINCT district_name) FILTER (WHERE district_name IS NOT NULL AND district_name <> '') AS district_count
                FROM crimes
                WHERE 1 = 1
                """
                + buildWhereClause(filter);

        return jdbcTemplate.queryForObject(sql, buildParams(filter), (rs, rowNum) ->
                new TotalsDto(
                        rs.getLong("total_offense_rows"),
                        rs.getLong("total_incidents"),
                        rs.getLong("district_count")
                )
        );
    }

    public FilterMetadataDto getFilterMetadata() {
        List<String> districts = queryDistinctStrings("district_name", "district_name IS NOT NULL AND district_name <> ''", 500);
        List<String> crimeNames = queryDistinctStrings("COALESCE(crime_name, crime_code)", "COALESCE(crime_name, crime_code) IS NOT NULL", 500);

        List<Integer> years = jdbcTemplate.getJdbcTemplate().queryForList("""
                SELECT DISTINCT year
                FROM crimes
                WHERE year IS NOT NULL
                ORDER BY year DESC
                """, Integer.class);

        List<Integer> periods = jdbcTemplate.getJdbcTemplate().queryForList("""
                SELECT DISTINCT period
                FROM crimes
                WHERE period IS NOT NULL
                ORDER BY period
                """, Integer.class);

        List<String> quarterTexts = queryDistinctStrings("quarter_text", "quarter_text IS NOT NULL AND quarter_text <> ''", 20);
        List<String> severities = queryDistinctStrings("severity", "severity IS NOT NULL AND severity <> ''", 50);
        List<String> statuses = queryDistinctStrings("status_text", "status_text IS NOT NULL AND status_text <> ''", 100);
        List<String> organs = queryDistinctStrings("organ", "organ IS NOT NULL AND organ <> ''", 100);
        List<String> crimePlaces = queryDistinctStrings("crime_place", "crime_place IS NOT NULL AND crime_place <> ''", 100);

        return new FilterMetadataDto(
                districts,
                crimeNames,
                years,
                periods,
                quarterTexts,
                severities,
                statuses,
                organs,
                crimePlaces
        );
    }

    private List<String> queryDistinctStrings(String selectExpression, String whereClause, int limit) {
        String sql = """
                SELECT DISTINCT
                """
                + "    " + selectExpression + "\n"
                + """
                FROM crimes
                WHERE
                """
                + "    " + whereClause + "\n"
                + "ORDER BY " + selectExpression + "\n"
                + """
                LIMIT :limit
                """;

        return jdbcTemplate.queryForList(sql, new MapSqlParameterSource("limit", limit), String.class);
    }

    private CrimeMapPointDto mapCrimeMapPoint(ResultSet rs) throws SQLException {
        return new CrimeMapPointDto(
                rs.getObject("row_id", Long.class),
                rs.getLong("source_id"),
                rs.getString("district_name"),
                rs.getString("full_address"),
                rs.getObject("latitude", Double.class),
                rs.getObject("longitude", Double.class),
                rs.getObject("occurred_at", java.time.OffsetDateTime.class),
                rs.getString("primary_label"),
                rs.getObject("year", Integer.class),
                rs.getObject("period", Integer.class),
                rs.getString("quarter_text"),
                rs.getString("severity"),
                rs.getString("organ"),
                rs.getString("status_text"),
                rs.getString("article"),
                rs.getString("city_name"),
                rs.getString("crime_place"),
                rs.getLong("offense_count"),
                rs.getLong("incident_count")
        );
    }

    private CategoryStatDto mapCategoryStat(ResultSet rs) throws SQLException {
        return new CategoryStatDto(
                rs.getString("label"),
                rs.getLong("offense_count"),
                rs.getLong("incident_count"),
                rs.getLong("primary_count")
        );
    }

    private MapSqlParameterSource buildParams(CrimeFilter filter) {
        return new MapSqlParameterSource()
                .addValue("districtName", filter.districtName())
                .addValue("year", filter.year())
                .addValue("period", filter.period())
                .addValue("quarterText", filter.quarterText())
                .addValue("severity", filter.severity())
                .addValue("organ", filter.organ())
                .addValue("statusText", filter.statusText())
                .addValue("crimeName", filter.crimeName())
                .addValue("article", filter.article())
                .addValue("cityName", filter.cityName())
                .addValue("crimePlace", filter.crimePlace())
                .addValue("occurredFrom", filter.occurredFrom())
                .addValue("occurredTo", filter.occurredTo());
    }

    private String buildWhereClause(CrimeFilter filter) {
        StringBuilder sql = new StringBuilder();

        if (filter.districtName() != null && !filter.districtName().isBlank()) {
            sql.append(" AND district_name ILIKE CONCAT('%', :districtName, '%')");
        }
        if (filter.year() != null) {
            sql.append(" AND year = :year");
        }
        if (filter.period() != null) {
            sql.append(" AND period = :period");
        }
        if (filter.quarterText() != null && !filter.quarterText().isBlank()) {
            sql.append(" AND quarter_text = :quarterText");
        }
        if (filter.severity() != null && !filter.severity().isBlank()) {
            sql.append(" AND severity = :severity");
        }
        if (filter.organ() != null && !filter.organ().isBlank()) {
            sql.append(" AND organ = :organ");
        }
        if (filter.statusText() != null && !filter.statusText().isBlank()) {
            sql.append(" AND status_text = :statusText");
        }
        if (filter.crimeName() != null && !filter.crimeName().isBlank()) {
            sql.append(" AND ").append(CRIME_LABEL).append(" ILIKE CONCAT('%', :crimeName, '%')");
        }
        if (filter.article() != null && !filter.article().isBlank()) {
            sql.append(" AND article ILIKE CONCAT('%', :article, '%')");
        }
        if (filter.cityName() != null && !filter.cityName().isBlank()) {
            sql.append(" AND city_name = :cityName");
        }
        if (filter.crimePlace() != null && !filter.crimePlace().isBlank()) {
            sql.append(" AND crime_place = :crimePlace");
        }
        if (filter.occurredFrom() != null) {
            sql.append(" AND occurred_at >= :occurredFrom");
        }
        if (filter.occurredTo() != null) {
            sql.append(" AND occurred_at <= :occurredTo");
        }

        if (sql.isEmpty()) {
            return "";
        }
        return sql.append('\n').toString();
    }

    private String primaryCountExpression(String sourceIdExpression, AggregationMode aggregationMode) {
        if (aggregationMode == AggregationMode.INCIDENTS) {
            return "COUNT(DISTINCT " + sourceIdExpression + ")";
        }
        return "COUNT(*)";
    }

    private TrendSqlParts resolveTrendSql(TrendGroupBy groupBy) {
        return switch (groupBy) {
            case YEAR -> new TrendSqlParts(
                    "COALESCE(year::text, TO_CHAR(occurred_at, 'YYYY'), 'Unknown')",
                    "COALESCE(year, EXTRACT(YEAR FROM occurred_at)::int, 999999)"
            );
            case QUARTER -> new TrendSqlParts(
                    "COALESCE(CONCAT(COALESCE(year::text, TO_CHAR(occurred_at, 'YYYY')), '-', quarter_text), 'Unknown')",
                    "COALESCE(year, EXTRACT(YEAR FROM occurred_at)::int, 999999) * 10 + CASE " +
                            "WHEN quarter_text ~ '1' THEN 1 " +
                            "WHEN quarter_text ~ '2' THEN 2 " +
                            "WHEN quarter_text ~ '3' THEN 3 " +
                            "WHEN quarter_text ~ '4' THEN 4 " +
                            "ELSE 9 END"
            );
            case PERIOD -> new TrendSqlParts(
                    "CONCAT(COALESCE(year::text, TO_CHAR(occurred_at, 'YYYY')), '-', LPAD(COALESCE(period::text, '0'), 2, '0'))",
                    "COALESCE(year, EXTRACT(YEAR FROM occurred_at)::int, 999999) * 100 + COALESCE(period, 99)"
            );
            case MONTH -> new TrendSqlParts(
                    "COALESCE(TO_CHAR(DATE_TRUNC('month', occurred_at), 'YYYY-MM'), 'Unknown')",
                    "DATE_TRUNC('month', occurred_at)"
            );
        };
    }

    public record TotalsDto(
            long totalOffenseRows,
            long totalIncidents,
            long districtCount
    ) {
    }

    private record TrendSqlParts(
            String labelExpression,
            String sortExpression
    ) {
    }
}
