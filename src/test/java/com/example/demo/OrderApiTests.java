package com.example.demo;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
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

/** 订单关联当前用户和商品。测试环境没有 Elasticsearch，搜索应返回 503。 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class OrderApiTests {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void createUpdateAndDeleteOwnOrder() throws Exception {
        String token = login("user", "user123");
        String productId = createProduct(token, "红茶", "19.90");

        MvcResult created = mockMvc.perform(post("/api/orders")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"items\":[{\"productId\":" + productId + ",\"quantity\":2}]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("CREATED"))
                .andExpect(jsonPath("$.data.username").value("user"))
                .andExpect(jsonPath("$.data.items[0].productName").value("红茶"))
                .andExpect(jsonPath("$.data.total").value(39.80))
                .andReturn();
        String orderId = created.getResponse().getContentAsString()
                .replaceAll(".*\"id\":(\\d+).*", "$1");

        mockMvc.perform(put("/api/orders/" + orderId)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"PAID\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("PAID"));

        mockMvc.perform(delete("/api/orders/" + orderId).header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());
    }

    @Test
    void cannotChangeOthersOrder() throws Exception {
        String admin = login("admin", "admin123");
        String productId = createProduct(admin, "绿茶", "9.90");
        MvcResult created = mockMvc.perform(post("/api/orders")
                        .header("Authorization", "Bearer " + admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"items\":[{\"productId\":" + productId + ",\"quantity\":1}]}"))
                .andExpect(status().isOk())
                .andReturn();
        String orderId = created.getResponse().getContentAsString()
                .replaceAll(".*\"id\":(\\d+).*", "$1");

        String user = login("user", "user123");
        mockMvc.perform(put("/api/orders/" + orderId)
                        .header("Authorization", "Bearer " + user)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"CANCELLED\"}"))
                .andExpect(status().isForbidden());
        mockMvc.perform(delete("/api/orders/" + orderId).header("Authorization", "Bearer " + user))
                .andExpect(status().isForbidden());
    }

    @Test
    void getOwnOrderDetail() throws Exception {
        String token = login("user", "user123");
        String productId = createProduct(token, "乌龙", "12.50");
        MvcResult created = mockMvc.perform(post("/api/orders")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"items\":[{\"productId\":" + productId + ",\"quantity\":1}]}"))
                .andExpect(status().isOk())
                .andReturn();
        String orderId = created.getResponse().getContentAsString()
                .replaceAll(".*\"id\":(\\d+).*", "$1");

        mockMvc.perform(get("/api/orders/" + orderId).header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.id").value(Integer.parseInt(orderId)))
                .andExpect(jsonPath("$.data.username").value("user"))
                .andExpect(jsonPath("$.data.items[0].productName").value("乌龙"));
    }

    @Test
    void cannotViewOthersOrder() throws Exception {
        String admin = login("admin", "admin123");
        String productId = createProduct(admin, "白茶", "15.00");
        MvcResult created = mockMvc.perform(post("/api/orders")
                        .header("Authorization", "Bearer " + admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"items\":[{\"productId\":" + productId + ",\"quantity\":1}]}"))
                .andExpect(status().isOk())
                .andReturn();
        String orderId = created.getResponse().getContentAsString()
                .replaceAll(".*\"id\":(\\d+).*", "$1");

        String user = login("user", "user123");
        mockMvc.perform(get("/api/orders/" + orderId).header("Authorization", "Bearer " + user))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value(403));
    }

    @Test
    void adminCanViewOthersOrder() throws Exception {
        String user = login("user", "user123");
        String productId = createProduct(user, "黄茶", "18.00");
        MvcResult created = mockMvc.perform(post("/api/orders")
                        .header("Authorization", "Bearer " + user)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"items\":[{\"productId\":" + productId + ",\"quantity\":1}]}"))
                .andExpect(status().isOk())
                .andReturn();
        String orderId = created.getResponse().getContentAsString()
                .replaceAll(".*\"id\":(\\d+).*", "$1");

        String admin = login("admin", "admin123");
        mockMvc.perform(get("/api/orders/" + orderId).header("Authorization", "Bearer " + admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.username").value("user"));
    }

    @Test
    void deletedOrderDetailReturns404() throws Exception {
        String token = login("user", "user123");
        String productId = createProduct(token, "黑茶", "22.00");
        MvcResult created = mockMvc.perform(post("/api/orders")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"items\":[{\"productId\":" + productId + ",\"quantity\":1}]}"))
                .andExpect(status().isOk())
                .andReturn();
        String orderId = created.getResponse().getContentAsString()
                .replaceAll(".*\"id\":(\\d+).*", "$1");

        mockMvc.perform(delete("/api/orders/" + orderId).header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/orders/" + orderId).header("Authorization", "Bearer " + token))
                .andExpect(status().isNotFound());
    }

    @Test
    void searchWithoutElasticsearchReturns503() throws Exception {
        mockMvc.perform(get("/api/orders/search").param("q", "茶")
                        .header("Authorization", "Bearer " + login("user", "user123")))
                .andExpect(status().isServiceUnavailable());
    }

    private String createProduct(String token, String name, String price) throws Exception {
        MvcResult created = mockMvc.perform(post("/api/products")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"" + name + "\",\"price\":" + price + "}"))
                .andExpect(status().isOk())
                .andReturn();
        return created.getResponse().getContentAsString().replaceAll(".*\"id\":(\\d+).*", "$1");
    }

    private String login(String username, String password) throws Exception {
        MvcResult login = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"" + username + "\",\"password\":\"" + password + "\"}"))
                .andExpect(status().isOk())
                .andReturn();
        return login.getResponse().getContentAsString()
                .replaceAll(".*\"token\":\"([^\"]+)\".*", "$1");
    }
}
