package com.example.demo.user.search;

import java.util.List;
import org.springframework.data.elasticsearch.repository.ElasticsearchRepository;

/**
 * 用户搜索仓库。继承 ElasticsearchRepository 后 save / findById 不用自己写。
 * 方法名 findByUsernameContaining 会被解析成对 username 字段的模糊查询。
 */
public interface UserSearchRepository extends ElasticsearchRepository<UserDocument, String> {

    List<UserDocument> findByUsernameContaining(String username);
}
