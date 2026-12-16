package vn.iotstar.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "auth_tokens", indexes = {
	@Index(name = "idx_auth_tokens_session", columnList = "session_id"),
	@Index(name = "idx_auth_tokens_user", columnList = "user_id")
})
public class AuthToken {
	public enum Type { ACCESS, REFRESH }

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "user_id", nullable = false)
	private User user;

	@Column(name = "session_id", nullable = false, length = 36)
	private UUID sessionId;

	@Enumerated(EnumType.STRING)
	@Column(name = "token_type", nullable = false, length = 10)
	private Type tokenType;

	@Column(name = "jti", unique = true, length = 36)
	private String jti;

	@Column(name = "token_hash", unique = true, length = 64)
	private String tokenHash;

	@Column(name = "expires_at", nullable = false)
	private Instant expiresAt;

	@Column(name = "revoked_at")
	private Instant revokedAt;

	@Column(name = "replaced_by_id")
	private Long replacedById;

	@Column(name = "created_at", nullable = false, updatable = false)
	private Instant createdAt = Instant.now();

	protected AuthToken() {
	}

	private AuthToken(User user, UUID sessionId, Type type, String jti, String hash, Instant expiresAt) {
		this.user = user;
		this.sessionId = sessionId;
		this.tokenType = type;
		this.jti = jti;
		this.tokenHash = hash;
		this.expiresAt = expiresAt;
	}

	public static AuthToken access(User user, UUID sessionId, String jti, Instant expiry) {
		return new AuthToken(user, sessionId, Type.ACCESS, jti, null, expiry);
	}

	public static AuthToken refresh(User user, UUID sessionId, String hash, Instant expiry) {
		return new AuthToken(user, sessionId, Type.REFRESH, null, hash, expiry);
	}

	public void revoke(Instant at) { revokedAt = at; }
	public void setReplacedById(Long id) { replacedById = id; }
	public Long getId() { return id; }
	public User getUser() { return user; }
	public UUID getSessionId() { return sessionId; }
	public Type getTokenType() { return tokenType; }
	public String getJti() { return jti; }
	public String getTokenHash() { return tokenHash; }
	public Instant getExpiresAt() { return expiresAt; }
	public Instant getRevokedAt() { return revokedAt; }
}
