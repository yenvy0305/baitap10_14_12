package vn.iotstar.models;

public class LoginResponse {
	private String token;
	private long expiresIn;
	private String refreshToken;
	private long refreshExpiresIn;

	public LoginResponse() { }
	public LoginResponse(String token, long expiresIn, String refreshToken, long refreshExpiresIn) {
		this.token = token;
		this.expiresIn = expiresIn;
		this.refreshToken = refreshToken;
		this.refreshExpiresIn = refreshExpiresIn;
	}
	public String getToken() { return token; }
	public long getExpiresIn() { return expiresIn; }
	public String getRefreshToken() { return refreshToken; }
	public long getRefreshExpiresIn() { return refreshExpiresIn; }
	public void setToken(String token) { this.token = token; }
	public void setExpiresIn(long expiresIn) { this.expiresIn = expiresIn; }
	public void setRefreshToken(String refreshToken) { this.refreshToken = refreshToken; }
	public void setRefreshExpiresIn(long refreshExpiresIn) { this.refreshExpiresIn = refreshExpiresIn; }
}
