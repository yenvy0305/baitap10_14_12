package vn.iotstar.models;

import jakarta.validation.constraints.NotBlank;

public class RefreshTokenModel {
	@NotBlank
	private String refreshToken;
	public String getRefreshToken() { return refreshToken; }
	public void setRefreshToken(String refreshToken) { this.refreshToken = refreshToken; }
}
