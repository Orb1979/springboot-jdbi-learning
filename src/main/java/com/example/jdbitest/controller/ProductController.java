package com.example.jdbitest.controller;

import java.net.URI;
import java.util.List;

import com.example.jdbitest.model.Product;
import com.example.jdbitest.service.OrderService;
import com.example.jdbitest.service.ProductService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/products")
public class ProductController {

    private final ProductService productService;

    private final OrderService orderService;

    public ProductController(ProductService productService, OrderService orderService) {
        this.productService = productService;
        this.orderService = orderService;
    }

    @PostMapping
    ResponseEntity<ProductResponse> create(@Valid @RequestBody ProductRequest request) {
        Product product = productService.create(request.name(), request.price());
        return ResponseEntity.created(URI.create("/products/" + product.id()))
                .body(ProductResponse.from(product));
    }

    @GetMapping("/{id}")
    ProductResponse get(@PathVariable long id) {
        return ProductResponse.from(productService.get(id));
    }

    @GetMapping
    List<ProductResponse> list() {
        return productService.list().stream().map(ProductResponse::from).toList();
    }

    @GetMapping(params = "name")
    List<ProductResponse> search(@RequestParam String name) {
        return productService.searchByName(name).stream().map(ProductResponse::from).toList();
    }

    @GetMapping("/unordered")
    List<ProductResponse> listUnordered() {
        return orderService.unorderedProducts().stream().map(ProductResponse::from).toList();
    }

    @GetMapping("/{id}/orders")
    List<OrderSummaryResponse> listOrders(@PathVariable long id) {
        return orderService.listByProduct(id).stream().map(OrderSummaryResponse::from).toList();
    }

    @PutMapping("/{id}")
    ProductResponse update(@PathVariable long id, @Valid @RequestBody ProductRequest request) {
        return ProductResponse.from(productService.update(id, request.name(), request.price()));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void delete(@PathVariable long id) {
        productService.delete(id);
    }
}
