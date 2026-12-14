package com.youthhousing.auth.persistence;

import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface RefreshTokenMapper {

    int insert(RefreshTokenRow token);
}
