package com.example.demo.user.search;

import com.example.demo.user.User;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.stereotype.Service;

/** 把用户写入 Elasticsearch，供按用户名搜索。ES 不可用时自动跳过。 */
@Service
@ConditionalOnBean(UserSearchRepository.class)
public class UserSearchService {

    private static final Logger log = LoggerFactory.getLogger(UserSearchService.class);

    private final UserSearchRepository userSearchRepository;

    public UserSearchService(UserSearchRepository userSearchRepository) {
        this.userSearchRepository = userSearchRepository;
    }

    /** 按 MySQL 主键覆盖写入 ES，同一用户多次 index 不会产生重复文档。 */
    public void index(User user) {
        try {
            userSearchRepository.save(new UserDocument(
                    String.valueOf(user.getId()),
                    user.getUsername(),
                    user.getRole()));
        } catch (RuntimeException ex) {
            log.warn("写入 Elasticsearch 失败: {}", ex.getMessage());
        }
    }

    /** 用户名为空时直接返回空列表，避免对 ES 发无意义查询。 */
    public List<UserDocument> search(String keyword) {
        if (keyword == null || keyword.isBlank()) {
            return List.of();
        }
        try {
            return userSearchRepository.findByUsernameContaining(keyword);
        } catch (RuntimeException ex) {
            log.warn("搜索 Elasticsearch 失败: {}", ex.getMessage());
            return List.of();
        }
    }

    public void indexAll(List<User> users) {
        users.forEach(this::index);
    }
}
