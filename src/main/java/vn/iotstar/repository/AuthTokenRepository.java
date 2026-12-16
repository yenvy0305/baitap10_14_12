package vn.iotstar.repository;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import vn.iotstar.entity.AuthToken;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface AuthTokenRepository extends JpaRepository<AuthToken, Long> {
	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select token from AuthToken token where token.tokenHash = :hash and token.tokenType = :type")
	Optional<AuthToken> findTokenForUpdate(@Param("hash") String hash, @Param("type") AuthToken.Type type);

	Optional<AuthToken> findByJtiAndTokenTypeAndRevokedAtIsNullAndExpiresAtAfter(
			String jti, AuthToken.Type tokenType, Instant now);
	List<AuthToken> findAllBySessionIdAndRevokedAtIsNull(UUID sessionId);
	List<AuthToken> findAllByUser_IdAndRevokedAtIsNull(Long userId);
}
