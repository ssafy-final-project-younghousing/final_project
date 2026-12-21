package com.youthhousing.consultation.persistence;

import java.util.List;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface ChatExchangeMapper {
    @Select("SELECT * FROM consultation_exchange WHERE user_id=#{userId} AND case_id=#{caseId} AND request_key=#{requestKey}")
    ChatExchangeRow findRequest(long userId, long caseId, String requestKey);

    @Select("SELECT * FROM consultation_exchange WHERE user_id=#{userId} AND case_id=#{caseId} "
        + "AND context_version=#{context} AND (#{beforeId} IS NULL OR exchange_id < #{beforeId}) "
        + "ORDER BY exchange_id DESC LIMIT #{limit}")
    List<ChatExchangeRow> findPage(@Param("userId") long userId, @Param("caseId") long caseId,
        @Param("context") String context, @Param("beforeId") Long beforeId, @Param("limit") int limit);

    @Insert("INSERT INTO consultation_exchange(user_id,case_id,context_version,request_key,question,answer,citations,model_version,status,created_at) "
        + "VALUES(#{userId},#{caseId},#{contextVersion},#{requestKey},#{question},#{answer},#{citations},#{modelVersion},#{status},#{createdAt})")
    @Options(useGeneratedKeys = true, keyProperty = "exchangeId")
    void insert(ChatExchangeRow row);

    @Delete("DELETE FROM consultation_exchange WHERE user_id=#{userId}")
    int deleteByUser(long userId);
}
