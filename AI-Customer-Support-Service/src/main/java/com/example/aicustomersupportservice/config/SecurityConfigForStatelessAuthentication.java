package com.example.aicustomersupportservice.config;

import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
@EnableWebSecurity
@RequiredArgsConstructor
public class SecurityConfigForStatelessAuthentication {

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity httpSecurity) throws Exception {
        httpSecurity.csrf( csrf -> csrf.disable())
                .authorizeHttpRequests( auth ->

                        auth.requestMatchers("/api/chat").hasAuthority("ROLE_CUSTOMER")
                                .anyRequest().denyAll()
                ).oauth2ResourceServer( oauth ->  //Validates the JWT and establishes the authenticated user for the request.
                                            oauth.jwt( jwt ->
                                                jwt.jwtAuthenticationConverter(jwtAuthenticationConverter())
                                            )
                ).sessionManagement( session ->
                        session.sessionCreationPolicy(
                                //Without this setting, JWT bearer authentication still does not automatically become session authentication. Adding STATELESS explicitly makes your intended session policy clear
                                SessionCreationPolicy.STATELESS
                        )
                );

        return httpSecurity.build();
    }

    @Bean
    public JwtAuthenticationConverter jwtAuthenticationConverter(){

        JwtGrantedAuthoritiesConverter jwtGrantedAuthoritiesConverter = new JwtGrantedAuthoritiesConverter();
        jwtGrantedAuthoritiesConverter.setAuthoritiesClaimName("roles");
        jwtGrantedAuthoritiesConverter.setAuthorityPrefix("");

        JwtAuthenticationConverter jwtAuthenticationConverter = new JwtAuthenticationConverter();
        jwtAuthenticationConverter.setJwtGrantedAuthoritiesConverter(jwtGrantedAuthoritiesConverter);

        return jwtAuthenticationConverter;
    }
}
