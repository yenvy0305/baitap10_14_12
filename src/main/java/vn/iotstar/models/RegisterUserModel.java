package vn.iotstar.models;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class RegisterUserModel {
	@NotBlank @Email @Size(max = 100)
	private String email;
	@NotBlank @Size(min = 8, max = 72)
	private String password;
	@NotBlank @Size(max = 50)
	private String fullName;
	private String images = "";

	public String getEmail() { return email; }
	public String getPassword() { return password; }
	public String getFullName() { return fullName; }
	public String getImages() { return images; }
	public void setEmail(String email) { this.email = email; }
	public void setPassword(String password) { this.password = password; }
	public void setFullName(String fullName) { this.fullName = fullName; }
	public void setImages(String images) { this.images = images; }
}
