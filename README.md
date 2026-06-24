# Employee Management System - Security Module

This project implements a core security module for an Employee Management System using Spring Boot, Spring Security, JWT (Access and Refresh Tokens), and JPA.

## 5. Báo cáo tích hợp

### Phân tích sự khác biệt cốt lõi giữa Access Token và Refresh Token

1. **Mục đích:**
   - **Access Token:** Dùng để chứng thực người dùng ở mỗi request gửi lên server, cho phép truy cập ngay vào các API nghiệp vụ.
   - **Refresh Token:** Dùng để xin cấp lại một Access Token mới khi Access Token cũ hết hạn, giúp người dùng không phải đăng nhập lại liên tục, giữ vững phiên làm việc một cách mượt mà.

2. **Vòng đời (Thời gian sống):**
   - **Access Token:** Ngắn hạn (ví dụ: 15 phút). Mục đích là để giảm thiểu rủi ro nếu token này bị lộ, kẻ gian chỉ có thể sử dụng nó trong một thời gian ngắn.
   - **Refresh Token:** Dài hạn (ví dụ: 7 ngày hoặc hơn).

3. **Phương án lưu trữ an toàn phía Client:**
   - **Access Token:** Thường được lưu trên Memory (biến của ứng dụng) hoặc Session Storage.
   - **Refresh Token:** Cần được lưu trữ an toàn hơn để chống XSS và CSRF, phương án tối ưu nhất là lưu trong HttpOnly Secure Cookie.

### Rủi ro khi lộ Token và cách phòng ngự với cơ chế Cờ Revoked

- **Rủi ro lộ Access Token:** Kẻ tấn công có thể giả mạo người dùng gọi các API nghiệp vụ. Do thời gian sống ngắn, rủi ro này được giảm thiểu, nhưng vẫn tồn tại trong khoảng thời gian token còn hiệu lực.
- **Rủi ro lộ Refresh Token:** Kẻ tấn công có thể liên tục lấy Access Token mới và chiếm quyền truy cập dài hạn.
- **Cách thiết kế cơ sở dữ liệu giúp phòng ngự (Sử dụng cờ `revoked`):**
  - Hệ thống lưu trạng thái của token trong bảng `Token` với các cờ `revoked` và `expired`.
  - Dù JWT Access Token chưa hết hạn theo Signature, nhưng khi qua `AuthTokenFilter`, hệ thống kiểm tra trong Database. Nếu cờ `revoked = true` (VD: Người dùng đã chủ động đăng xuất, hoặc admin phát hiện bất thường và thu hồi), request sẽ lập tức bị chặn (401 Unauthorized).
  - Tương tự với Refresh Token, khi được gửi lên `/api/auth/refresh`, nếu cờ `revoked = true`, yêu cầu cấp mới Access Token sẽ bị từ chối, cắt đứt hoàn toàn phiên làm việc của kẻ tấn công.
  - Việc không xóa cứng (hard delete) token giúp hệ thống lưu trữ được Audit Log, hỗ trợ truy vết các hành vi đăng nhập và sử dụng token đáng ngờ sau này.
