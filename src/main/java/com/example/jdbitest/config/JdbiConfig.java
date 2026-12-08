package com.example.jdbitest.config;

import javax.sql.DataSource;

import com.example.jdbitest.repository.CustomerRepository;
import com.example.jdbitest.repository.OrderRepository;
import com.example.jdbitest.repository.ProductRepository;
import org.jdbi.v3.core.Jdbi;
import org.jdbi.v3.postgres.PostgresPlugin;
import org.jdbi.v3.sqlobject.SqlObjectPlugin;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.datasource.TransactionAwareDataSourceProxy;

@Configuration
public class JdbiConfig {

    @Bean
    Jdbi jdbi(DataSource dataSource) {
        // The proxy makes JDBI join Spring-managed @Transactional transactions.
        return Jdbi.create(new TransactionAwareDataSourceProxy(dataSource))
                .installPlugin(new SqlObjectPlugin())
                .installPlugin(new PostgresPlugin());
    }

    @Bean
    CustomerRepository customerRepository(Jdbi jdbi) {
        return jdbi.onDemand(CustomerRepository.class);
    }

    @Bean
    ProductRepository productRepository(Jdbi jdbi) {
        return jdbi.onDemand(ProductRepository.class);
    }

    @Bean
    OrderRepository orderRepository(Jdbi jdbi) {
        return jdbi.onDemand(OrderRepository.class);
    }
}
