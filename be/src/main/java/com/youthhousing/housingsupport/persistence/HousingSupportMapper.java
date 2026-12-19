package com.youthhousing.housingsupport.persistence;

import java.util.List;
import java.util.Map;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface HousingSupportMapper {
    @Insert("INSERT INTO housing_source_cache(cache_key,payload,source_url,checked_at,expires_at) "
        + "VALUES(#{key},#{payload},#{source},UTC_TIMESTAMP(6),DATE_ADD(UTC_TIMESTAMP(6),INTERVAL 30 DAY)) "
        + "ON DUPLICATE KEY UPDATE payload=#{payload},source_url=#{source},checked_at=UTC_TIMESTAMP(6),expires_at=DATE_ADD(UTC_TIMESTAMP(6),INTERVAL 30 DAY)")
    void saveReference(String key, String payload, String source);

    @Select("SELECT id,kind,version_id,title,source,region_sido,region_sigungu,list_payload,detail_payload,rules_payload "
        + "FROM housing_support_catalog WHERE kind=#{kind} AND id=#{id} AND version_id=#{version}")
    SupportCatalogRow version(String kind, long id, long version);

    @Select("SELECT content_hash FROM housing_support_catalog WHERE kind=#{kind} AND id=#{id} ORDER BY version_id DESC LIMIT 1")
    String sourceHash(String kind, long id);

    @Select("SELECT COUNT(*) FROM housing_support_catalog WHERE kind=#{kind} AND id=#{id}")
    int versionCount(String kind, long id);

    @Select("SELECT MAX(version_id) FROM housing_support_catalog WHERE kind=#{kind} AND id=#{id}")
    Long currentVersion(String kind, long id);

    @Insert("INSERT INTO housing_support_catalog(id,kind,version_id,title,source,region_sido,region_sigungu,list_payload,detail_payload,source_url,checked_at,content_hash) "
        + "VALUES(#{id},#{kind},#{version},#{title},#{source},#{sido},#{sigungu},#{list},#{detail},#{url},UTC_TIMESTAMP(6),#{hash}) "
        + "ON DUPLICATE KEY UPDATE checked_at=UTC_TIMESTAMP(6),list_payload=#{list},detail_payload=#{detail}")
    void saveCatalog(Map<String, Object> row);

    @Select("SELECT payload FROM housing_profile WHERE user_id=#{userId}")
    String profile(long userId);

    @Insert(
            "INSERT INTO housing_profile(user_id,payload,updated_at)"
            + " VALUES(#{userId},#{payload},UTC_TIMESTAMP(6)) ON DUPLICATE KEY UPDATE"
            + " payload=#{payload},updated_at=UTC_TIMESTAMP(6)")
    void saveProfile(long userId, String payload);

    @Select(
            "SELECT"
            + " c.id,c.kind,c.version_id,c.title,c.source,c.region_sido,c.region_sigungu,c.list_payload,c.detail_payload,c.rules_payload"
            + " FROM housing_support_catalog c WHERE kind=#{kind} AND version_id=(SELECT"
            + " MAX(x.version_id) FROM housing_support_catalog x WHERE x.kind=c.kind AND"
            + " x.id=c.id) ORDER BY c.id")
    List<SupportCatalogRow> catalog(String kind);

    @Select(
            "SELECT payload FROM housing_source_cache WHERE cache_key=#{key} AND (expires_at IS"
            + " NULL OR expires_at>UTC_TIMESTAMP(6))")
    String reference(String key);
}
