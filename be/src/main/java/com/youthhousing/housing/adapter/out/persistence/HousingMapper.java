package com.youthhousing.housing.adapter.out.persistence;

import java.util.List;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

@Mapper
public interface HousingMapper {
    @Select("SELECT payload FROM housing_source_cache WHERE cache_key LIKE 'dong-center:%' "
        + "AND (expires_at IS NULL OR expires_at>UTC_TIMESTAMP(6)) ORDER BY cache_key")
    List<String> dongCenters();

    @Insert("INSERT INTO housing_source_cache(cache_key,payload,source_url,checked_at,expires_at) "
        + "VALUES(#{key},#{payload},#{source},UTC_TIMESTAMP(6),TIMESTAMPADD(SECOND,#{ttlSeconds},UTC_TIMESTAMP(6))) "
        + "ON DUPLICATE KEY UPDATE payload=#{payload},source_url=#{source},checked_at=UTC_TIMESTAMP(6),expires_at=TIMESTAMPADD(SECOND,#{ttlSeconds},UTC_TIMESTAMP(6))")
    void cacheFor(String key, String payload, String source, int ttlSeconds);

    @Select("SELECT DISTINCT JSON_UNQUOTE(JSON_EXTRACT(payload,'$.sggCode')) FROM home_card WHERE deleted_at IS NULL LIMIT 25")
    List<String> collectionDistricts();

    @Select("SELECT payload FROM housing_expense WHERE id=#{analysisId} AND home_card_id=#{homeId} AND user_id=#{userId}")
    String expense(long analysisId, long homeId, long userId);

    @Insert("INSERT INTO housing_source_cache(cache_key,payload,source_url,checked_at,expires_at) "
        + "VALUES(#{key},#{payload},#{source},UTC_TIMESTAMP(6),DATE_ADD(UTC_TIMESTAMP(6),INTERVAL 2 DAY)) "
        + "ON DUPLICATE KEY UPDATE payload=#{payload},source_url=#{source},checked_at=UTC_TIMESTAMP(6),expires_at=DATE_ADD(UTC_TIMESTAMP(6),INTERVAL 2 DAY)")
    void cache(String key, String payload, String source);

    @Select(
            "SELECT id, user_id, payload, request_hash, idempotency_key, created_at, updated_at,"
            + " deleted_at FROM home_card WHERE user_id=#{userId} AND deleted_at IS NULL ORDER"
            + " BY id DESC LIMIT #{size} OFFSET #{offset}")
    List<HomeCardRow> list(long userId, int size, long offset);

    @Select("SELECT COUNT(*) FROM home_card WHERE user_id=#{userId} AND deleted_at IS NULL")
    long count(long userId);

    @Select(
            "SELECT id, user_id, payload, request_hash, idempotency_key, created_at, updated_at,"
            + " deleted_at FROM home_card WHERE id=#{id} AND user_id=#{userId} AND deleted_at"
            + " IS NULL FOR UPDATE")
    HomeCardRow find(long id, long userId);

    @Select(
            "SELECT id, user_id, payload, request_hash, idempotency_key, created_at, updated_at,"
            + " deleted_at FROM home_card WHERE user_id=#{userId} AND idempotency_key=#{key}")
    HomeCardRow replay(long userId, String key);

    @Insert(
            "INSERT INTO"
            + " home_card(user_id,payload,request_hash,idempotency_key,created_at,updated_at)"
            + " VALUES(#{userId},#{payload},#{hash},#{key},UTC_TIMESTAMP(6),UTC_TIMESTAMP(6))")
    void insert(long userId, String payload, String hash, String key);

    @Update(
            "UPDATE home_card SET payload=#{payload},updated_at=UTC_TIMESTAMP(6) WHERE id=#{id} AND"
            + " user_id=#{userId} AND deleted_at IS NULL")
    int update(long id, long userId, String payload);

    @Update(
            "UPDATE home_card SET deleted_at=UTC_TIMESTAMP(6) WHERE id=#{id} AND user_id=#{userId}"
            + " AND deleted_at IS NULL")
    int delete(long id, long userId);

    @Select(
            "SELECT payload FROM housing_expense WHERE home_card_id=#{id} AND user_id=#{userId}"
            + " ORDER BY id DESC LIMIT #{size} OFFSET #{offset}")
    List<String> expenses(long id, long userId, int size, long offset);

    @Select("SELECT COUNT(*) FROM housing_expense WHERE home_card_id=#{id} AND user_id=#{userId}")
    long expenseCount(long id, long userId);

    @Select(
            "SELECT payload FROM housing_expense WHERE user_id=#{userId} AND"
            + " idempotency_key=#{key}")
    String expenseReplay(long userId, String key);

    @Select(
            "SELECT request_hash FROM housing_expense WHERE user_id=#{userId} AND"
            + " idempotency_key=#{key}")
    String expenseHash(long userId, String key);

    @Insert(
            "INSERT INTO housing_expense(home_card_id,user_id,payload,request_hash,idempotency_key)"
            + " VALUES(#{id},#{userId},#{payload},#{hash},#{key})")
    void insertExpense(long id, long userId, String payload, String hash, String key);

    @Select("SELECT LAST_INSERT_ID()")
    long lastInsertId();

    @Update("UPDATE housing_expense SET payload=#{payload} WHERE id=#{id} AND user_id=#{userId}")
    void expensePayload(long id, long userId, String payload);

    @Select(
            "SELECT"
            + " id,user_id,payload,request_hash,idempotency_key,created_at,updated_at,deleted_at"
            + " FROM home_card WHERE id=#{id} AND user_id=#{userId}")
    HomeCardRow leaseHome(long id, long userId);

    @Select(
            "SELECT"
            + " id,user_id,payload,request_hash,idempotency_key,created_at,updated_at,deleted_at"
            + " FROM home_card WHERE user_id=#{userId} ORDER BY id DESC")
    List<HomeCardRow> leaseHomes(long userId);

    @Select(
            "SELECT payload FROM housing_source_cache WHERE cache_key=#{key} AND (expires_at IS"
            + " NULL OR expires_at > UTC_TIMESTAMP(6))")
    String cached(String key);

    @Select({
        "<script>",
        "SELECT cache_key AS cacheKey, payload FROM housing_source_cache",
        "WHERE cache_key IN",
        "<foreach item='key' collection='keys' open='(' separator=',' close=')'>#{key}</foreach>",
        "AND (expires_at IS NULL OR expires_at &gt; UTC_TIMESTAMP(6))",
        "</script>"
    })
    List<CacheEntryRow> cachedByKeys(@Param("keys") List<String> keys);

    @Select({
        "<script>",
        "SELECT resolution, property_type AS propertyType, lease_type AS leaseType, months,",
        "aggregation_version AS aggregationVersion,",
        "hex_id AS hexId, center_lat AS centerLat, center_lng AS centerLng, tx_count AS txCount,",
        "median_deposit_manwon AS medianDepositManwon, median_rent_manwon AS medianRentManwon,",
        "p25_rent_manwon AS p25RentManwon, p75_rent_manwon AS p75RentManwon,",
        "monthly_json AS monthlyJson, jeonse_json AS jeonseJson, dongs_json AS dongsJson,",
        "sgg_codes AS sggCodes, data_version AS dataVersion, updated_at AS updatedAt",
        "FROM rent_hex_summary",
        "WHERE resolution=#{resolution} AND property_type=#{propertyType}",
        "AND lease_type=#{leaseType} AND months=#{months}",
        "AND aggregation_version=#{aggregationVersion} AND hex_id IN",
        "<foreach item='hexId' collection='hexIds' open='(' separator=',' close=')'>#{hexId}</foreach>",
        "</script>"
    })
    List<RentHexSummaryRow> findHexSummaries(
        @Param("resolution") int resolution,
        @Param("propertyType") String propertyType,
        @Param("leaseType") String leaseType,
        @Param("months") int months,
        @Param("aggregationVersion") String aggregationVersion,
        @Param("hexIds") List<String> hexIds);

    @Insert(
            "INSERT INTO rent_hex_summary("
            + "resolution, property_type, lease_type, months, aggregation_version, hex_id,"
            + "center_lat, center_lng, tx_count,"
            + "median_deposit_manwon, median_rent_manwon, p25_rent_manwon, p75_rent_manwon,"
            + "monthly_json, jeonse_json, dongs_json, sgg_codes, data_version, updated_at)"
            + " VALUES("
            + "#{resolution}, #{propertyType}, #{leaseType}, #{months}, #{aggregationVersion}, #{hexId},"
            + "#{centerLat}, #{centerLng}, #{txCount},"
            + "#{medianDepositManwon}, #{medianRentManwon}, #{p25RentManwon}, #{p75RentManwon},"
            + "#{monthlyJson}, #{jeonseJson}, #{dongsJson}, #{sggCodes}, #{dataVersion},"
            + "UTC_TIMESTAMP(6))"
            + " ON DUPLICATE KEY UPDATE"
            + " center_lat=#{centerLat}, center_lng=#{centerLng}, tx_count=#{txCount},"
            + " median_deposit_manwon=#{medianDepositManwon},"
            + " median_rent_manwon=#{medianRentManwon},"
            + " p25_rent_manwon=#{p25RentManwon}, p75_rent_manwon=#{p75RentManwon},"
            + " monthly_json=#{monthlyJson}, jeonse_json=#{jeonseJson},"
            + " dongs_json=#{dongsJson}, sgg_codes=#{sggCodes},"
            + " data_version=#{dataVersion}, updated_at=UTC_TIMESTAMP(6)")
    void upsertHexSummary(RentHexSummaryRow row);

    @Delete("DELETE FROM rent_hex_summary WHERE sgg_codes LIKE #{sggPattern}")
    int deleteHexSummariesBySgg(@Param("sggPattern") String sggPattern);

    @Delete({
        "<script>",
        "DELETE FROM rent_hex_summary WHERE resolution=#{resolution} AND hex_id IN",
        "<foreach item='hexId' collection='hexIds' open='(' separator=',' close=')'>#{hexId}</foreach>",
        "</script>"
    })
    int deleteHexSummariesByHexIds(
        @Param("resolution") int resolution,
        @Param("hexIds") List<String> hexIds);

    @Select({
        "<script>",
        "SELECT complex_key AS complexKey, sgg_code AS sggCode, umd_name AS umdName,",
        "apt_name AS aptName, jibun, address_query AS addressQuery, lat, lng,",
        "h3_res7 AS h3Res7, h3_res8 AS h3Res8, source, status, retry_count AS retryCount,",
        "updated_at AS updatedAt",
        "FROM apartment_complex_coordinate",
        "WHERE status='VERIFIED' AND",
        "<choose>",
        "<when test='resolution == 7'>h3_res7 IN</when>",
        "<otherwise>h3_res8 IN</otherwise>",
        "</choose>",
        "<foreach item='hexId' collection='hexIds' open='(' separator=',' close=')'>#{hexId}</foreach>",
        "</script>"
    })
    List<ApartmentComplexCoordinateRow> findVerifiedComplexCoordinatesByH3(
        @Param("resolution") int resolution,
        @Param("hexIds") List<String> hexIds);

    @Select({
        "<script>",
        "SELECT complex_key AS complexKey, sgg_code AS sggCode, umd_name AS umdName,",
        "apt_name AS aptName, jibun, address_query AS addressQuery, lat, lng,",
        "h3_res7 AS h3Res7, h3_res8 AS h3Res8, source, status, retry_count AS retryCount,",
        "updated_at AS updatedAt",
        "FROM apartment_complex_coordinate",
        "WHERE sgg_code IN",
        "<foreach item='sgg' collection='sggCodes' open='(' separator=',' close=')'>#{sgg}</foreach>",
        "</script>"
    })
    List<ApartmentComplexCoordinateRow> findComplexCoordinatesBySggs(
        @Param("sggCodes") List<String> sggCodes);

    @Select(
            "SELECT complex_key AS complexKey, sgg_code AS sggCode, umd_name AS umdName,"
            + " apt_name AS aptName, jibun, address_query AS addressQuery, lat, lng,"
            + " h3_res7 AS h3Res7, h3_res8 AS h3Res8, source, status, retry_count AS retryCount,"
            + " updated_at AS updatedAt"
            + " FROM apartment_complex_coordinate WHERE complex_key=#{complexKey}")
    ApartmentComplexCoordinateRow findComplexCoordinateByKey(@Param("complexKey") String complexKey);

    @Insert(
            "INSERT INTO apartment_complex_coordinate("
            + "complex_key, sgg_code, umd_name, apt_name, jibun, address_query,"
            + "lat, lng, h3_res7, h3_res8, source, status, retry_count, updated_at)"
            + " VALUES("
            + "#{complexKey}, #{sggCode}, #{umdName}, #{aptName}, #{jibun}, #{addressQuery},"
            + "#{lat}, #{lng}, #{h3Res7}, #{h3Res8}, #{source}, #{status}, #{retryCount}, UTC_TIMESTAMP(6))"
            + " ON DUPLICATE KEY UPDATE"
            + " address_query=#{addressQuery}, lat=#{lat}, lng=#{lng},"
            + " h3_res7=#{h3Res7}, h3_res8=#{h3Res8}, source=#{source},"
            + " status=#{status}, retry_count=#{retryCount}, updated_at=UTC_TIMESTAMP(6)")
    void upsertApartmentComplexCoordinate(ApartmentComplexCoordinateRow row);

    @Select(
            "SELECT COALESCE(DATE_FORMAT(GREATEST("
            + "COALESCE((SELECT MAX(checked_at) FROM housing_source_cache"
            + " WHERE cache_key LIKE 'rent-month:%' OR cache_key LIKE 'dong-center:%'), TIMESTAMP('1970-01-01 00:00:00')),"
            + "COALESCE((SELECT MAX(updated_at) FROM apartment_complex_coordinate), TIMESTAMP('1970-01-01 00:00:00'))"
            + "), '%Y%m%d%H%i%s%f'), 'v0')")
    String latestRentDataVersion();
}
