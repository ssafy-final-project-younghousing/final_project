package com.youthhousing.common.external;

import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

/** 외부 AI 호출 결과의 사용자별 멱등 저장을 담당합니다. */
@Mapper
public interface AiResponseMapper {
    record CachedResponse(
        String requestHash,
        String payload) {}

    @Select("SELECT request_hash,payload FROM housing_ai_response WHERE user_id=#{userId} AND feature=#{feature} AND idempotency_key=#{key}")
    CachedResponse find(long userId, String feature, String key);

    @Insert("INSERT INTO housing_ai_response(user_id,feature,resource_id,idempotency_key,request_hash,payload) "
        + "VALUES(#{userId},#{feature},#{resourceId},#{key},#{hash},#{payload})")
    void save(long userId, String feature, long resourceId, String key, String hash, String payload);
}
