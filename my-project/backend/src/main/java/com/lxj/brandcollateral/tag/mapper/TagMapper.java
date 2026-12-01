package com.lxj.brandcollateral.tag.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.lxj.brandcollateral.tag.dto.TypeCountRow;
import com.lxj.brandcollateral.tag.entity.Tag;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface TagMapper extends BaseMapper<Tag> {

    /** 唯一约束包含已逻辑删除记录，写入前忽略 deleted 校验 */
    @Select("SELECT COUNT(*) FROM tag WHERE type_id = #{typeId} AND tag_name = #{tagName} AND id <> #{excludeId}")
    long countByTypeAndName(@Param("typeId") Long typeId, @Param("tagName") String tagName,
                            @Param("excludeId") Long excludeId);

    /**
     * 未被引用的标签物理删除：唯一索引含 deleted 列，逻辑删除会永久占用名称。
     */
    @Delete("DELETE FROM tag WHERE id = #{id}")
    int hardDeleteById(@Param("id") Long id);

    @Select("""
            SELECT (SELECT COUNT(*) FROM store_tag st
                      JOIN store s ON s.store_no = st.store_no AND s.deleted = 0
                     WHERE st.tag_id = #{tagId})
                 + (SELECT COUNT(*) FROM goods_tag gt
                      JOIN goods g ON g.id = gt.goods_id AND g.deleted = 0
                     WHERE gt.tag_id = #{tagId})
            """)
    long countUsage(@Param("tagId") Long tagId);

    @Select("SELECT type_id, COUNT(*) AS count FROM tag WHERE deleted = 0 GROUP BY type_id")
    List<TypeCountRow> countGroupByType();
}
