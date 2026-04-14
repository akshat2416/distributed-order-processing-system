package com.application.service;

import com.application.dto.*;
import com.application.model.Order;
import com.application.model.Product;
import com.application.repository.OrderRepository;
import com.application.repository.ProductRepository;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class InventoryService {

    private final ProductRepository productRepository;
    private final OrderRepository orderRepository;

    public InventoryService(ProductRepository productRepository, OrderRepository orderRepository) {
        this.productRepository = productRepository;
        this.orderRepository = orderRepository;
    }

    public ProductResponse addProduct(ProductRequest request) {
        Product product = new Product(request.getName(), request.getPrice(), request.getStockCount());
        Product savedProduct = productRepository.save(product);
        return mapToProductResponse(savedProduct);
    }

    @Cacheable(value = "products", key = "#id")
    public ProductResponse getProduct(String id) {
        System.out.println("Fetching product from MongoDB (Cache Miss) for ID: " + id);
        Product product = getProductEntity(id);
        return mapToProductResponse(product);
    }


    @Transactional
    @CacheEvict(value = "products", key = "#request.productId")
    public OrderResponse createOrder(OrderRequest request) {
        int maxRetries = 3;
        int attempt = 0;

        while (attempt < maxRetries) {
            try {
                Product product = getProductEntity(request.getProductId());

                if (product.getStockCount() < request.getQuantity()) {
                    throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Insufficient stock");
                }

                product.setStockCount(product.getStockCount() - request.getQuantity());
                productRepository.save(product);

                Order order = new Order(request.getProductId(), request.getQuantity(), "COMPLETED");
                Order savedOrder = orderRepository.save(order);

                return mapToOrderResponse(savedOrder);

            } catch (OptimisticLockingFailureException e) {
                attempt++;
                if (attempt == maxRetries) {
                    throw new ResponseStatusException(HttpStatus.CONFLICT, "Server busy, please retry.");
                }
                try {
                    Thread.sleep(50);
                } catch (InterruptedException ie) {
                    Thread.currentThread().interrupt();

                    throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Processing interrupted");
                }
            }
        }
        throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Order processing failed");
    }

    private Product getProductEntity(String id) {
        return productRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Product not found"));
    }

    private ProductResponse mapToProductResponse(Product p) {
        return new ProductResponse(p.getId(), p.getName(), p.getPrice(), p.getStockCount());
    }

    private OrderResponse mapToOrderResponse(Order o) {
        return new OrderResponse(o.getId(), o.getProductId(), o.getQuantityOrdered(), o.getStatus(), o.getTimestamp());
    }
}