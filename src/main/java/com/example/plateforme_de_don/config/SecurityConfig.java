package com.example.plateforme_de_don.config;

import com.example.plateforme_de_don.service.UtilisateurDetailsService;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.www.BasicAuthenticationFilter;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.security.web.authentication.www.BasicAuthenticationEntryPoint;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Bean
    SecurityFilterChain chaineFiltres(HttpSecurity http, AuthenticationProvider fournisseur)
            throws Exception {
        BasicAuthenticationEntryPoint pointEntree = new BasicAuthenticationEntryPoint();
        pointEntree.setRealmName("Plateforme de dons - identifiant : email ou pseudo");
        http
                .csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(session ->
                        session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .addFilterBefore(new BasicAuthenticationFilter(new ProviderManager(fournisseur)),
                        UsernamePasswordAuthenticationFilter.class)
                .exceptionHandling(exceptions -> exceptions.authenticationEntryPoint(pointEntree))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(HttpMethod.POST, "/utilisateurs", "/inscription")
                        .permitAll()
                        .requestMatchers(HttpMethod.GET, "/", "/annonce/**",
                                "/inscription").permitAll()
                        .requestMatchers(HttpMethod.GET, "/annonces", "/annonces/**").permitAll()
                        .requestMatchers(HttpMethod.GET, "/utilisateurs/**").permitAll()
                        .requestMatchers("/css/**", "/favicon.ico").permitAll()
                        .anyRequest().authenticated());
        return http.build();
    }

    @Bean
    PasswordEncoder encodeurMotsDePasse() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    AuthenticationProvider fournisseurAuthentification(UtilisateurDetailsService detailsService,
            PasswordEncoder encodeur) {
        DaoAuthenticationProvider fournisseur = new DaoAuthenticationProvider(detailsService);
        fournisseur.setPasswordEncoder(encodeur);
        return fournisseur;
    }
}
