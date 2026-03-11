package com.nimbleways.springboilerplate.controllers;

import com.nimbleways.springboilerplate.entities.Order;
import com.nimbleways.springboilerplate.entities.Product;
import com.nimbleways.springboilerplate.entities.ProductType;
import com.nimbleways.springboilerplate.repositories.OrderRepository;
import com.nimbleways.springboilerplate.repositories.ProductRepository;
import com.nimbleways.springboilerplate.services.implementations.NotificationService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
import java.util.Set;

@SpringBootTest
@AutoConfigureMockMvc
public class MyControllerIntegrationTests {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private NotificationService notificationService;

    @Autowired
    private OrderRepository orderRepository;

    @Autowired
    private ProductRepository productRepository;

    // -------------------------------------------------------------------------
    // NORMAL
    // -------------------------------------------------------------------------

    @Test
    void processOrder_normalProductInStock_decrementsAvailable() throws Exception {
        Product product = productRepository.save(
                new Product(null, 15, 10, ProductType.NORMAL, "USB Cable", null, null, null));
        Order order = orderRepository.save(new Order(null, Set.of(product)));

        mockMvc.perform(post("/orders/{orderId}/processOrder", order.getId())
                .contentType("application/json"))
                .andExpect(status().isOk());

        Product updated = productRepository.findById(product.getId()).get();
        assertEquals(9, updated.getAvailable());
        verifyNoInteractions(notificationService);
    }

    @Test
    void processOrder_normalProductOutOfStock_sendsDelayNotification() throws Exception {
        Product product = productRepository.save(
                new Product(null, 15, 0, ProductType.NORMAL, "USB Dongle", null, null, null));
        Order order = orderRepository.save(new Order(null, Set.of(product)));

        mockMvc.perform(post("/orders/{orderId}/processOrder", order.getId())
                .contentType("application/json"))
                .andExpect(status().isOk());

        verify(notificationService).sendDelayNotification(15, "USB Dongle");
    }

    // -------------------------------------------------------------------------
    // EXPIRABLE
    // -------------------------------------------------------------------------

    @Test
    void processOrder_expirableProductNotExpired_decrementsAvailable() throws Exception {
        Product product = productRepository.save(
                new Product(null, 15, 5, ProductType.EXPIRABLE, "Butter",
                        LocalDate.now().plusDays(30), null, null));
        Order order = orderRepository.save(new Order(null, Set.of(product)));

        mockMvc.perform(post("/orders/{orderId}/processOrder", order.getId())
                .contentType("application/json"))
                .andExpect(status().isOk());

        Product updated = productRepository.findById(product.getId()).get();
        assertEquals(4, updated.getAvailable());
        verifyNoInteractions(notificationService);
    }

    @Test
    void processOrder_expirableProductExpired_sendsExpirationNotification() throws Exception {
        LocalDate expiryDate = LocalDate.now().minusDays(2);
        Product product = productRepository.save(
                new Product(null, 90, 6, ProductType.EXPIRABLE, "Milk", expiryDate, null, null));
        Order order = orderRepository.save(new Order(null, Set.of(product)));

        mockMvc.perform(post("/orders/{orderId}/processOrder", order.getId())
                .contentType("application/json"))
                .andExpect(status().isOk());

        Product updated = productRepository.findById(product.getId()).get();
        assertEquals(0, updated.getAvailable());
        verify(notificationService).sendExpirationNotification("Milk", expiryDate);
    }

    // -------------------------------------------------------------------------
    // SEASONAL
    // -------------------------------------------------------------------------

    @Test
    void processOrder_seasonalProductInSeasonWithStock_decrementsAvailable() throws Exception {
        Product product = productRepository.save(
                new Product(null, 5, 10, ProductType.SEASONAL, "Watermelon",
                        null, LocalDate.now().minusDays(10), LocalDate.now().plusDays(60)));
        Order order = orderRepository.save(new Order(null, Set.of(product)));

        mockMvc.perform(post("/orders/{orderId}/processOrder", order.getId())
                .contentType("application/json"))
                .andExpect(status().isOk());

        Product updated = productRepository.findById(product.getId()).get();
        assertEquals(9, updated.getAvailable());
        verifyNoInteractions(notificationService);
    }

    @Test
    void processOrder_seasonalProductBeforeSeason_sendsOutOfStockNotification() throws Exception {
        Product product = productRepository.save(
                new Product(null, 5, 10, ProductType.SEASONAL, "Grapes",
                        null, LocalDate.now().plusDays(180), LocalDate.now().plusDays(240)));
        Order order = orderRepository.save(new Order(null, Set.of(product)));

        mockMvc.perform(post("/orders/{orderId}/processOrder", order.getId())
                .contentType("application/json"))
                .andExpect(status().isOk());

        verify(notificationService).sendOutOfStockNotification("Grapes");
    }
}
