package com.daw.eventos.security;

import com.daw.eventos.model.Usuario;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.oauth2.core.user.OAuth2User;
import java.util.Collection;
import java.util.List;
import java.util.Map;

public class UsuarioPrincipal implements UserDetails, OAuth2User {

    private final Long id;
    private final String email;
    private final String password;
    private final boolean activo;
    private final Collection<? extends GrantedAuthority> authorities;
    private final Map<String, Object> attributes;

    public UsuarioPrincipal(Usuario usuario) {
        this(usuario, Map.of());
    }

    public UsuarioPrincipal(Usuario usuario, Map<String, Object> attributes) {
        this.id = usuario.getId();
        this.email = usuario.getEmail();
        this.password = usuario.getPassword();
        this.activo = usuario.isActivo() && usuario.isEmailConfirmado();
        this.authorities = List.of(new SimpleGrantedAuthority("ROLE_" + usuario.getRol().name()));
        this.attributes = attributes;
    }

    public Long getId() {

        return id;

    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {

        return authorities;

    }

    @Override
    public String getPassword() {

        return password;

    }

    @Override
    public String getUsername() {

        return email;

    }

    @Override
    public boolean isEnabled() {

        return activo;

    }

    @Override
    public Map<String, Object> getAttributes() {
        
        return attributes;

    }

    // en OAuth2 el "name" es el ID interno, no el email
    @Override
    public String getName() {
        
        return String.valueOf(id);

    }
}