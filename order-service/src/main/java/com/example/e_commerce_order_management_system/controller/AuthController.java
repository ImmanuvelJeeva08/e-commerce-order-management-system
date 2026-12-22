package com.example.e_commerce_order_management_system.controller;

import com.example.e_commerce_order_management_system.requestDTO.LoginRequest;
import com.example.e_commerce_order_management_system.responseDTO.LoginResponse;
import com.example.e_commerce_order_management_system.service.JwtService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.session.SessionAuthenticationStrategy;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;
//    private final SecurityContextRepository securityContextRepository;
//    private final SessionAuthenticationStrategy sessionAuthenticationStrategy;

    @PostMapping("/login")
    public ResponseEntity<LoginResponse> login(@RequestBody LoginRequest loginRequest){

        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(loginRequest.email(), loginRequest.password())
        );

        String token = jwtService.generateToken(authentication);

        return ResponseEntity.
                status(HttpStatus.OK)
                .body(new LoginResponse(token, "Bearer"));
    }

//    @GetMapping("/csrf")
//    public CsrfToken csrf(CsrfToken csrfToken) {
//        return csrfToken;
//    }
//
//    @PostMapping("/login")
//    public ResponseEntity<Map<String, String>> login(@RequestBody LoginRequest loginRequest,
//                                                     HttpServletRequest request,
//                                                     HttpServletResponse response) {
//
//        Authentication authentication;
//
//        try {
//            authentication = authenticationManager.authenticate(new UsernamePasswordAuthenticationToken(
//                    loginRequest.email(),
//                    loginRequest.password())
//            );
//        } catch (AuthenticationException exception) {
//            return ResponseEntity.status(401)
//                    .body(Map.of("message", "Invalid email or password"));
//        }
//
//        // Rotate an existing session ID and reset the CSRF token.
//        sessionAuthenticationStrategy.onAuthentication(authentication, request, response);
//
//        SecurityContext context = SecurityContextHolder.createEmptyContext();
//
//        context.setAuthentication(authentication);
//        SecurityContextHolder.setContext(context);
//
//        // Persist authentication so subsequent requests can retrieve it.
//        securityContextRepository.saveContext(context, request, response);
//        CsrfToken csrfToken = (CsrfToken) request.getAttribute(CsrfToken.class.getName());
//
//        return ResponseEntity.ok(Map.of(
//                "message", "Login successful",
//                "header" , csrfToken.getHeaderName(),
//                "token" , csrfToken.getToken()
//        ));
//    }
}
