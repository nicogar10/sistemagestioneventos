package com.daw.eventos.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.intercept.AuthorizationFilter;

import com.daw.eventos.repository.UsuarioRepository;
import com.daw.eventos.security.CuentaActivaFilter;
import com.daw.eventos.security.CustomOAuth2UserService;

@Configuration
public class SecurityConfig {

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http,
            CustomOAuth2UserService oauth2UserService,
            UsuarioRepository usuarioRepository) throws Exception {

        http
            .addFilterBefore(new CuentaActivaFilter(usuarioRepository),
                    AuthorizationFilter.class)

            .authorizeHttpRequests(auth -> auth
                .requestMatchers("/", "/login", "/registro",
                        "/confirmar", "/recuperar", "/restablecer",
                        "/error", "/css/**", "/js/**", "/img/**")
                .permitAll()

                // Catalogo y detalle publico de eventos
                .requestMatchers(HttpMethod.GET,
                        "/eventos", "/eventos/{id:[0-9]+}")
                .permitAll()

                .requestMatchers("/admin/**").hasRole("ADMIN")
                .anyRequest().authenticated())

            .formLogin(form -> form
                .loginPage("/login")
                .usernameParameter("email")
                .defaultSuccessUrl("/")
                .permitAll())

            .oauth2Login(oauth -> oauth
                .loginPage("/login")
                .userInfoEndpoint(info ->
                        info.userService(oauth2UserService))
                .defaultSuccessUrl("/")
                .failureUrl("/login?errorOauth"))

            .logout(logout -> logout
                .logoutUrl("/logout")
                .logoutSuccessUrl("/")
                .permitAll());

        return http.build();
    }
}