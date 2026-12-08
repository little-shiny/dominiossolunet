
package com.dominiossolunet.config;

import com.dominiossolunet.model.Usuario;
import com.dominiossolunet.repository.UsuarioRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/**
 * Clase que inicia el admin para autenticación en caso de que no exista
 */
@Component
@RequiredArgsConstructor
public class UsuarioInicializador implements ApplicationRunner {

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;

    @Value("${app.admin.username:}")
    private String username;

    @Value("${app.admin.password:}")
    private String password;

    @Override
    public void run(ApplicationArguments args) {

        // No crear cuentas si no se han configurado las credenciales.
        if (username.isBlank() || password.isBlank()) {
            return;
        }

        // No duplicar el administrador si ya existe.
        if (usuarioRepository.existsByUsername(username)) {
            return;
        }

        Usuario usuario = new Usuario();
        usuario.setUsername(username);
        usuario.setPasswordHash(passwordEncoder.encode(password));
        usuario.setRol("ADMIN");
        usuario.setActivo(true);

        usuarioRepository.save(usuario);
    }
}
