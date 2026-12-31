package vn.bepnha;

import static vn.bepnha.Rule.*;

import com.nimbusds.jose.jwk.source.ImmutableSecret;
import jakarta.persistence.*;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.math.*;
import java.time.*;
import java.util.*;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.*;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.*;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.http.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.*;
import org.springframework.security.oauth2.core.*;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.stereotype.*;
import org.springframework.web.bind.annotation.*;

@SpringBootApplication
@EnableScheduling
public class Security {
  static final int MIN_PASSWORD_LENGTH = 6;

  public static void main(String[] args) {
    SpringApplication.run(Security.class, args);
  }

  @Bean
  PasswordEncoder passwords() {
    return new BCryptPasswordEncoder(12);
  }

  @Bean
  ApplicationRunner initAdmin(Accounts users, PasswordEncoder encoder) {
    return args -> {
      String pass = System.getenv("ADMIN_PASSWORD");
      String mail = System.getenv().getOrDefault("ADMIN_EMAIL", "admin@bepnha.local").toLowerCase();
      if (pass != null && pass.length() >= MIN_PASSWORD_LENGTH && users.findByEmail(mail).isEmpty())
        users.save(new Account(mail, encoder.encode(pass), "ADMIN"));
    };
  }

  @Bean
  SecretKeySpec secret(@Value("${JWT_SECRET}") String s) {
    if (s.length() < 32) throw new IllegalArgumentException("JWT_SECRET too short");
    return new SecretKeySpec(s.getBytes(java.nio.charset.StandardCharsets.UTF_8), "HmacSHA256");
  }

  @Bean
  JwtEncoder encoder(SecretKeySpec key) {
    return new NimbusJwtEncoder(new ImmutableSecret<>(key));
  }

  @Bean
  JwtDecoder decoder(SecretKeySpec key, JdbcTemplate db) {
    var d = NimbusJwtDecoder.withSecretKey(key).macAlgorithm(MacAlgorithm.HS256).build();
    d.setJwtValidator(
        new DelegatingOAuth2TokenValidator<>(
            JwtValidators.createDefaultWithIssuer("bepnha"),
            new JwtClaimValidator<List<String>>("aud", a -> a != null && a.contains("web")),
            new JwtClaimValidator<String>(
                "jti",
                id ->
                    id != null
                        && db.queryForObject(
                                "select count(*) from revoked_token where jti=?", Long.class, id)
                            == 0)));
    return d;
  }

  @Bean
  SecurityFilterChain filters(HttpSecurity http) throws Exception {
    return http.csrf(c -> c.disable())
        .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
        .authorizeHttpRequests(
            a ->
                a.requestMatchers("/api/v1/auth/register", "/api/v1/auth/login")
                    .permitAll()
                    .requestMatchers("/api/v1/admin/**")
                    .hasAuthority("SCOPE_ADMIN")
                    .requestMatchers("/api/**")
                    .authenticated()
                    .anyRequest()
                    .permitAll())
        .oauth2ResourceServer(o -> o.jwt(j -> {}))
        .build();
  }

  static Jwt token() {
    return (Jwt) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
  }

  static long uid() {
    return Long.parseLong(token().getSubject());
  }

  static boolean admin() {
    return "ADMIN".equals(token().getClaimAsString("scope"));
  }
}

@Entity
class Account {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  Long id;

  String email, passwordHash, role;

  protected Account() {}

  Account(String mail, String hash, String role) {
    email = mail;
    passwordHash = hash;
    this.role = role;
  }
}

interface Accounts extends JpaRepository<Account, Long> {
  Optional<Account> findByEmail(String email);
}

@RestController
@RequestMapping("/api/v1/auth")
class LoginController {
  final Accounts users;
  final PasswordEncoder passwords;
  final JwtEncoder encoder;
  final JdbcTemplate db;

  LoginController(Accounts users, PasswordEncoder passwords, JwtEncoder encoder, JdbcTemplate db) {
    this.users = users;
    this.passwords = passwords;
    this.encoder = encoder;
    this.db = db;
  }

  record Login(
      @Email @NotBlank @Size(max = 254) String email, @NotBlank @Size(max = 128) String password) {}

  Map<String, Object> profile(Account a) {
    return Map.of("id", a.id, "role", a.role);
  }

  @PostMapping("/register")
  @ResponseStatus(HttpStatus.CREATED)
  Object register(@Valid @RequestBody Login l) {
    need(
        l.password().length() >= Security.MIN_PASSWORD_LENGTH
            && l.password().getBytes(java.nio.charset.StandardCharsets.UTF_8).length <= 72,
        "Mật khẩu cần ít nhất " + Security.MIN_PASSWORD_LENGTH + " ký tự, tối đa 72 byte.");
    return profile(
        users.save(
            new Account(
                l.email().toLowerCase(Locale.ROOT), passwords.encode(l.password()), "USER")));
  }

  @PostMapping("/login")
  Object login(@Valid @RequestBody Login l) {
    Account a = users.findByEmail(l.email().toLowerCase(Locale.ROOT)).orElse(null);
    if (a == null || !passwords.matches(l.password(), a.passwordHash))
      throw new Rule(401, "LOGIN", "Email hoặc mật khẩu không đúng.");
    Instant now = Instant.now(), end = now.plusSeconds(900);
    var claims =
        JwtClaimsSet.builder()
            .issuer("bepnha")
            .subject("" + a.id)
            .audience(List.of("web"))
            .issuedAt(now)
            .expiresAt(end)
            .id(UUID.randomUUID().toString())
            .claim("scope", a.role)
            .build();
    String token =
        encoder
            .encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims))
            .getTokenValue();
    return Map.of("accessToken", token, "expiresAt", end, "profile", profile(a));
  }

  @PostMapping("/logout")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  void logout() {
    var t = Security.token();
    db.update(
        "insert into revoked_token(jti,expires_at) values (?,?)",
        t.getId(),
        java.sql.Timestamp.from(t.getExpiresAt()));
    db.update("delete from revoked_token where expires_at<utc_timestamp()-interval 2 minute");
  }
}
