package com.aryanmouli.inventory;
import com.aryanmouli.common.JwtAuthFilter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
@SpringBootApplication(scanBasePackages = {"com.aryanmouli.inventory", "com.aryanmouli.common"})
public class InventoryApplication {
    public static void main(String[] args) { SpringApplication.run(InventoryApplication.class, args); }

    @Bean
    FilterRegistrationBean<JwtAuthFilter> jwtAuthFilter(@Value("${app.jwt.secret}") String secret) {
        FilterRegistrationBean<JwtAuthFilter> bean = new FilterRegistrationBean<>(new JwtAuthFilter(secret));
        bean.setOrder(2);
        return bean;
    }
}
