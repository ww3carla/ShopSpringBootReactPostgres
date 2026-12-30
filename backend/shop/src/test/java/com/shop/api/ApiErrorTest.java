package com.shop.api;

import com.shop.auth.controller.AuthController;
import com.shop.auth.dto.JwtResponse;
import com.shop.auth.security.JwtUtils;
import com.shop.auth.security.SecurityConfig;
import com.shop.auth.service.AuthService;
import com.shop.auth.service.EmailAlreadyExistsException;
import com.shop.catalog.controller.ProductController;
import com.shop.catalog.service.ProductService;
import com.shop.infrastructure.error.ConflictException;
import com.shop.infrastructure.error.ResourceNotFoundException;
import com.shop.order.controller.OrderController;
import com.shop.order.dto.OrderResponse;
import com.shop.order.service.OrderService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.UserRequestPostProcessor;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Real controllers, validation and security rules; only the services are mocked. */
@WebMvcTest(
        controllers = {AuthController.class, ProductController.class, OrderController.class},
        properties = {"PORT=0", "JWT_SECRET=test-only-secret-0123456789-abcdefgh", "JWT_EXPIRATION=60"})
@Import({SecurityConfig.class, JwtUtils.class})
class ApiErrorTest {

    @Autowired
    private MockMvc mvc;
    @MockitoBean
    private AuthService authService;
    @MockitoBean
    private ProductService productService;
    @MockitoBean
    private OrderService orderService;
    @MockitoBean
    private UserDetailsService userDetailsService;

    private static UserRequestPostProcessor as(String role) {
        return user("ana").authorities(new SimpleGrantedAuthority(role));
    }

    private static MockHttpServletRequestBuilder postJson(String url, String body) {
        return post(url).contentType(MediaType.APPLICATION_JSON).content(body);
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "{}",
            "{\"items\":[]}",
            "{\"items\":[null]}",
            "{\"items\":[{\"productId\":1,\"quantity\":-5}]}",
            "{\"items\":[{\"productId\":1,\"quantity\":0}]}",
            "{\"items\":[{\"productId\":1}]}",
            "{\"items\":[{\"quantity\":1}]}"})
    void invalidOrderIsRejectedBeforeTheService(String body) throws Exception {
        mvc.perform(postJson("/api/orders", body).with(as("CUSTOMER")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").isNotEmpty());
        verifyNoInteractions(orderService);
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "{\"name\":\"X\",\"price\":-5,\"stock\":3}",
            "{\"name\":\"X\",\"price\":0,\"stock\":3}",
            "{\"name\":\"X\",\"price\":1.999,\"stock\":3}",
            "{\"name\":\"X\",\"price\":5,\"stock\":-3}",
            "{\"name\":\" \",\"price\":5,\"stock\":3}",
            "{\"price\":5,\"stock\":3}",
            "{\"name\":\"X\"}"})
    void invalidProductIsRejected(String body) throws Exception {
        mvc.perform(postJson("/api/products", body).with(as("ADMIN")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").isNotEmpty());
        verifyNoInteractions(productService);
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "{\"username\":\"ana\",\"password\":\"\"}",
            "{\"username\":\"ana\",\"password\":\"short\"}",
            "{\"username\":\"a  \",\"password\":\"long-enough\"}",
            "{\"password\":\"long-enough\"}"})
    void invalidRegistrationIsRejected(String body) throws Exception {
        mvc.perform(postJson("/api/auth/register", body)).andExpect(status().isBadRequest());
        verifyNoInteractions(authService);
    }

    @Test
    void emailAsUsernameWithSurroundingSpacesIsAccepted() throws Exception {
        when(authService.register(any())).thenReturn(new JwtResponse("t", "CUSTOMER"));
        mvc.perform(postJson("/api/auth/register", "{\"username\":\" ana@example.com \",\"password\":\"long-enough\"}"))
                .andExpect(status().isOk());
    }

    @Test
    void brokenJsonIs400() throws Exception {
        mvc.perform(postJson("/api/auth/login", "{oops"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").isNotEmpty());
    }

    @Test
    void wrongPasswordIs401() throws Exception {
        when(authService.login(any())).thenThrow(new BadCredentialsException("internal detail"));
        mvc.perform(postJson("/api/auth/login", "{\"username\":\"ana\",\"password\":\"x\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Utilizator sau parolă greșită."));
    }

    @Test
    void takenUsernameIs409() throws Exception {
        when(authService.register(any())).thenThrow(new EmailAlreadyExistsException());
        mvc.perform(postJson("/api/auth/register", "{\"username\":\"ana\",\"password\":\"long-enough\"}"))
                .andExpect(status().isConflict());
    }

    @Test
    void missingProductIs404() throws Exception {
        when(productService.getById(999L)).thenThrow(new ResourceNotFoundException("Produsul nu există."));
        mvc.perform(get("/api/products/999").with(as("CUSTOMER")))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Produsul nu există."));
    }

    @Test
    void conflictsAre409() throws Exception {
        when(orderService.createOrder(any(), any())).thenThrow(new ConflictException("Stoc insuficient pentru: Mouse"));
        when(productService.delete(1L)).thenThrow(new ConflictException("Produsul apare în comenzi și nu poate fi șters."));

        mvc.perform(postJson("/api/orders", "{\"items\":[{\"productId\":2,\"quantity\":9999}]}").with(as("CUSTOMER")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value(containsString("Stoc insuficient")));
        mvc.perform(delete("/api/products/1").with(as("ADMIN"))).andExpect(status().isConflict());
    }

    @Test
    void historyUsesTheLoggedInUser() throws Exception {
        when(orderService.getOrders("ana")).thenReturn(
                List.of(new OrderResponse(7L, Instant.EPOCH, BigDecimal.TEN, List.of())));

        mvc.perform(get("/api/orders").param("username", "admin").with(as("CUSTOMER")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(7));
        mvc.perform(get("/api/orders")).andExpect(status().isUnauthorized());
    }

    @Test
    void browserOnAnotherDomainCanCallTheApi() throws Exception {
        String site = "https://shop.example.com";
        // The browser sends this OPTIONS request first, always without the token.
        mvc.perform(options("/api/orders").header("Origin", site)
                        .header("Access-Control-Request-Method", "POST")
                        .header("Access-Control-Request-Headers", "authorization,content-type"))
                .andExpect(status().isOk())
                .andExpect(header().exists("Access-Control-Allow-Origin"));
        // Without the header on errors, the frontend cannot see the 401 and log the user out.
        mvc.perform(get("/api/products").header("Origin", site).header("Authorization", "Bearer abc"))
                .andExpect(status().isUnauthorized())
                .andExpect(header().exists("Access-Control-Allow-Origin"));
    }

    @Test
    void missingOrInvalidTokenIs401ButWrongRoleIs403() throws Exception {
        mvc.perform(get("/api/products")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/products").header("Authorization", "Bearer abc")).andExpect(status().isUnauthorized());
        mvc.perform(delete("/api/products/1").with(as("CUSTOMER"))).andExpect(status().isForbidden());
    }
}
