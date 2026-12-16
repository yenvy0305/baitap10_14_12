package vn.iotstar.controllers;

import com.nimbusds.jose.JOSEException;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import vn.iotstar.entity.User;
import vn.iotstar.models.LoginResponse;
import vn.iotstar.models.LoginUserModel;
import vn.iotstar.models.RefreshTokenModel;
import vn.iotstar.models.RegisterUserModel;
import vn.iotstar.services.AuthenticationService;

import java.util.Map;

@RestController
@RequestMapping("/auth")
public class AuthenticationController {
	private final AuthenticationService authenticationService;

	public AuthenticationController(AuthenticationService authenticationService) {
		this.authenticationService = authenticationService;
	}

	@PostMapping("/signup")
	@ResponseStatus(HttpStatus.CREATED)
	public User signup(@Valid @RequestBody RegisterUserModel request) {
		return authenticationService.signup(request);
	}

	@PostMapping("/login")
	public LoginResponse authenticate(@Valid @RequestBody LoginUserModel request) throws JOSEException {
		return authenticationService.authenticate(request);
	}

	@PostMapping("/refresh")
	public LoginResponse refresh(@Valid @RequestBody RefreshTokenModel request) throws JOSEException {
		return authenticationService.refresh(request.getRefreshToken());
	}

	@PostMapping("/logout")
	public Map<String, String> logout(Authentication authentication) {
		if (authentication == null || authentication.getDetails() == null) {
			throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Authentication is required");
		}
		authenticationService.revokeSession(authentication.getDetails().toString());
		return Map.of("message", "Session revoked");
	}

	@PostMapping("/logout-all")
	public Map<String, String> logoutAll(Authentication authentication) {
		if (authentication == null || !(authentication.getPrincipal() instanceof User user)) {
			throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Authentication is required");
		}
		authenticationService.revokeAll(user.getId());
		return Map.of("message", "All sessions revoked");
	}
}
