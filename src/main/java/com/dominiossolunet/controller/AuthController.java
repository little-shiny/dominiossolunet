package com.dominiossolunet.controller;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.Map;

@RestController
@RequestMapping("/auth")
public class AuthController {

    /**
     * Obtiene el token CSRF.
     */
    @GetMapping("/csrf")
    public Map<String, String> csrf(CsrfToken csrfToken) {

        return Map.of(
                "token", csrfToken.getToken(),
                "headerName", csrfToken.getHeaderName(),
                "parameterName", csrfToken.getParameterName()
        );
    }

    /**
     * Obtiene los datos del usuario autenticado.
     */
    @GetMapping("/me")
    public Map<String, String> me(Authentication authentication) {

        if (authentication == null ||
                !authentication.isAuthenticated()) {

            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED
            );
        }

        return Map.of(
                "username", authentication.getName()
        );
    }
}

/*
PARA EL FRONT :

const API = "https://api.TU-DOMINIO.com";

function leerCookie(nombre) {
  const entrada = document.cookie
    .split("; ")
    .find((cookie) => cookie.startsWith(`${nombre}=`));

  return entrada ? decodeURIComponent(entrada.split("=")[1]) : null;
}

async function iniciarSesion(usuario, contraseña) {
  await fetch(`${API}/auth/csrf`, {
    credentials: "include",
  });

  const csrf = leerCookie("XSRF-TOKEN");

  const respuesta = await fetch(`${API}/login`, {
    method: "POST",
    credentials: "include",
    headers: {
      "Content-Type": "application/x-www-form-urlencoded",
      "X-XSRF-TOKEN": csrf,
    },
    body: new URLSearchParams({
      username: usuario,
      password: contraseña,
    }),
  });

  if (!respuesta.ok) {
    throw new Error("Usuario o contraseña incorrectos");
  }

  // Spring renueva el token al iniciar sesión.
  await fetch(`${API}/auth/csrf`, {
    credentials: "include",
  });
}
 */