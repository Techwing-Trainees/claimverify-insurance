package com.example.demo.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;

@Configuration
public class OpenClawConfig {

    @Bean
    public RestClient restClient() {
        return RestClient.builder().build();
    }
}
