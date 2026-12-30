package com.shop;

import com.shop.catalog.dto.ProductDto;
import com.shop.catalog.service.ProductService;
import com.shop.order.dto.OrderItemRequest;
import com.shop.order.dto.OrderRequest;
import com.shop.order.service.OrderService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** The whole application, with nothing listening on the Redis port: the shop must keep working. */
@SpringBootTest(properties = {
        "DB_URL=unused", "DB_USERNAME=unused", "DB_PASSWORD=unused",
        "REDIS_HOST=127.0.0.1", "REDIS_PORT=1",
        "JWT_SECRET=test-only-secret-0123456789-abcdefgh"})
@AutoConfigureMockMvc
@Testcontainers
class RedisDownTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16");

    @Autowired
    private ProductService productService;
    @Autowired
    private OrderService orderService;
    @Autowired
    private MockMvc mvc;

    @Test
    @Timeout(20)
    void productsAndOrdersUseTheDatabase() throws Exception {
        ProductDto before = productService.getById(1L);
        assertThat(productService.getAll()).isNotEmpty();

        orderService.createOrder(new OrderRequest(List.of(new OrderItemRequest(1L, 1)), null, null), "customer");

        assertThat(productService.getById(1L).stock()).isEqualTo(before.stock() - 1);
        mvc.perform(get("/actuator/health")).andExpect(status().isOk());
    }
}
