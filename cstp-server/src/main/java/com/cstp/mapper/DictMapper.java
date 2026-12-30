package com.cstp.mapper;

import com.cstp.entity.Dict;
import org.apache.ibatis.annotations.*;

import java.util.List;

/** t_dict 字典读取：启动时整表载入内存副本，运行期不逐请求查表。 */
@Mapper
public interface DictMapper {

    @Select("SELECT * FROM t_dict WHERE enabled = 1 ORDER BY type, sort, code")
    List<Dict> selectAll();
}
