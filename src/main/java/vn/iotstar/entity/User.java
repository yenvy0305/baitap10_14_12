package vn.iotstar.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import com.fasterxml.jackson.annotation.JsonIgnore;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collection;
import java.util.Date;
import java.util.List;

@Entity
@Table(name = "users")
public class User implements UserDetails {
	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(nullable = false, columnDefinition = "nvarchar(50)")
	private String fullName;

	@Column(unique = true, length = 190, nullable = false)
	private String email;

	@Column(columnDefinition = "nvarchar(500)", nullable = false)
	private String images = "";

	@Column(name = "password_hash", nullable = false)
	private String password;

	@Column(nullable = false, length = 20)
	private String role = "USER";

	@CreationTimestamp
	@Column(updatable = false, name = "created_at")
	private Date createdAt;

	@UpdateTimestamp
	@Column(name = "updated_at")
	private Date updatedAt;

	protected User() {
	}

	public User(String fullName, String email, String images, String password) {
		this.fullName = fullName;
		this.email = email;
		this.images = images == null ? "" : images;
		this.password = password;
	}

	@Override
	public Collection<? extends GrantedAuthority> getAuthorities() {
		return List.of(new SimpleGrantedAuthority("ROLE_" + role));
	}

	@JsonIgnore
	@Override public String getPassword() { return password; }
	@Override public String getUsername() { return email; }
	@Override public boolean isAccountNonExpired() { return true; }
	@Override public boolean isAccountNonLocked() { return true; }
	@Override public boolean isCredentialsNonExpired() { return true; }
	@Override public boolean isEnabled() { return true; }

	public Long getId() { return id; }
	public String getFullName() { return fullName; }
	public String getEmail() { return email; }
	public String getImages() { return images; }
	public String getRole() { return role; }
	public Date getCreatedAt() { return createdAt; }
	public Date getUpdatedAt() { return updatedAt; }
	public void setFullName(String fullName) { this.fullName = fullName; }
	public void setEmail(String email) { this.email = email; }
	public void setImages(String images) { this.images = images; }
	public void setPassword(String password) { this.password = password; }
	public void setRole(String role) { this.role = role; }
}
