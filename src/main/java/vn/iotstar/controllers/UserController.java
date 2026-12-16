package vn.iotstar.controllers;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import vn.iotstar.entity.User;
import vn.iotstar.services.UserService;

import java.util.List;

@RestController
@RequestMapping("/users")
public class UserController {
	private final UserService userService;

	public UserController(UserService userService) { this.userService = userService; }

	@GetMapping("/me")
	public ResponseEntity<User> authenticatedUser(Authentication authentication) {
		User user = (User) authentication.getPrincipal();
		return ResponseEntity.ok(userService.findById(user.getId()));
	}

	@GetMapping({"", "/"})
	public ResponseEntity<List<User>> allUsers() {
		return ResponseEntity.ok(userService.allUsers());
	}
}
