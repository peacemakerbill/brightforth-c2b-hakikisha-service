package com.brightforth.hakikisha.config;

import com.brightforth.hakikisha.security.PersonInterceptor;
import com.brightforth.hakikisha.security.SafaricomInterceptor;
import com.brightforth.hakikisha.security.StaffInterceptor;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
@RestController
public class WebConfig implements WebMvcConfigurer {
    private final SafaricomInterceptor safaricom;
    private final StaffInterceptor staff;
    private final PersonInterceptor person;
    private final List<String> origins;

    public WebConfig(SafaricomInterceptor safaricom, StaffInterceptor staff, PersonInterceptor person,
                     @Value("${app.allowed-origins}") List<String> origins) {
        this.safaricom = safaricom;
        this.staff = staff;
        this.person = person;
        this.origins = origins;
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(safaricom).addPathPatterns("/api/v1/c2b/**");
        registry.addInterceptor(staff).addPathPatterns("/api/v1/admin/**");
        registry.addInterceptor(person).addPathPatterns("/api/v1/privacy/**");
    }

    @Override
    public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping("/**").allowedOriginPatterns(origins.toArray(new String[0]))
                .allowedMethods("GET", "POST", "OPTIONS").allowedHeaders("Authorization", "Content-Type").maxAge(3600);
    }

    @GetMapping("/health")
    public Map<String, String> health() {
        return Map.of("status", "UP", "service", "brightforth-c2b-hakikisha-service");
    }
}
