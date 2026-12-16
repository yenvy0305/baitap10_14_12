package vn.iotstar.services;

import com.nimbusds.jose.JOSEException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import vn.iotstar.entity.AuthToken;
import vn.iotstar.entity.User;
import vn.iotstar.models.LoginResponse;
import vn.iotstar.models.LoginUserModel;
import vn.iotstar.models.RegisterUserModel;
import vn.iotstar.repository.AuthTokenRepository;
import vn.iotstar.repository.UserRepository;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import java.util.List;
import java.util.UUID;

@Service
public class AuthenticationService {
	private final UserRepository userRepository;
	private final AuthTokenRepository tokenRepository;
	private final PasswordEncoder passwordEncoder;
	private final AuthenticationManager authenticationManager;
	private final JwtService jwtService;
	private final long refreshDays;
	private final SecureRandom random = new SecureRandom();

	public AuthenticationService(UserRepository userRepository, AuthTokenRepository tokenRepository,
			PasswordEncoder passwordEncoder, AuthenticationManager authenticationManager,
			JwtService jwtService, @Value("${security.jwt.refresh-days}") long refreshDays) {
		this.userRepository = userRepository;
		this.tokenRepository = tokenRepository;
		this.passwordEncoder = passwordEncoder;
		this.authenticationManager = authenticationManager;
		this.jwtService = jwtService;
		this.refreshDays = refreshDays;
	}

	@Transactional
	public User signup(RegisterUserModel input) {
		String email = input.getEmail().trim().toLowerCase();
		if (userRepository.existsByEmail(email)) {
			throw new ResponseStatusException(HttpStatus.CONFLICT, "Email is already registered");
		}
		return userRepository.save(new User(input.getFullName(), email, input.getImages(),
				passwordEncoder.encode(input.getPassword())));
	}

	@Transactional
	public LoginResponse authenticate(LoginUserModel input) throws JOSEException {
		Authentication authentication = authenticationManager.authenticate(
				new UsernamePasswordAuthenticationToken(input.getEmail().trim().toLowerCase(), input.getPassword()));
		User user = (User) authentication.getPrincipal();
		return createTokens(user, UUID.randomUUID(), null);
	}

	@Transactional
	public LoginResponse refresh(String rawRefreshToken) throws JOSEException {
		AuthToken oldRefresh = tokenRepository.findTokenForUpdate(hash(rawRefreshToken), AuthToken.Type.REFRESH)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Refresh token is invalid"));
		Instant now = Instant.now();
		if (oldRefresh.getRevokedAt() != null || !oldRefresh.getExpiresAt().isAfter(now)) {
			throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Refresh token is expired or revoked");
		}
		oldRefresh.revoke(now);
		tokenRepository.save(oldRefresh);
		return createTokens(oldRefresh.getUser(), oldRefresh.getSessionId(), oldRefresh);
	}

	@Transactional
	public void revokeSession(String sessionId) {
		if (sessionId == null) return;
		try {
			revoke(tokenRepository.findAllBySessionIdAndRevokedAtIsNull(UUID.fromString(sessionId)));
		} catch (IllegalArgumentException ignored) {
			throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Session is invalid");
		}
	}

	@Transactional
	public void revokeAll(Long userId) {
		revoke(tokenRepository.findAllByUser_IdAndRevokedAtIsNull(userId));
	}

	private LoginResponse createTokens(User user, UUID sessionId, AuthToken oldRefresh) throws JOSEException {
		Instant now = Instant.now();
		Instant accessExpires = now.plusMillis(jwtService.getExpirationTime());
		String access = jwtService.generateToken(user, sessionId.toString());
		String jti = jwtService.extractClaim(access, claims -> claims.getJWTID());
		String refresh = newRefreshToken();
		Instant refreshExpires = now.plus(Duration.ofDays(refreshDays));

		tokenRepository.save(AuthToken.access(user, sessionId, jti, accessExpires));
		AuthToken newRefresh = tokenRepository.save(
				AuthToken.refresh(user, sessionId, hash(refresh), refreshExpires));
		if (oldRefresh != null) {
			oldRefresh.setReplacedById(newRefresh.getId());
			tokenRepository.save(oldRefresh);
		}
		return new LoginResponse(access, jwtService.getExpirationTime(), refresh,
				Duration.between(now, refreshExpires).toSeconds());
	}

	private String newRefreshToken() {
		byte[] bytes = new byte[32];
		random.nextBytes(bytes);
		return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
	}

	private String hash(String value) {
		try {
			return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
					.digest(value.getBytes(StandardCharsets.UTF_8)));
		} catch (NoSuchAlgorithmException ex) {
			throw new IllegalStateException("SHA-256 is unavailable", ex);
		}
	}

	private void revoke(List<AuthToken> tokens) {
		Instant now = Instant.now();
		tokens.forEach(token -> token.revoke(now));
		tokenRepository.saveAll(tokens);
	}
}
