package com.example.demo.search;

import org.springframework.data.annotation.Id;
import org.springframework.data.elasticsearch.annotations.Document;
import org.springframework.data.elasticsearch.annotations.Field;
import org.springframework.data.elasticsearch.annotations.FieldType;

/**
 * Elasticsearch 里的用户文档，不含密码。
 * <p>
 * {@code createIndex = false}：启动时不强制建索引，这样本机没开 ES 时应用也能起来；
 * 第一次 {@code save} 成功时再由 ES 自动建 {@code demo_users}。
 */
@Document(indexName = "demo_users", createIndex = false)
public class UserDocument {

    /** 文档 _id，这里用 MySQL 用户主键转成字符串。 */
    @Id
    private String id;

    /** Text 支持分词/模糊搜，对应 findByUsernameContaining。 */
    @Field(type = FieldType.Text)
    private String username;

    /** Keyword 不分词，适合精确过滤角色。 */
    @Field(type = FieldType.Keyword)
    private String role;

    public UserDocument() {
    }

    public UserDocument(String id, String username, String role) {
        this.id = id;
        this.username = username;
        this.role = role;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getRole() {
        return role;
    }

    public void setRole(String role) {
        this.role = role;
    }
}
