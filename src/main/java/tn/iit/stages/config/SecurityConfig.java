package tn.iit.stages.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.security.web.csrf.CsrfTokenRequestAttributeHandler;

/**
 * Securite "stateful" : session HTTP + formulaire de connexion. Les comptes
 * viennent de la base (CustomUserDetailsService) et les mots de passe sont
 * encodes en BCrypt.
 */
@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/", "/login", "/register", "/error",
                                "/css/**", "/js/**", "/images/**", "/favicon.ico").permitAll()
                        // Indicateurs par role : accessibles au role concerne ; le
                        // controleur verifie en plus le perimetre (aucune fuite).
                        .requestMatchers("/api/statistiques/enseignant")
                        .hasAnyRole("ADMIN", "ENSEIGNANT")
                        .requestMatchers("/api/statistiques/etudiant")
                        .hasAnyRole("ADMIN", "ETUDIANT")
                        .requestMatchers("/api/**", "/admin/**", "/csr/**").hasRole("ADMIN")
                        .requestMatchers("/etudiants", "/etudiants/new",
                                "/etudiants/*/edit", "/etudiants/*/delete").hasRole("ADMIN")
                        .requestMatchers("/etudiants/*/avancement", "/etudiants/*/livrables")
                        .hasAnyRole("ADMIN", "ETUDIANT")
                        .requestMatchers("/etudiants/*").hasAnyRole("ADMIN", "ETUDIANT")
                        .requestMatchers("/enseignants/**", "/entreprises/**").hasRole("ADMIN")
                        .requestMatchers("/stages/new", "/stages/*/edit", "/stages/*/delete")
                        .hasRole("ADMIN")
                        .requestMatchers("/stages/**").hasAnyRole("ADMIN", "ENSEIGNANT")
                        .requestMatchers("/enseignant/**").hasAnyRole("ADMIN", "ENSEIGNANT")
                        .requestMatchers("/etudiant/**").hasAnyRole("ADMIN", "ETUDIANT")
                        .anyRequest().authenticated())
                .formLogin(form -> form
                        .loginPage("/login")
                        .successHandler(successHandler())
                        .permitAll())
                .logout(logout -> logout
                        .logoutUrl("/logout")
                        .logoutSuccessUrl("/login?logout")
                        .permitAll())
                // Jeton CSRF dans un cookie lisible par la page CSR (fetch).
                // Le handler "plain" rend la valeur du cookie utilisable telle
                // quelle dans l'en-tete X-XSRF-TOKEN.
                .csrf(csrf -> csrf
                        .csrfTokenRepository(CookieCsrfTokenRepository.withHttpOnlyFalse())
                        .csrfTokenRequestHandler(new CsrfTokenRequestAttributeHandler()));
        return http.build();
    }

    @Bean
    public AuthenticationSuccessHandler successHandler() {
        return (request, response, authentication) -> {
            boolean admin = aLeRole(authentication, "ROLE_ADMIN");
            boolean enseignant = aLeRole(authentication, "ROLE_ENSEIGNANT");
            String cible = admin ? "/admin" : enseignant ? "/enseignant/espace" : "/etudiant/espace";
            response.sendRedirect(request.getContextPath() + cible);
        };
    }

    private boolean aLeRole(org.springframework.security.core.Authentication authentication,
                            String role) {
        return authentication.getAuthorities().stream()
                .anyMatch(a -> role.equals(a.getAuthority()));
    }
}
