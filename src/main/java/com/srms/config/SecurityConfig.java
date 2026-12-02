package com.srms.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.AnonymousAuthenticationFilter;

import com.srms.auth.security.LoginFailureHandler;
import com.srms.auth.security.LoginSuccessHandler;
import com.srms.auth.security.PasswordChangeRequiredFilter;

/**
 * Central security rules: who can open which URL, how login and logout work,
 * and which browser security headers are sent.
 */
@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {

    private static final String[] PUBLIC_PATHS = {
            "/", "/login", "/register", "/error", "/favicon.ico",
            "/rooms", "/rooms/**", "/book", "/about", "/services", "/reviews", "/contact",
            "/css/**", "/js/**", "/img/**", "/uploads/**"
    };

    /** Only these external hosts are trusted (Bootstrap, icons, Google Fonts). */
    private static final String CONTENT_SECURITY_POLICY = String.join("; ",
            "default-src 'self'",
            "script-src 'self' https://cdn.jsdelivr.net",
            "style-src 'self' 'unsafe-inline' https://cdn.jsdelivr.net https://fonts.googleapis.com",
            "font-src 'self' https://cdn.jsdelivr.net https://fonts.gstatic.com",
            "img-src 'self' data:",
            "connect-src 'self'",
            "frame-ancestors 'none'",
            "base-uri 'self'",
            "form-action 'self'");

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http,
                                                   LoginSuccessHandler successHandler,
                                                   LoginFailureHandler failureHandler,
                                                   Environment environment) throws Exception {

        boolean devProfile = environment.acceptsProfiles(Profiles.of("dev"));

        http
                .authorizeHttpRequests(auth -> {
                    auth.requestMatchers(PUBLIC_PATHS).permitAll();
                    if (devProfile) {
                        auth.requestMatchers("/dev/**").permitAll();
                    } else {
                        auth.requestMatchers("/dev/**").denyAll();
                    }
                    auth.requestMatchers("/admin/**").hasRole("ADMIN");
                    auth.requestMatchers("/manager/**").hasRole("MANAGER");
                    auth.requestMatchers("/employee/**").hasRole("EMPLOYEE");
                    auth.requestMatchers("/guest/**").hasRole("GUEST");
                    auth.anyRequest().authenticated();
                })
                .formLogin(form -> form
                        .loginPage("/login")
                        .loginProcessingUrl("/login")
                        .usernameParameter("email")
                        .passwordParameter("password")
                        .successHandler(successHandler)
                        .failureHandler(failureHandler)
                        .permitAll())
                .logout(logout -> logout
                        .logoutUrl("/logout")
                        .logoutSuccessUrl("/login?logout")
                        .invalidateHttpSession(true)
                        .deleteCookies("JSESSIONID")
                        .permitAll())
                .headers(headers -> headers
                        .contentSecurityPolicy(csp -> csp.policyDirectives(CONTENT_SECURITY_POLICY)))
                .addFilterAfter(new PasswordChangeRequiredFilter(), AnonymousAuthenticationFilter.class);

        // CSRF protection stays at its secure default (enabled for every POST form).
        return http.build();
    }
}
