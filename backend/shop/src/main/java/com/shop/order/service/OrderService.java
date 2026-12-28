package com.shop.order.service;

import com.shop.auth.entity.User;
import com.shop.auth.repository.UserRepository;
import com.shop.catalog.entity.Product;
import com.shop.catalog.repository.ProductRepository;
import com.shop.infrastructure.error.ConflictException;
import com.shop.infrastructure.error.ResourceNotFoundException;
import com.shop.order.dto.OrderItemRequest;
import com.shop.order.dto.OrderRequest;
import com.shop.order.dto.OrderResponse;
import com.shop.order.entity.Order;
import com.shop.order.entity.OrderItem;
import com.shop.order.repository.OrderRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class OrderService {

    private final OrderRepository orderRepository;
    private final ProductRepository productRepository;
    private final UserRepository userRepository;

    /**
     * @Transactional - stocul, comanda și produsele ei se salvează împreună sau deloc.
     * Blocarea rândurilor ține până la finalul tranzacției, deci o altă comandă pentru
     * același produs așteaptă și citește stocul deja scăzut.
     * @CacheEvict - lista de produse din cache conține stocul vechi.
     */
    @Transactional
    @CacheEvict(value = "products", allEntries = true)
    public OrderResponse createOrder(OrderRequest request, String username) {
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new ResourceNotFoundException("Utilizatorul nu există."));

        // Același produs trimis pe două linii devine o singură linie
        Map<Long, Long> quantities = request.items().stream()
                .collect(Collectors.groupingBy(OrderItemRequest::productId,
                        Collectors.summingLong(OrderItemRequest::quantity)));

        Map<Long, Product> products = productRepository.findAllForUpdate(quantities.keySet()).stream()
                .collect(Collectors.toMap(Product::getId, Function.identity()));

        // Verificăm abia după blocare: o cerere identică trimisă simultan a așteptat mai sus,
        // deci acum vede comanda salvată de prima.
        if (request.requestId() != null) {
            Optional<Order> existing = orderRepository.findByUserIdAndRequestId(user.getId(), request.requestId());
            if (existing.isPresent()) {
                return OrderResponse.from(existing.get());
            }
        }

        Order order = new Order();
        order.setUser(user);
        order.setRequestId(request.requestId());
        BigDecimal totalPrice = BigDecimal.ZERO;

        for (Map.Entry<Long, Long> line : quantities.entrySet()) {
            Product product = products.get(line.getKey());
            if (product == null) {
                throw new ResourceNotFoundException("Produs inexistent: " + line.getKey());
            }
            if (product.getStock() < line.getValue()) {
                throw new ConflictException("Stoc insuficient pentru: " + product.getName());
            }

            int quantity = line.getValue().intValue(); // sigur: nu depășește stocul, care e Integer
            product.setStock(product.getStock() - quantity); // salvat automat la commit

            OrderItem item = new OrderItem();
            item.setOrder(order);
            item.setProduct(product);
            item.setQuantity(quantity);
            item.setPrice(product.getPrice());
            order.getItems().add(item);

            totalPrice = totalPrice.add(product.getPrice().multiply(BigDecimal.valueOf(quantity)));
        }

        // Prețul vine mereu din baza de date; totalul din browser e doar comparat cu el
        if (request.expectedTotal() != null && request.expectedTotal().compareTo(totalPrice) != 0) {
            throw new ConflictException("Prețurile s-au schimbat. Verifică noul total și confirmă din nou.");
        }

        order.setTotalPrice(totalPrice);
        return OrderResponse.from(orderRepository.save(order));
    }

    @Transactional(readOnly = true)
    public List<OrderResponse> getOrders(String username) {
        return orderRepository.findHistory(username).stream()
                .map(OrderResponse::from)
                .toList();
    }
}
