# JWT Spring Boot Demo with Nimbus

Project follows the lecture structure and flow: Spring Boot 3, Spring Security 6, `UserDetails`, signup/login, bearer-token filter, `/users/me`, `/users`, and AJAX login/profile pages. JJWT is replaced by Nimbus JOSE + JWT. Database token management adds refresh rotation and token/session revocation.

## Yêu cầu

- JDK 17+
- MySQL 8+
- Maven Wrapper có sẵn trong project

## Cấu hình môi trường

Tạo database `jwt_nimbus` trong MySQL (hoặc giữ URL mặc định có `createDatabaseIfNotExist=true`). Đặt các biến môi trường trước khi chạy; không commit các giá trị bí mật.

```powershell
$env:DB_USERNAME = "root"
$env:DB_PASSWORD = "<your-mysql-password>"
$keyBytes = New-Object byte[] 32
$rng = [System.Security.Cryptography.RandomNumberGenerator]::Create()
$rng.GetBytes($keyBytes)
$env:JWT_SECRET_BASE64 = [Convert]::ToBase64String($keyBytes)
```

`JWT_SECRET_BASE64` must decode to at least 32 bytes. Generate it once and reuse it between runs if previously issued JWTs should remain valid. The default JDBC URL creates `jwt_nimbus` if the MySQL account has permission. JPA creates or updates `users` and `auth_tokens` at startup.

## Chạy ứng dụng

```powershell
.\mvnw.cmd spring-boot:run
```

Open `http://localhost:8080/`; it redirects to the AJAX login page at `/login`.

## API

### Đăng ký

`POST /auth/signup`

```json
{
  "email": "student@example.com",
  "password": "MyPassword123",
  "fullName": "Nguyen Van A",
  "images": ""
}
```

Mật khẩu tối thiểu 8 ký tự và được lưu dưới dạng BCrypt hash. Tài khoản đăng ký mới luôn có role `USER`.

### Đăng nhập

`POST /auth/login` with the same email/password shape. The response contains `token` (same name used by the lecture), `expiresIn`, `refreshToken`, and `refreshExpiresIn`.

### Tài nguyên cần đăng nhập

- `GET /users/me` - trả hồ sơ tài khoản hiện tại.
- `GET /users` - returns the user list to an authenticated caller.
- Send `Authorization: Bearer <token>`.

### Làm mới access token

`POST /auth/refresh`

```json
{
  "refreshToken": "<refresh-token-nhan-tu-login-hoac-refresh-truoc>"
}
```

Mỗi refresh thu hồi refresh token trước đó, cấp refresh token mới và cấp access token mới. Database chỉ lưu SHA-256 hash của refresh token thô. Token cũ không dùng lại được.

### Thu hồi token/session

- `POST /auth/logout` với access token hợp lệ: thu hồi mọi token của session hiện tại; access token đó bị từ chối ngay ở request sau.
- `POST /auth/logout-all` với access token hợp lệ: thu hồi mọi session đang hoạt động của tài khoản.

## Kiểm thử thủ công bằng Postman

1. Signup with `POST /auth/signup`; duplicate email should return 409.
2. Login with `POST /auth/login`; wrong password should return 401.
3. Call `/users/me` without a token (401), then with the returned Bearer token (200).
4. Call `/users` with an authenticated token.
5. Refresh with the returned refresh token, then try the old refresh token again (401).
6. Logout, then call `/users/me` with the revoked access token (401).
7. Call logout-all to revoke every active session for the account.

## Bảng token

`auth_tokens` stores token type, access `jti`, refresh-token hash, user, session, expiration, revocation time, and the replacement refresh-token id. Raw access and refresh tokens are not stored in the table.

## GitHub

Trước khi push, xác nhận `DB_PASSWORD` và `JWT_SECRET_BASE64` chỉ nằm trong biến môi trường, không nằm trong source hoặc commit. Tạo repository GitHub rỗng rồi chạy:

```powershell
git init
git add .
git commit -m "Build JWT auth with Nimbus and token management"
git branch -M main
git remote add origin https://github.com/<username>/jwt-nimbus-token-api.git
git push -u origin main
```

Mở repository trên GitHub để kiểm tra README và source, sau đó nộp link repository vào bài tập trên UTExLMS.
