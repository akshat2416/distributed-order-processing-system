package com.application.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;
import java.time.Instant;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Document(collection = "orders")
public class Order {
    @Id
    private String id;
    private String productId;
    private Integer quantityOrdered;
    private String status;
    private Instant timestamp;

    public Order(String productId, Integer quantityOrdered, String status) {
        this.productId = productId;
        this.quantityOrdered = quantityOrdered;
        this.status = status;
        this.timestamp = Instant.now();
    }
}