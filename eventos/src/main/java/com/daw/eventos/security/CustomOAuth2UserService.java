package com.daw.eventos.security;

import com.daw.eventos.model.Usuario;
import com.daw.eventos.service.UsuarioService;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.security.oauth2.client.userinfo.DefaultOAuth2UserService;
import org.springframework.security.oauth2.client.userinfo.OAuth2UserRequest;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import java.util.List;
import java.util.Map;

@Service
public class CustomOAuth2UserService extends DefaultOAuth2UserService {

    private final UsuarioService usuarioService;
    private final RestClient restClient = RestClient.create();

    public CustomOAuth2UserService(UsuarioService usuarioService) {
        this.usuarioService = usuarioService;
    }

    @Override
    public OAuth2User loadUser(OAuth2UserRequest request) throws OAuth2AuthenticationException {
        OAuth2User oauthUser = super.loadUser(request);
        String proveedor = request.getClientRegistration().getRegistrationId();
        Map<String, Object> atributos = oauthUser.getAttributes();

        Usuario usuario;
        try {
            if (proveedor.equals("google")) {
                usuario = procesarGoogle(atributos);
            } else if (proveedor.equals("github")) {
                usuario = procesarGithub(atributos, request.getAccessToken().getTokenValue());
            } else {
                throw error("proveedor_no_soportado");
            }
        } catch (IllegalArgumentException e) {
            throw error(e.getMessage());
        }

        // Spring no comprueba esto solo en OAuth2, hay que hacerlo a mano
        if (!usuario.isActivo()) {
            throw error("cuenta_desactivada");
        }

        return new UsuarioPrincipal(usuario, atributos);
    }

    private Usuario procesarGoogle(Map<String, Object> a) {
        boolean verificado = Boolean.TRUE.equals(a.get("email_verified"));
        return usuarioService.procesarOAuth("google",
                (String) a.get("sub"),
                (String) a.get("email"),
                verificado,
                (String) a.get("given_name"),
                (String) a.get("family_name"),
                (String) a.get("picture"));
    }

    private Usuario procesarGithub(Map<String, Object> a, String token) {
        String nombreCompleto = (String) a.get("name");
        if (nombreCompleto == null || nombreCompleto.isBlank()) {
            nombreCompleto = (String) a.get("login");
        }
        String nombre = nombreCompleto;
        String apellidos = "";
        int espacio = nombreCompleto.indexOf(' ');
        if (espacio > 0) {
            nombre = nombreCompleto.substring(0, espacio);
            apellidos = nombreCompleto.substring(espacio + 1);
        }

        // el email se pide aparte porque puede ser privado, y solo vale el principal verificado
        String email = emailVerificadoGithub(token);

        return usuarioService.procesarOAuth("github",
                String.valueOf(a.get("id")),
                email,
                email != null,
                nombre,
                apellidos,
                (String) a.get("avatar_url"));
    }

    private String emailVerificadoGithub(String token) {
        try {
            List<Map<String, Object>> emails = restClient.get()
                    .uri("https://api.github.com/user/emails")
                    .header("Authorization", "Bearer " + token)
                    .header("Accept", "application/vnd.github+json")
                    .retrieve()
                    .body(new ParameterizedTypeReference<List<Map<String, Object>>>() {});
            if (emails == null) {
                return null;
            }
            for (Map<String, Object> e : emails) {
                if (Boolean.TRUE.equals(e.get("primary")) && Boolean.TRUE.equals(e.get("verified"))) {
                    return (String) e.get("email");
                }
            }
        } catch (Exception e) {
            // si falla la consulta se trata como email no verificado
        }
        return null;
    }

    private OAuth2AuthenticationException error(String codigo) {
        return new OAuth2AuthenticationException(new OAuth2Error(codigo));
    }
}