package vn.iotstar.filter;

import com.nimbusds.jose.JOSEException;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import vn.iotstar.entity.AuthToken;
import vn.iotstar.repository.AuthTokenRepository;
import vn.iotstar.services.JwtService;

import java.io.IOException;
import java.text.ParseException;
import java.time.Instant;

@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {
	private final JwtService jwtService;
	private final UserDetailsService userDetailsService;
	private final AuthTokenRepository tokenRepository;

	public JwtAuthenticationFilter(JwtService jwtService, UserDetailsService userDetailsService,
			AuthTokenRepository tokenRepository) {
		this.jwtService = jwtService;
		this.userDetailsService = userDetailsService;
		this.tokenRepository = tokenRepository;
	}

	@Override
	protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
			FilterChain filterChain) throws ServletException, IOException {
		String authorizationHeader = request.getHeader("Authorization");
		if (authorizationHeader != null && authorizationHeader.startsWith("Bearer ")
				&& SecurityContextHolder.getContext().getAuthentication() == null) {
			try {
				String jwt = authorizationHeader.substring(7);
				SignedJWT signedJWT = jwtService.parseAndVerify(jwt);
				JWTClaimsSet claims = signedJWT.getJWTClaimsSet();
				String email = claims.getSubject();
				String jti = claims.getJWTID();
				String sessionId = claims.getStringClaim("sid");
				boolean active = tokenRepository.findByJtiAndTokenTypeAndRevokedAtIsNullAndExpiresAtAfter(
						jti, AuthToken.Type.ACCESS, Instant.now()).isPresent();
				if (!active) {
					writeUnauthorized(response);
					return;
				}
				UserDetails userDetails = userDetailsService.loadUserByUsername(email);
				if (!jwtService.isTokenValid(jwt, userDetails)) {
					writeUnauthorized(response);
					return;
				}
				var authentication = new UsernamePasswordAuthenticationToken(
						userDetails, null, userDetails.getAuthorities());
				authentication.setDetails(sessionId);
				SecurityContextHolder.getContext().setAuthentication(authentication);
			} catch (ParseException | JOSEException | IllegalArgumentException | AuthenticationException ex) {
				SecurityContextHolder.clearContext();
				writeUnauthorized(response);
				return;
			}
		}
		filterChain.doFilter(request, response);
	}

	private void writeUnauthorized(HttpServletResponse response) throws IOException {
		response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
		response.setContentType("application/json");
		response.setCharacterEncoding("UTF-8");
		response.getWriter().write("{\"status\":401,\"error\":\"Unauthorized\",\"message\":\"JWT is invalid, expired, or revoked\"}");
	}
}
