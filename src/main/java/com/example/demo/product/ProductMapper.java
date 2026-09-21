package com.example.demo.product;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;

/** 商品表数据访问。添加和详情用 BaseMapper 的 insert / selectById，不必再写 XML。 */
@Mapper
public interface ProductMapper extends BaseMapper<Product> {
}
