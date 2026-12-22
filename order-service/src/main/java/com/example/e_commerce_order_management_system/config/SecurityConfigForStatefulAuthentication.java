//package com.example.e_commerce_order_management_system.config;
//
//import jakarta.servlet.http.HttpServletResponse;
//import org.springframework.context.annotation.Bean;
//import org.springframework.context.annotation.Configuration;
//import org.springframework.security.config.annotation.web.builders.HttpSecurity;
//import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
//import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
//import org.springframework.security.config.http.SessionCreationPolicy;
//import org.springframework.security.web.SecurityFilterChain;
//import org.springframework.security.web.authentication.session.ChangeSessionIdAuthenticationStrategy;
//import org.springframework.security.web.authentication.session.CompositeSessionAuthenticationStrategy;
//import org.springframework.security.web.authentication.session.SessionAuthenticationStrategy;
//import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
//import org.springframework.security.web.context.SecurityContextRepository;
//import org.springframework.security.web.csrf.CsrfAuthenticationStrategy;
//import org.springframework.security.web.csrf.CsrfFilter;
//import org.springframework.security.web.csrf.HttpSessionCsrfTokenRepository;
//import org.springframework.security.web.savedrequest.NullRequestCache;
//
//import java.util.List;
//
//@Configuration
//@EnableWebSecurity
//public class SecurityConfigForStatefulAuthentication {
//
//    @Bean
//    public SecurityContextRepository securityContextRepository() {
//        return new HttpSessionSecurityContextRepository();
//    }

//    @Bean
//    public HttpSessionCsrfTokenRepository csrfTokenRepository() {
//        return new HttpSessionCsrfTokenRepository();
//    }
//
//    @Bean
//    public SessionAuthenticationStrategy sessionAuthenticationStrategy(
//            HttpSessionCsrfTokenRepository csrfTokenRepository) {
//
//        return new CompositeSessionAuthenticationStrategy(List.of(
//                new ChangeSessionIdAuthenticationStrategy(),
//                new CsrfAuthenticationStrategy(csrfTokenRepository)
//        ));
//    }
//
//    @Bean
//    public SecurityFilterChain securityFilterChain(
//            HttpSecurity http,
//            SecurityContextRepository securityContextRepository,
//            HttpSessionCsrfTokenRepository csrfTokenRepository) throws Exception {
//
//        http
//                .csrf(csrf ->
//                        csrf.csrfTokenRepository(csrfTokenRepository)
//                )
//                .authorizeHttpRequests(auth -> auth
//                        .requestMatchers("/auth/login", "/auth/csrf").permitAll()
//                        .requestMatchers("/api/customer/create").permitAll()
//                        .requestMatchers("/api/product/**").hasRole("ADMIN")
//                        .requestMatchers("/api/orders/**").hasRole("CUSTOMER")
//                        .requestMatchers(
//                                "/actuator/prometheus",
//                                "/actuator/health"
//                        ).permitAll()
//                        .anyRequest().authenticated()
//                )
//                .sessionManagement(session ->
//                        session.sessionCreationPolicy(SessionCreationPolicy.IF_REQUIRED)
//                )
//                .securityContext(context -> context
//                        .securityContextRepository(securityContextRepository)
//                        .requireExplicitSave(true)
//                )
//                .requestCache(cache ->
//                        cache.requestCache(new NullRequestCache())
//                )
//                .exceptionHandling(exceptions -> exceptions
//                        .authenticationEntryPoint((request, response, exception) ->
//                                response.sendError(
//                                        HttpServletResponse.SC_UNAUTHORIZED,
//                                        "Authentication required"
//                                )
//                        )
//                        .accessDeniedHandler((request, response, exception) ->
//                                response.sendError(
//                                        HttpServletResponse.SC_FORBIDDEN,
//                                        "Access denied"
//                                )
//                        )
//                )
//                .logout(logout -> logout
//                        .logoutUrl("/auth/logout")
//                        .invalidateHttpSession(true)
//                        .clearAuthentication(true)
//                        .deleteCookies("JSESSIONID")
//                        .logoutSuccessHandler((request, response, authentication) ->
//                                response.setStatus(HttpServletResponse.SC_NO_CONTENT)
//                        )
//                );
//
//        return http.build();
//    }
//}
