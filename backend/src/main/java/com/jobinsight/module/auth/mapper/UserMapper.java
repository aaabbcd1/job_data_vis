package com.jobinsight.module.auth.mapper;

import com.jobinsight.module.auth.entity.UserEntity;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.time.LocalDateTime;

public interface UserMapper {

    @Select("SELECT id, username, password, nickname, role_code, status, fail_count, lock_until, "
            + "last_login_time FROM sys_user WHERE username = #{username}")
    UserEntity findByUsername(@Param("username") String username);

    @Select("SELECT id, username, password, nickname, role_code, status, fail_count, lock_until, "
            + "last_login_time FROM sys_user WHERE id = #{id}")
    UserEntity findById(@Param("id") Long id);

    @Update("UPDATE sys_user SET fail_count = fail_count + 1 WHERE id = #{id}")
    int incrementFail(@Param("id") Long id);

    @Update("UPDATE sys_user SET lock_until = #{until}, fail_count = 0 WHERE id = #{id}")
    int lock(@Param("id") Long id, @Param("until") LocalDateTime until);

    @Update("UPDATE sys_user SET fail_count = 0, lock_until = NULL, last_login_time = NOW() WHERE id = #{id}")
    int markLoginSuccess(@Param("id") Long id);

    @Insert("INSERT INTO sys_user (username, password, nickname, role_code, status) "
            + "VALUES (#{username}, #{password}, #{nickname}, #{roleCode}, 1)")
    int insert(UserEntity user);
}
