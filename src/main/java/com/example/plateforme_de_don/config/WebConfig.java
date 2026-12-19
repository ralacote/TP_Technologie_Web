package com.example.plateforme_de_don.config;

import jakarta.servlet.Filter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.web.filter.ShallowEtagHeaderFilter;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.ModelAndView;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class WebConfig implements WebMvcConfigurer {

    @Bean
    Filter filtreEtag() {
        return new ShallowEtagHeaderFilter();
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(new HandlerInterceptor() {
            @Override
            public void postHandle(HttpServletRequest requete, HttpServletResponse reponse,
                    Object gestionnaire, ModelAndView modele) {
                if ("GET".equalsIgnoreCase(requete.getMethod())
                        && !reponse.containsHeader(HttpHeaders.CACHE_CONTROL)) {
                    reponse.setHeader(HttpHeaders.CACHE_CONTROL, "no-cache");
                }
            }
        });
    }
}
