package sk.upjs.edo.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import sk.upjs.edo.Factory;
import sk.upjs.edo.exceptions.NotFoundException;
import sk.upjs.edo.users.UserAuthenticationService;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Bean
    PasswordEncoder passwordEncoder() {
        return Factory.INSTANCE.getPasswordEncoder();
    }

    @Bean
    UserDetailsService userDetailsService() {
        var userDao = Factory.INSTANCE.getUserDao();
        return email -> {
            try {
                var credentials = userDao.findCredentialsByEmail(UserAuthenticationService.normalizeEmail(email));
                return org.springframework.security.core.userdetails.User
                        .withUsername(credentials.email())
                        .password(credentials.passwordHash())
                        .disabled(!credentials.active() || credentials.groupAccount())
                        .authorities("ROLE_USER")
                        .build();
            } catch (NotFoundException e) {
                throw new UsernameNotFoundException("User not found", e);
            }
        };
    }

    @Bean
    AuthenticationProvider authenticationProvider(UserDetailsService userDetailsService,
                                                  PasswordEncoder passwordEncoder) {
        var provider = new DaoAuthenticationProvider(userDetailsService);
        provider.setPasswordEncoder(passwordEncoder);
        return provider;
    }

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http,
                                            AuthenticationProvider authenticationProvider) throws Exception {
        http.csrf(csrf -> csrf.disable())
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authenticationProvider(authenticationProvider)
                .authorizeHttpRequests(authorize -> authorize
                        .requestMatchers(HttpMethod.POST, "/users/register", "/users/create").permitAll()
                        .anyRequest().authenticated())
                .httpBasic(basic -> basic.realmName("Edo"));
        return http.build();
    }
}