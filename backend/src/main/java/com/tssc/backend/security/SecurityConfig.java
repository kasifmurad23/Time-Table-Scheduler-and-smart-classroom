package com.tssc.backend.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.tssc.backend.entity.AppUser;
import com.tssc.backend.repository.AppUserRepository;
import com.tssc.backend.dto.response.ApiErrorResponse;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.filter.OncePerRequestFilter;

import javax.crypto.SecretKey;
import java.io.IOException;
import java.util.Base64;
import java.util.List;
import java.util.Locale;
import java.time.Instant;
import java.util.Map;

@Configuration
@EnableMethodSecurity
public class SecurityConfig {
    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    SecretKey jwtKey(@Value("${app.jwt.secret}") String secret) {
        byte[] key = Base64.getDecoder().decode(secret);
        if (key.length < 32)
            throw new IllegalStateException("JWT_SECRET must be a base64 encoded key of at least 32 bytes");
        return Keys.hmacShaKeyFor(key);
    }

    @Bean
    SecurityFilterChain filterChain(HttpSecurity http, JwtFilter filter, ObjectMapper mapper,
                                    CorsConfigurationSource corsConfigurationSource) throws Exception {
        return http.csrf(csrf -> csrf.disable())
                .cors(cors -> cors.configurationSource(corsConfigurationSource))
                .httpBasic(b -> b.disable()).formLogin(f -> f.disable())
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(a -> a.requestMatchers("/health", "/api/health", "/api/auth/login", "/api/auth/refresh", "/api/auth/provision-admin").permitAll()
                        .requestMatchers("/api/sections/access").permitAll()
                        .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll().anyRequest().authenticated())
                .exceptionHandling(e -> e.authenticationEntryPoint((req,res,ex)->writeError(mapper,req,res,401,"unauthorized","Authentication is required."))
                        .accessDeniedHandler((req,res,ex)->writeError(mapper,req,res,403,"forbidden","You do not have permission to perform this action.")))
                .addFilterBefore(filter, UsernamePasswordAuthenticationFilter.class).build();
    }

    @Bean
    JwtFilter jwtFilter(SecretKey key, ObjectMapper mapper, AppUserRepository users) {
        return new JwtFilter(key, mapper, users);
    }

    private static void writeError(ObjectMapper mapper,HttpServletRequest req,HttpServletResponse res,int status,String code,String message)throws IOException {
        res.setStatus(status);res.setContentType("application/json");mapper.writeValue(res.getOutputStream(),new ApiErrorResponse(Instant.now(),status,status==401?"Unauthorized":"Forbidden",code,message,req.getRequestURI(),Map.of()));
    }

    public static class JwtFilter extends OncePerRequestFilter {
        private final SecretKey key;
        private final ObjectMapper mapper;
        private final AppUserRepository users;

        JwtFilter(SecretKey k, ObjectMapper mapper, AppUserRepository users) {
            key = k;
            this.mapper=mapper;
            this.users = users;
        }

        @Override
        protected void doFilterInternal(HttpServletRequest req, HttpServletResponse res, FilterChain chain) throws ServletException, IOException {
            String h = req.getHeader("Authorization");
            if (h != null && h.startsWith("Bearer ")) try {
                var claims = Jwts.parser().verifyWith(key).build().parseSignedClaims(h.substring(7)).getPayload();
                String id = claims.getSubject();
                AppUser user = users.findById(id).filter(AppUser::isEnabled).orElse(null);
                if (user == null) {
                    writeError(mapper,req,res,401,"unauthorized","Invalid or expired access token.");
                    return;
                }
                Integer tokenVersion = claims.get("auth_version", Integer.class);
                if (tokenVersion == null || tokenVersion != user.getAuthVersion()) {
                    writeError(mapper,req,res,401,"unauthorized","Invalid or expired access token.");
                    return;
                }
                String role = user.getRole();
                if (user.isMustChangePassword() && !allowedDuringPasswordChange(req)) {
                    writeError(mapper,req,res,403,"password_change_required","Change your temporary password before accessing the application.");
                    return;
                }
                req.setAttribute("userId", id);
                req.setAttribute("role", role);
                var auth = new UsernamePasswordAuthenticationToken(id, null, List.of(new SimpleGrantedAuthority("ROLE_" + role.toUpperCase(Locale.ROOT))));
                org.springframework.security.core.context.SecurityContextHolder.getContext().setAuthentication(auth);
            } catch (Exception invalidToken) {
                writeError(mapper,req,res,401,"unauthorized","Invalid or expired access token.");
                return;
            }
            chain.doFilter(req, res);
        }

        private boolean allowedDuringPasswordChange(HttpServletRequest request) {
            String path = request.getRequestURI();
            return ("/api/auth/change-password".equals(path) && "POST".equals(request.getMethod()))
                    || ("/api/auth/me".equals(path) && "GET".equals(request.getMethod()))
                    || ("/api/auth/logout".equals(path) && "POST".equals(request.getMethod()));
        }
    }
}
