package com.aizen.Bank_Management_Practice;

import java.io.Console;
import java.security.Principal;
import java.util.Arrays;
import java.util.Map;
import org.springframework.context.annotation.*;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.*;
import org.springframework.jdbc.core.JdbcTemplate;

@Configuration
class Access {
    @Bean
    InMemoryUserDetailsManager users() {
        var encoder = new BCryptPasswordEncoder(12);
        String operator = password("operator");
        String auditor = password("auditor");
        if (operator.equals(auditor)) throw new IllegalArgumentException("Use different passwords for the two roles.");
        return new InMemoryUserDetailsManager(
            User.withUsername("operator").password("{bcrypt}" + encoder.encode(operator)).roles("OPERATOR").build(),
            User.withUsername("auditor").password("{bcrypt}" + encoder.encode(auditor)).roles("AUDITOR").build());
    }

    private String password(String name) {
        String value = System.getenv("BANK_" + name.toUpperCase(java.util.Locale.ROOT) + "_PASSWORD");
        if (value == null) {
            Console console = System.console();
            if (console == null) throw new IllegalStateException("Set both BANK_OPERATOR_PASSWORD and BANK_AUDITOR_PASSWORD.");
            char[] input = console.readPassword("Choose a temporary %s password for this run (12-64 characters): ", name);
            if (input == null) throw new IllegalStateException("Password entry cancelled");
            value = new String(input);
            Arrays.fill(input, ' ');
        }
        if (value.isBlank() || value.length() < 12 || value.length() > 64 ||
                value.getBytes(java.nio.charset.StandardCharsets.UTF_8).length > 72)
            throw new IllegalArgumentException("Use 12-64 characters and at most 72 UTF-8 bytes for " + name);
        return value;
    }

    @Bean
    SecurityFilterChain chain(HttpSecurity http) throws Exception {
        return http
            .authorizeHttpRequests(auth -> auth
                .requestMatchers("/signin.html", "/signin.js", "/style.css", "/session", "/health", "/error").permitAll()
                .requestMatchers(HttpMethod.GET, "/**").authenticated()
                .anyRequest().hasRole("OPERATOR"))
            .headers(h -> h.contentSecurityPolicy(c -> c.policyDirectives(
                "default-src 'self'; style-src 'self' 'unsafe-inline'; base-uri 'none'; frame-ancestors 'none'; form-action 'self'; object-src 'none'")))
            .formLogin(f -> f.loginPage("/signin.html").loginProcessingUrl("/login")
                .defaultSuccessUrl("/", true).failureUrl("/signin.html?error").permitAll())
            .logout(l -> l.logoutSuccessUrl("/signin.html").deleteCookies("BANKSESSION"))
            .exceptionHandling(e -> e.authenticationEntryPoint((req,res,ex) -> {
                if ("/".equals(req.getRequestURI()) || "/index.html".equals(req.getRequestURI()))
                    res.sendRedirect("/signin.html");
                else res.setStatus(401);
            }))
            .build();
    }
}

@RestController
class SessionController {
    private final JdbcTemplate db;
    SessionController(JdbcTemplate db) { this.db = db; }

    @GetMapping("/session")
    Map<String,String> session(Principal principal, CsrfToken token) {
        return Map.of("user", principal == null ? "" : principal.getName(), "csrf", token.getToken());
    }

    @GetMapping("/health")
    Map<String,String> health() {
        db.queryForObject("SELECT 1", Integer.class);
        return Map.of("status","ok","application","bank");
    }
}
