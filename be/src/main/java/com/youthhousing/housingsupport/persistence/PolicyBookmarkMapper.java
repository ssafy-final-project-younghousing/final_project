package com.youthhousing.housingsupport.persistence;

import com.youthhousing.housingsupport.api.policy.dto.response.SavedPolicy;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Delete;
import java.util.List;

@Mapper
public interface PolicyBookmarkMapper {
    @Select("SELECT policy_version_id FROM housing_policy_bookmark WHERE user_id=#{userId} AND policy_id=#{policyId}")
    Long version(long userId, long policyId);

    @Insert("INSERT INTO housing_policy_bookmark(user_id,policy_id,policy_version_id) VALUES(#{userId},#{policyId},#{version}) "
        + "ON DUPLICATE KEY UPDATE policy_version_id=#{version}")
    void save(long userId, long policyId, long version);

    @Delete("DELETE FROM housing_policy_bookmark WHERE user_id=#{userId} AND policy_id=#{policyId}")
    void delete(long userId, long policyId);

    @Select("SELECT COUNT(*) FROM housing_policy_bookmark WHERE user_id=#{userId}")
    long count(long userId);

    @Select("SELECT b.policy_id,b.policy_version_id,c.title,c.source,c.source_url AS detail_url,b.saved_at "
        + "FROM housing_policy_bookmark b JOIN housing_support_catalog c ON c.kind='POLICY' "
        + "AND c.id=b.policy_id AND c.version_id=b.policy_version_id WHERE b.user_id=#{userId} "
        + "ORDER BY b.saved_at DESC,b.policy_id DESC LIMIT #{size} OFFSET #{offset}")
    List<SavedPolicy> list(long userId, int size, long offset);
}
