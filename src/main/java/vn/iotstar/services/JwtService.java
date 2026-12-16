package vn.iotstar.services;

import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.JOSEObjectType;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.MACSigner;
import com.nimbusds.jose.crypto.MACVerifier;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Service;
import vn.iotstar.entity.User;

import java.text.ParseException;
import java.time.Instant;
import java.util.Base64;
import java.util.Date;
import java.util.UUID;
import java.util.function.Function;

@Service
public class JwtService {
	private final byte[] secretKey;
	private final long jwtExpiration;
	private final String issuer;

	public JwtService(@Value("${security.jwt.secret-key}") String secretKey,
			@Value("${security.jwt.expiration-time}") long jwtExpiration,
			@Value("${security.jwt.issuer}") String issuer) {
		if (secretKey == null || secretKey.isBlank()) {
			throw new IllegalStateException("Set JWT_SECRET_BASE64 before starting the application");
		}
		try {
			this.secretKey = Base64.getDecoder().decode(secretKey);
		} catch (IllegalArgumentException ex) {
			throw new IllegalStateException("JWT_SECRET_BASE64 must be valid Base64", ex);
		}
		if (this.secretKey.length < 32) throw new IllegalStateException("JWT secret must contain at least 32 bytes");
		this.jwtExpiration = jwtExpiration;
		this.issuer = issuer;
	}

	public String extractUsername(String token) { return extractClaim(token, JWTClaimsSet::getSubject); }

	public <T> T extractClaim(String token, Function<JWTClaimsSet, T> resolver) {
		return resolver.apply(extractAllClaims(token));
	}

	public String generateToken(UserDetails userDetails) throws JOSEException {
		if (!(userDetails instanceof User user)) throw new IllegalArgumentException("Expected User principal");
		return generateToken(user, UUID.randomUUID().toString());
	}

	public String generateToken(User user, String sessionId) throws JOSEException {
		Instant now = Instant.now();
		JWTClaimsSet claims = new JWTClaimsSet.Builder()
				.issuer(issuer)
				.subject(user.getUsername())
				.issueTime(Date.from(now))
				.expirationTime(Date.from(now.plusMillis(jwtExpiration)))
				.jwtID(UUID.randomUUID().toString())
				.claim("sid", sessionId)
				.claim("role", user.getRole())
				.build();
		SignedJWT signedJWT = new SignedJWT(
				new JWSHeader.Builder(JWSAlgorithm.HS256).type(JOSEObjectType.JWT).build(), claims);
		signedJWT.sign(new MACSigner(secretKey));
		return signedJWT.serialize();
	}

	public boolean isTokenValid(String token, UserDetails userDetails) {
		try {
			JWTClaimsSet claims = extractAllClaims(token);
			return userDetails.getUsername().equals(claims.getSubject())
					&& claims.getExpirationTime().after(new Date());
		} catch (RuntimeException ex) {
			return false;
		}
	}

	public long getExpirationTime() { return jwtExpiration; }
	public String getIssuer() { return issuer; }

	public SignedJWT parseAndVerify(String token) throws ParseException, JOSEException {
		SignedJWT jwt = SignedJWT.parse(token);
		if (!JOSEObjectType.JWT.equals(jwt.getHeader().getType())
				|| !JWSAlgorithm.HS256.equals(jwt.getHeader().getAlgorithm())
				|| !jwt.verify(new MACVerifier(secretKey))) {
			throw new IllegalArgumentException("JWT signature or algorithm is invalid");
		}
		JWTClaimsSet claims = jwt.getJWTClaimsSet();
		if (!issuer.equals(claims.getIssuer()) || claims.getExpirationTime() == null
				|| !claims.getExpirationTime().after(new Date())
				|| claims.getJWTID() == null || claims.getSubject() == null
				|| claims.getStringClaim("sid") == null) {
			throw new IllegalArgumentException("JWT claims are invalid or expired");
		}
		return jwt;
	}

	private JWTClaimsSet extractAllClaims(String token) {
		try {
			return parseAndVerify(token).getJWTClaimsSet();
		} catch (ParseException | JOSEException ex) {
			throw new IllegalArgumentException("Invalid JWT", ex);
		}
	}
}
