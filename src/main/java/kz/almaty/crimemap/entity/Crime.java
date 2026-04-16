package kz.almaty.crimemap.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.OffsetDateTime;

@Entity
@Table(name = "crimes")
public class Crime {

    @Id
    @Column(name = "row_id")
    private Long rowId;

    @Column(name = "record_uid", nullable = false, unique = true)
    private String recordUid;

    @Column(name = "source_id", nullable = false)
    private Long sourceId;

    @Column(name = "crime_code_id")
    private Long crimeCodeId;

    @Column(name = "crime_name")
    private String crimeName;

    @Column(name = "crime_code")
    private String crimeCode;

    @Column(name = "district_id")
    private Long districtId;

    @Column(name = "district_name")
    private String districtName;

    @Column(name = "full_address")
    private String fullAddress;

    @Column(name = "latitude")
    private Double latitude;

    @Column(name = "longitude")
    private Double longitude;

    @Column(name = "occurred_at")
    private OffsetDateTime occurredAt;

    @Column(name = "registered_at")
    private OffsetDateTime registeredAt;

    @Column(name = "year")
    private Integer year;

    @Column(name = "period")
    private Integer period;

    @Column(name = "quarter_text")
    private String quarterText;

    @Column(name = "severity")
    private String severity;

    @Column(name = "organ")
    private String organ;

    @Column(name = "status_text")
    private String statusText;

    @Column(name = "article")
    private String article;

    @Column(name = "city_name")
    private String cityName;

    @Column(name = "crime_place")
    private String crimePlace;

    @Column(name = "raw_data", nullable = false, columnDefinition = "jsonb")
    private String rawData;

    public Long getRowId() {
        return rowId;
    }

    public String getRecordUid() {
        return recordUid;
    }

    public Long getSourceId() {
        return sourceId;
    }

    public Long getCrimeCodeId() {
        return crimeCodeId;
    }

    public String getCrimeName() {
        return crimeName;
    }

    public String getCrimeCode() {
        return crimeCode;
    }

    public Long getDistrictId() {
        return districtId;
    }

    public String getDistrictName() {
        return districtName;
    }

    public String getFullAddress() {
        return fullAddress;
    }

    public Double getLatitude() {
        return latitude;
    }

    public Double getLongitude() {
        return longitude;
    }

    public OffsetDateTime getOccurredAt() {
        return occurredAt;
    }

    public OffsetDateTime getRegisteredAt() {
        return registeredAt;
    }

    public Integer getYear() {
        return year;
    }

    public Integer getPeriod() {
        return period;
    }

    public String getQuarterText() {
        return quarterText;
    }

    public String getSeverity() {
        return severity;
    }

    public String getOrgan() {
        return organ;
    }

    public String getStatusText() {
        return statusText;
    }

    public String getArticle() {
        return article;
    }

    public String getCityName() {
        return cityName;
    }

    public String getCrimePlace() {
        return crimePlace;
    }

    public String getRawData() {
        return rawData;
    }
}
