package com.nimbleways.springboilerplate.services.implementations;

import com.nimbleways.springboilerplate.entities.Product;
import com.nimbleways.springboilerplate.entities.ProductType;
import com.nimbleways.springboilerplate.repositories.ProductRepository;
import com.nimbleways.springboilerplate.utils.Annotations.UnitTest;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.springframework.test.context.junit.jupiter.SpringExtension;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;

@ExtendWith(SpringExtension.class)
@UnitTest
public class MyUnitTests {

    @Mock
    private NotificationService notificationService;
    @Mock
    private ProductRepository productRepository;
    @InjectMocks
    private ProductService productService;

    // -------------------------------------------------------------------------
    // NORMAL
    // -------------------------------------------------------------------------

    @Test
    void normalProduct_whenAvailable_decrementsStock() {
        Product product = new Product(null, 15, 10, ProductType.NORMAL, "USB Cable", null, null, null);
        Mockito.when(productRepository.save(product)).thenReturn(product);

        productService.processNormalProduct(product);

        assertEquals(9, product.getAvailable());
        Mockito.verify(productRepository).save(product);
        Mockito.verifyNoInteractions(notificationService);
    }

    @Test
    void normalProduct_whenUnavailable_notifiesDelay() {
        Product product = new Product(null, 15, 0, ProductType.NORMAL, "RJ45 Cable", null, null, null);
        Mockito.when(productRepository.save(product)).thenReturn(product);

        productService.processNormalProduct(product);

        assertEquals(15, product.getLeadTime());
        Mockito.verify(productRepository).save(product);
        Mockito.verify(notificationService).sendDelayNotification(15, "RJ45 Cable");
    }

    @Test
    void normalProduct_whenUnavailableAndNoLeadTime_doesNothing() {
        Product product = new Product(null, 0, 0, ProductType.NORMAL, "Discontinued Item", null, null, null);

        productService.processNormalProduct(product);

        Mockito.verifyNoInteractions(productRepository);
        Mockito.verifyNoInteractions(notificationService);
    }

    // -------------------------------------------------------------------------
    // SEASONAL
    // -------------------------------------------------------------------------

    @Test
    void seasonalProduct_inSeasonWithStock_decrementsStock() {
        Product product = new Product(null, 5, 10, ProductType.SEASONAL, "Watermelon",
                null, LocalDate.now().minusDays(10), LocalDate.now().plusDays(50));
        Mockito.when(productRepository.save(product)).thenReturn(product);

        productService.processSeasonalProduct(product);

        assertEquals(9, product.getAvailable());
        Mockito.verify(productRepository).save(product);
        Mockito.verifyNoInteractions(notificationService);
    }

    @Test
    void seasonalProduct_inSeasonNoStock_leadTimeFitsInSeason_notifiesDelay() {
        Product product = new Product(null, 5, 0, ProductType.SEASONAL, "Watermelon",
                null, LocalDate.now().minusDays(10), LocalDate.now().plusDays(50));
        Mockito.when(productRepository.save(product)).thenReturn(product);

        productService.processSeasonalProduct(product);

        Mockito.verify(notificationService).sendDelayNotification(5, "Watermelon");
        Mockito.verify(productRepository).save(product);
    }

    @Test
    void seasonalProduct_inSeasonNoStock_leadTimeExceedsSeason_sendsOutOfStock() {
        Product product = new Product(null, 60, 0, ProductType.SEASONAL, "Watermelon",
                null, LocalDate.now().minusDays(10), LocalDate.now().plusDays(30));
        Mockito.when(productRepository.save(product)).thenReturn(product);

        productService.processSeasonalProduct(product);

        assertEquals(0, product.getAvailable());
        Mockito.verify(notificationService).sendOutOfStockNotification("Watermelon");
        Mockito.verify(productRepository).save(product);
    }

    @Test
    void seasonalProduct_beforeSeason_sendsOutOfStock() {
        Product product = new Product(null, 5, 10, ProductType.SEASONAL, "Grapes",
                null, LocalDate.now().plusDays(30), LocalDate.now().plusDays(90));
        Mockito.when(productRepository.save(product)).thenReturn(product);

        productService.processSeasonalProduct(product);

        Mockito.verify(notificationService).sendOutOfStockNotification("Grapes");
        Mockito.verify(productRepository).save(product);
    }

    @Test
    void seasonalProduct_afterSeason_sendsOutOfStock() {
        Product product = new Product(null, 5, 10, ProductType.SEASONAL, "Strawberry",
                null, LocalDate.now().minusDays(90), LocalDate.now().minusDays(10));
        Mockito.when(productRepository.save(product)).thenReturn(product);

        productService.processSeasonalProduct(product);

        assertEquals(0, product.getAvailable());
        Mockito.verify(notificationService).sendOutOfStockNotification("Strawberry");
        Mockito.verify(productRepository).save(product);
    }

    // -------------------------------------------------------------------------
    // EXPIRABLE
    // -------------------------------------------------------------------------

    @Test
    void expirableProduct_notExpiredWithStock_decrementsStock() {
        Product product = new Product(null, 10, 5, ProductType.EXPIRABLE, "Butter",
                LocalDate.now().plusDays(30), null, null);
        Mockito.when(productRepository.save(product)).thenReturn(product);

        productService.processExpirableProduct(product);

        assertEquals(4, product.getAvailable());
        Mockito.verify(productRepository).save(product);
        Mockito.verifyNoInteractions(notificationService);
    }

    @Test
    void expirableProduct_expired_sendsExpirationNotification() {
        LocalDate expiryDate = LocalDate.now().minusDays(2);
        Product product = new Product(null, 90, 6, ProductType.EXPIRABLE, "Milk",
                expiryDate, null, null);
        Mockito.when(productRepository.save(product)).thenReturn(product);

        productService.processExpirableProduct(product);

        assertEquals(0, product.getAvailable());
        Mockito.verify(notificationService).sendExpirationNotification("Milk", expiryDate);
        Mockito.verify(productRepository).save(product);
    }

    @Test
    void expirableProduct_notExpiredButNoStock_sendsExpirationNotification() {
        LocalDate expiryDate = LocalDate.now().plusDays(10);
        Product product = new Product(null, 10, 0, ProductType.EXPIRABLE, "Yogurt",
                expiryDate, null, null);
        Mockito.when(productRepository.save(product)).thenReturn(product);

        productService.processExpirableProduct(product);

        assertEquals(0, product.getAvailable());
        Mockito.verify(notificationService).sendExpirationNotification("Yogurt", expiryDate);
        Mockito.verify(productRepository).save(product);
    }
}
