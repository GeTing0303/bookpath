package cn.bookpath.shop.mapper;

import cn.bookpath.shop.dto.Inputs;
import cn.bookpath.shop.entity.Models.*;
import org.apache.ibatis.annotations.*;
import java.util.List;

@Mapper
public interface AccountMapper {
    @Select("SELECT * FROM account WHERE username=#{username}") Account byName(String username);
    @Select("SELECT * FROM account WHERE id=#{id}") Account byId(long id);
    @Select("SELECT id FROM account WHERE id=#{id} FOR UPDATE") Long lock(long id);
    @Insert("INSERT INTO account(username,password_hash,nickname,role) VALUES(#{name},#{hash},#{nick},#{role})")
    int insert(String name, String hash, String nick, Role role);
    @Update("UPDATE account SET nickname=#{data.nickname}, phone=#{data.phone} WHERE id=#{id}")
    int update(long id, Inputs.ProfileUpdate data);
    @Select("SELECT id,recipient,phone,detail,is_default FROM address WHERE user_id=#{id} ORDER BY is_default DESC,id")
    List<Address> addresses(long id);
    @Select("SELECT id,recipient,phone,detail,is_default FROM address WHERE user_id=#{uid} AND id=#{id}")
    Address address(long uid, long id);
    @Insert("INSERT INTO address(user_id,recipient,phone,detail,is_default) VALUES(#{uid},#{data.recipient},#{data.phone},#{data.detail},#{chosen})")
    int addAddress(long uid, Inputs.AddressInput data, boolean chosen);
    @Update("UPDATE address SET recipient=#{data.recipient},phone=#{data.phone},detail=#{data.detail},is_default=#{chosen} WHERE user_id=#{uid} AND id=#{id}")
    int editAddress(long uid, long id, Inputs.AddressInput data, boolean chosen);
    @Update("UPDATE address SET is_default=0 WHERE user_id=#{uid} AND is_default=1") int clearDefault(long uid);
    @Update("UPDATE address SET is_default=1 WHERE user_id=#{uid} AND id=#{id}") int makeDefault(long uid, long id);
    @Delete("DELETE FROM address WHERE user_id=#{uid} AND id=#{id}") int deleteAddress(long uid, long id);
}
