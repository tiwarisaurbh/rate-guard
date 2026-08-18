package com.rateguard.config;

import com.rateguard.filter.RateLimitFilter;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@RequiredArgsConstructor
public class FilterConfig {

    // Inject the RateLimitFilter managed by Spring (lombok will handle this via @RequiredArgsConstructor)
    private final RateLimitFilter rateLimitFilter;

    @Bean
    public FilterRegistrationBean<RateLimitFilter> rateLimitFilterRegistration() {
        FilterRegistrationBean<RateLimitFilter> registrationBean =
                new FilterRegistrationBean<>();

        // Use the injected instance instead of creating a new one
        registrationBean.setFilter(rateLimitFilter);

        registrationBean.addUrlPatterns("/*");
        registrationBean.setOrder(1);

        return registrationBean;
    }
}