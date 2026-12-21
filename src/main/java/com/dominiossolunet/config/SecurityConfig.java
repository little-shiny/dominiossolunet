package com.dominiossolunet.config;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.web.cors.CorsConfigurationSource;
@Configuration
public class SecurityConfig {
 @Bean public PasswordEncoder passwordEncoder(){return new BCryptPasswordEncoder();}
 @Bean public SecurityFilterChain securityFilterChain(HttpSecurity http,CorsConfigurationSource corsConfigurationSource)throws Exception{
  var csrfRepository=CookieCsrfTokenRepository.withHttpOnlyFalse();
  csrfRepository.setCookieCustomizer(cookie->cookie.path("/").sameSite("Lax"));
  http.cors(cors->cors.configurationSource(corsConfigurationSource))
   .csrf(csrf->csrf.csrfTokenRepository(csrfRepository).csrfTokenRequestHandler(new SpaCsrfTokenRequestHandler())\n    .ignoringRequestMatchers("/api/renovaciones/confirmar"))
   .authorizeHttpRequests(auth->auth
    .requestMatchers("/auth/csrf","/login","/api/renovaciones/validar","/api/renovaciones/confirmar").permitAll()
    .requestMatchers("/api/renovaciones/admin/**").authenticated()
    .anyRequest().authenticated())
   .formLogin(form->form.loginProcessingUrl("/login")
    .successHandler((req,res,authentication)->res.setStatus(HttpStatus.NO_CONTENT.value()))
    .failureHandler((req,res,exception)->res.sendError(HttpStatus.UNAUTHORIZED.value())).permitAll())
   .logout(logout->logout.logoutUrl("/logout").invalidateHttpSession(true).clearAuthentication(true).deleteCookies("JSESSIONID")
    .logoutSuccessHandler((req,res,authentication)->res.setStatus(HttpStatus.NO_CONTENT.value())))
   .exceptionHandling(errors->errors.authenticationEntryPoint((req,res,exception)->res.sendError(HttpStatus.UNAUTHORIZED.value())));
  return http.build();
 }
}