package com.shop.order;

import com.shop.infrastructure.error.ConflictException;
import com.shop.infrastructure.error.ResourceNotFoundException;
import com.shop.order.dto.OrderItemRequest;
import com.shop.order.dto.OrderRequest;
import com.shop.order.dto.OrderResponse;
import com.shop.order.service.OrderService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Runs on a real PostgreSQL: row locks cannot be tested with mocks.
 * NOT_SUPPORTED turns off the test transaction, because concurrent orders must really commit.
 */
@DataJpaTest(properties = {"DB_URL=unused", "DB_USERNAME=unused", "DB_PASSWORD=unused"})
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Transactional(propagation = Propagation.NOT_SUPPORTED)
@Import(OrderService.class)
@Testcontainers
@Timeout(60)
class OrderServiceIntegrationTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16");

    private static final long LAPTOP = 1;
    private static final long MOUSE = 2;

    @Autowired
    private OrderService orderService;
    @Autowired
    private JdbcTemplate jdbc;
    @Autowired
    private PlatformTransactionManager transactionManager;

    @BeforeEach
    void reset() {
        jdbc.update("delete from order_items");
        jdbc.update("delete from orders");
        jdbc.update("update products set stock = 100, price = 10.50");
    }

    private static OrderRequest order(long... productIdThenQuantity) {
        List<OrderItemRequest> items = new ArrayList<>();
        for (int i = 0; i < productIdThenQuantity.length; i += 2) {
            items.add(new OrderItemRequest(productIdThenQuantity[i], (int) productIdThenQuantity[i + 1]));
        }
        return new OrderRequest(items, null, null);
    }

    private int stock(long productId) {
        return jdbc.queryForObject("select stock from products where id = ?", Integer.class, productId);
    }

    private int orderCount() {
        return jdbc.queryForObject("select count(*) from orders", Integer.class);
    }

    @Test
    void lastItemIsSoldOnlyOnce() throws Exception {
        int buyers = 5;
        jdbc.update("update products set stock = 1 where id = ?", LAPTOP);
        ExecutorService pool = Executors.newFixedThreadPool(buyers);
        List<Future<Boolean>> results = new ArrayList<>();
        try {
            // Hold the row until every buyer is waiting for it, so the race happens on every run.
            new TransactionTemplate(transactionManager).executeWithoutResult(tx -> {
                jdbc.queryForList("select id from products where id = ? for update", LAPTOP);
                for (int i = 0; i < buyers; i++) {
                    results.add(pool.submit(() -> {
                        try {
                            orderService.createOrder(order(LAPTOP, 1), "customer");
                            return true;
                        } catch (ConflictException e) {
                            return false;
                        }
                    }));
                }
                waitForBlockedSessions(buyers);
            });

            int sold = 0;
            for (Future<Boolean> result : results) {
                if (result.get()) sold++;
            }
            assertThat(sold).isEqualTo(1);
        } finally {
            pool.shutdownNow();
        }
        assertThat(stock(LAPTOP)).isZero();
        assertThat(orderCount()).isEqualTo(1);
    }

    private void waitForBlockedSessions(int expected) {
        long deadline = System.nanoTime() + 20_000_000_000L;
        while (System.nanoTime() < deadline) {
            // Without this, PostgreSQL returns the same statistics for the whole transaction.
            jdbc.execute("select pg_stat_clear_snapshot()");
            Integer blocked = jdbc.queryForObject(
                    "select count(*) from pg_stat_activity where wait_event_type = 'Lock'", Integer.class);
            if (blocked >= expected) return;
            try {
                Thread.sleep(50);
            } catch (InterruptedException e) {
                throw new IllegalStateException(e);
            }
        }
        throw new AssertionError("Buyers did not reach the lock in time");
    }

    @Test
    void sameProductsInOppositeOrderDoNotDeadlock() throws Exception {
        ExecutorService pool = Executors.newFixedThreadPool(2);
        try {
            List<Future<?>> results = new ArrayList<>();
            for (int i = 0; i < 40; i++) {
                OrderRequest request = i % 2 == 0 ? order(LAPTOP, 1, MOUSE, 1) : order(MOUSE, 1, LAPTOP, 1);
                results.add(pool.submit(() -> orderService.createOrder(request, "customer")));
            }
            for (Future<?> result : results) result.get();
        } finally {
            pool.shutdownNow();
        }
        assertThat(stock(LAPTOP)).isEqualTo(60);
        assertThat(stock(MOUSE)).isEqualTo(60);
    }

    @Test
    void sameRequestSentTwiceAtOnceCreatesOneOrder() throws Exception {
        // Stock 1: the repeated request must return the first order, not "insufficient stock".
        jdbc.update("update products set stock = 1 where id = ?", LAPTOP);
        OrderRequest request = new OrderRequest(order(LAPTOP, 1).items(), UUID.randomUUID(), null);
        ExecutorService pool = Executors.newFixedThreadPool(2);
        List<Future<OrderResponse>> results = new ArrayList<>();
        try {
            new TransactionTemplate(transactionManager).executeWithoutResult(tx -> {
                jdbc.queryForList("select id from products where id = ? for update", LAPTOP);
                for (int i = 0; i < 2; i++) {
                    results.add(pool.submit(() -> orderService.createOrder(request, "customer")));
                }
                waitForBlockedSessions(2);
            });
            assertThat(results.get(0).get().id()).isEqualTo(results.get(1).get().id());
        } finally {
            pool.shutdownNow();
        }
        assertThat(orderCount()).isEqualTo(1);
        assertThat(stock(LAPTOP)).isZero();
    }

    @Test
    void requestIdBelongsToOneUser() {
        OrderRequest request = new OrderRequest(order(LAPTOP, 1).items(), UUID.randomUUID(), null);

        OrderResponse first = orderService.createOrder(request, "customer");
        OrderResponse second = orderService.createOrder(request, "admin");

        assertThat(second.id()).isNotEqualTo(first.id());
    }

    @Test
    void orderIsRejectedWhenThePriceChangedAfterConfirmation() {
        List<OrderItemRequest> items = order(LAPTOP, 2).items();
        jdbc.update("update products set price = 15 where id = ?", LAPTOP);

        assertThatThrownBy(() -> orderService.createOrder(
                new OrderRequest(items, null, new BigDecimal("21.00")), "customer"))
                .isInstanceOf(ConflictException.class);
        assertThat(stock(LAPTOP)).isEqualTo(100);

        orderService.createOrder(new OrderRequest(items, null, new BigDecimal("30.0")), "customer");
        assertThat(stock(LAPTOP)).isEqualTo(98);
    }

    @Test
    void failedOrderChangesNothing() {
        assertThatThrownBy(() -> orderService.createOrder(order(LAPTOP, 1, MOUSE, 101), "customer"))
                .isInstanceOf(ConflictException.class);
        assertThatThrownBy(() -> orderService.createOrder(order(LAPTOP, 1, 999, 1), "customer"))
                .isInstanceOf(ResourceNotFoundException.class);

        assertThat(stock(LAPTOP)).isEqualTo(100);
        assertThat(orderCount()).isZero();
    }

    @Test
    void repeatedProductIsCheckedAsOneQuantity() {
        assertThatThrownBy(() -> orderService.createOrder(order(LAPTOP, 60, LAPTOP, 60), "customer"))
                .isInstanceOf(ConflictException.class);

        OrderResponse saved = orderService.createOrder(order(LAPTOP, 1, LAPTOP, 2), "customer");

        assertThat(saved.items()).hasSize(1);
        assertThat(saved.items().get(0).quantity()).isEqualTo(3);
        assertThat(saved.totalPrice()).isEqualByComparingTo("31.50");
        assertThat(stock(LAPTOP)).isEqualTo(97);
    }

    @Test
    void historyShowsOnlyOwnOrdersNewestFirstWithThePricePaid() {
        OrderResponse first = orderService.createOrder(order(LAPTOP, 1), "customer");
        OrderResponse second = orderService.createOrder(order(LAPTOP, 2, MOUSE, 1), "customer");
        orderService.createOrder(order(MOUSE, 5), "admin");
        jdbc.update("update products set price = 999");

        List<OrderResponse> history = orderService.getOrders("customer");

        assertThat(history).extracting(OrderResponse::id).containsExactly(second.id(), first.id());
        assertThat(history.get(0).items()).hasSize(2);
        assertThat(history.get(1).totalPrice()).isEqualByComparingTo("10.50");
        assertThat(history.get(1).items().get(0).price()).isEqualByComparingTo("10.50");
    }
}
