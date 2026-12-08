http://localhost:8080

# chạy dự án 
```
.\mvnw.cmd spring-boot:run
```

.\mvnw.cmd test

Để bật đăng nhập Google, tạo OAuth 2.0 Client ID loại Web trong Google Cloud Console,
thêm URI chuyển hướng `http://localhost:8080/login/oauth2/code/google`, rồi cấu hình:

```properties
GOOGLE_LOGIN_ENABLED=true
GOOGLE_CLIENT_ID=<client-id>
GOOGLE_CLIENT_SECRET=<client-secret>
```

Chỉ tài khoản có email Google đã xác minh và trùng email trong bảng `Users` mới đăng nhập được.
Ứng dụng không tự tạo tài khoản; vai trò và trạng thái khóa được lấy từ DB.


