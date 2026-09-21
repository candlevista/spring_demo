package com.example.demo;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

/** 商品添加和详情走 MySQL；测试环境没有 Elasticsearch，搜索应返回 503。 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ProductApiTests {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void createThenGetDetail() throws Exception {
        String token = login();

        MvcResult created = mockMvc.perform(post("/api/products")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"红茶\",\"description\":\"一盒\",\"price\":19.90}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.name").value("红茶"))
                .andExpect(jsonPath("$.data.id").isNumber())
                .andReturn();

        String id = created.getResponse().getContentAsString()
                .replaceAll(".*\"id\":(\\d+).*", "$1");

        mockMvc.perform(get("/api/products/" + id).header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.name").value("红茶"))
                .andExpect(jsonPath("$.data.price").value(19.90));
    }

    @Test
    void createRequiresLogin() throws Exception {
        mockMvc.perform(post("/api/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"红茶\",\"price\":19.90}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void deleteThenGetReturns404() throws Exception {
        String token = login();
        MvcResult created = mockMvc.perform(post("/api/products")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"绿茶\",\"price\":9.90}"))
                .andExpect(status().isOk())
                .andReturn();
        String id = created.getResponse().getContentAsString()
                .replaceAll(".*\"id\":(\\d+).*", "$1");

        mockMvc.perform(delete("/api/products/" + id).header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0));

        mockMvc.perform(get("/api/products/" + id).header("Authorization", "Bearer " + token))
                .andExpect(status().isNotFound());
    }

    @Test
    void missingProductReturns404() throws Exception {
        mockMvc.perform(get("/api/products/99999").header("Authorization", "Bearer " + login()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value(404));
    }

    @Test
    void searchRejectsInvertedPriceRange() throws Exception {
        mockMvc.perform(get("/api/products/search")
                        .param("q", "茶")
                        .param("minPrice", "30")
                        .param("maxPrice", "10")
                        .header("Authorization", "Bearer " + login()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("最低价不能高于最高价"));
    }

    @Test
    void searchWithoutElasticsearchReturns503() throws Exception {
        mockMvc.perform(get("/api/products/search").param("q", "茶")
                        .header("Authorization", "Bearer " + login()))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.code").value(503));
    }

    private String login() throws Exception {
        MvcResult login = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"admin\",\"password\":\"admin123\"}"))
                .andExpect(status().isOk())
                .andReturn();
        return login.getResponse().getContentAsString()
                .replaceAll(".*\"token\":\"([^\"]+)\".*", "$1");
    }
}
