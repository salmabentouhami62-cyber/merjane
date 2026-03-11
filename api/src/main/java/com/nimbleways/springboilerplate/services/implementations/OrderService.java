package com.nimbleways.springboilerplate.services.implementations;

import com.nimbleways.springboilerplate.dto.product.ProcessOrderResponse;
import com.nimbleways.springboilerplate.entities.Order;
import com.nimbleways.springboilerplate.repositories.OrderRepository;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class OrderService {

    private final OrderRepository orderRepository;
    private final ProductService productService;

    public ProcessOrderResponse processOrder(Long orderId) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new RuntimeException("Order not found: " + orderId));

        order.getItems().forEach(product -> {
            switch (product.getType()) {
                case NORMAL -> productService.processNormalProduct(product);
                case SEASONAL -> productService.processSeasonalProduct(product);
                case EXPIRABLE -> productService.processExpirableProduct(product);
            }
        });

        return new ProcessOrderResponse(order.getId());
    }
}
