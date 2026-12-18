# HƯỚNG DẪN CÀI ĐẶT PETCORE — ĐẦY ĐỦ

> **PetCore** — Hệ thống quản lý cửa hàng thú cưng với AI Chatbot
> Spring Boot 3.1.5 + MySQL 8.x + Gemini AI

---

## MỤC LỤC

1. [Yêu cầu hệ thống](#1-yêu-cầu-hệ-thống)
2. [Cài đặt phần mềm](#2-cài-đặt-phần-mềm)
3. [Chuẩn bị project](#3-chuẩn-bị-project)
4. [Tạo database](#4-tạo-database)
5. [Cấu hình project](#5-cấu-hình-project)
6. [Chạy project](#6-chạy-project)
7. [Đăng nhập lần đầu](#7-đăng-nhập-lần-đầu)
8. [Cấu hình nâng cao](#8-cấu-hình-nâng-cao)
9. [Giải thích code](#9-giải-thích-code)
10. [Lỗi thường gặp](#10-lỗi-thường-gặp)
11. [FAQ](#11-faq)

---

## 1. Yêu cầu hệ thống

| Phần mềm | Phiên bản tối thiểu | Kiểm tra | Link tải |
|-----------|---------------------|----------|----------|
| **JDK** | 19 trở lên | `java -version` | https://adoptium.net/temurin/releases/ |
| **MySQL** | 8.x | `mysql --version` | https://dev.mysql.com/downloads/mysql/ |
| **IDE** | IntelliJ IDEA / VS Code | — | https://www.jetbrains.com/idea/ |

> **Lưu ý:** Không cần cài Maven — project đã có sẵn Maven Wrapper (`mvnw.cmd`).

---

## 2. Cài đặt phần mềm

### 2.1. Cài JDK 19

1. Vào https://adoptium.net/temurin/releases/
2. Chọn **Operating System**: Windows
3. Chọn **Architecture**: x64
4. Chọn **Package Type**: JDK
5. Tải file `.msi` → chạy → Next → Finish
6. Kiểm tra: mở CMD, gõ `java -version` → hiện version 19.x là OK

### 2.2. Cài MySQL 8.x

1. Vào https://dev.mysql.com/downloads/mysql/
2. Tải **MySQL Installer** (Windows)
3. Chạy installer → chọn **Developer Default** hoặc **Custom**
4. During setup:
   - **Port**: giữ mặc định 3306
   - **Root password**: đặt mật khẩu (ghi nhớ!)
   -勾选 **Configure MySQL Server as a Windows Service**
5. Kiểm tra: mở CMD, gõ `mysql -u root -p` → nhập password → hiện `mysql>` là OK

### 2.3. Cài IDE (tùy chọn)

**IntelliJ IDEA** (khuyên dùng):
1. Tải Community Edition miễn phí: https://www.jetbrains.com/idea/download/
2. Cài đặt → chọn **Add "Open Folder as Project"**
3. Mở thư mục project bằng IntelliJ

**VS Code** (nhẹ hơn):
1. Tải: https://code.visualstudio.com/
2. Cài extension **Extension Pack for Java** của Microsoft

---

## 3. Chuẩn bị project

### 3.1. Giải nén file

1. Giải nén file zip bạn nhận được
2. Đảm bảo cấu trúc thư mục như sau:

```
petcore-backend/
├── petcore_db.sql              ← File database (QUAN TRỌNG)
├── pom.xml                     ← Dependencies
├── mvnw.cmd                    ← Maven Wrapper (Windows)
├── mvnw                        ← Maven Wrapper (Mac/Linux)
├── HUONG_DAN_CAI_DAT.md        ← Hướng dẫn này
├── src/
│   └── main/
│       ├── java/com/petcore/   ← Code Java
│       └── resources/
│           ├── application.yml  ← Cấu hình (CHỈNH Ở ĐÂY)
│           └── static/          ← Frontend HTML/CSS/JS
└── uploads/                    ← Thư mục upload ảnh
```

### 3.2. Mở project trong IDE

**IntelliJ IDEA:**
1. File → Open → chọn thư mục `petcore-backend`
2. IntelliJ tự detect Maven → click **Trust Project**
3. Đợi IntelliJ download dependencies (2-5 phút)

**VS Code:**
1. File → Open Folder → chọn thư mục `petcore-backend`
2. VS Code tự detect Java → install extensions nếu có thông báo

---

## 4. Tạo database

### Cách 1: Dùng CMD/Terminal

```bash
# Đăng nhập MySQL
mysql -u root -p

# Nhập password khi được hỏi

# Tạo database
CREATE DATABASE petcore_db CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

# Thoát
EXIT;
```

Sau đó import data:

```bash
# Windows (CMD)
mysql -u root -p petcore_db < petcore_db.sql

# Windows (PowerShell)
Get-Content petcore_db.sql | mysql -u root -p petcore_db

# macOS / Linux
mysql -u root -p petcore_db < petcore_db.sql
```

### Cách 2: Dùng phpMyAdmin (dễ hơn)

1. Mở phpMyAdmin (http://localhost/phpmyadmin hoặc qua XAMPP/WAMP)
2. Click **New** ở sidebar trái
3. Nhập tên database: `petcore_db`
4. Click **Create**
5. Click vào database vừa tạo ở sidebar trái
6. Chọn tab **Import**
7. Chọn file `petcore_db.sql`
8. Click **Go** / **Execute**
9. Đợi import xong (10-30 giây)

### Cách 3: Dùng MySQL Workbench

1. Mở MySQL Workbench
2. Kết nối đến MySQL Server
3. Tạo database mới: `CREATE DATABASE petcore_db;`
4. File → Open SQL Script → chọn `petcore_db.sql`
5. Click Execute (lightning icon)

### Kiểm tra database đã tạo đúng

```bash
mysql -u root -p
USE petcore_db;
SHOW TABLES;
```

Nên thấy khoảng 20+ bảng: `user`, `product`, `category`, `brand`, `cart`, `cart_item`, `orders`, `order_item`, `pet`, `chat_session`, `chat_message`, `knowledge_document`, `document_chunk`, `coupon`, `wishlist`, `notification`, `product_review`, `care_schedule`, `weight_history`, `shipping_partner`, `password_reset_token`.

---

## 5. Cấu hình project

Mở file `src/main/resources/application.yml` và chỉnh các thông tin sau:

### 5.1. Database (BẮT BUỘC)

```yaml
spring:
  datasource:
    url: jdbc:mysql://localhost:3306/petcore_db?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=Asia/Ho_Chi_Minh&characterEncoding=UTF-8
    username: root                    # ← Username MySQL của bạn
    password: your_password_here      # ← Password MySQL của bạn (để trống nếu không có password)
```

**Giải thích:**
- `username`: Username MySQL khi bạn cài đặt (thường là `root`)
- `password`: Password MySQL (nếu không đặt password thì để trống `password:`)
- Các tham số sau `?` giữ nguyên, không cần sửa

### 5.2. Gemini AI API Key (TÙY CHỌN — cho Chatbot)

> Không nhập key này thì mọi thứ vẫn chạy bình thường, chỉ có chatbot không trả lời được.

1. Vào https://aistudio.google.com/apikey
2. Đăng nhập Google
3. Click **Create API Key**
4. Chọn project hoặc tạo project mới
5. Copy API key (bắt đầu bằng `AIzaSy...`)
6. Paste vào `application.yml`:

```yaml
app:
  ai:
    api-key: "AIzaSyBxxxxxxxxxxxxxxxxxxxxxxx"   # ← API key của bạn
```

> **Miễn phí:** Gemini API miễn phí 60 requests/phút — đủ cho demo.

### 5.3. OAuth2 — Google Login (TÙY CHỌN)

> **Lưu ý quan trọng:** File `application.yml` có sẵn credentials OAuth2 — nhưng đây là credentials của project gốc, **KHÔNG dùng được** vì Google/Facebook đang ở chế độ Testing/Development. Bạn PHẢI tạo credentials riêng.

**Khi nào cần làm?**
- Muốn dùng đăng nhập Google/Facebook
- Deploy lên server thật (không phải localhost)

**Bước 1: Tạo Google OAuth2 Credentials**

1. Vào https://console.cloud.google.com/
2. Click **Select a project** → **New Project** → đặt tên (ví dụ: `petcore`) → **Create**
3. Chọn project vừa tạo
4. Vào **APIs & Services** → **Library** → tìm **Google+ API** → **Enable**
5. Vào **APIs & Services** → **OAuth consent screen**
   - Chọn **External** → **Create**
   - App name: tên app (ví dụ: `PetCore`)
   - User support email: email của bạn
   - Developer contact: email của bạn
   - Click **Save and Continue** → **Skip** → **Back to Dashboard**
6. Vào **APIs & Services** → **Credentials** → **Create Credentials** → **OAuth 2.0 Client ID**
   - Application type: **Web application**
   - Name: tên tuỳ
   - **Authorized redirect URIs**: thêm:
     ```
     http://localhost:8080/login/oauth2/code/google
     ```
     Nếu deploy lên server, thêm thêm:
     ```
     https://your-domain.com/login/oauth2/code/google
     ```
7. Click **Create**
8. Copy **Client ID** và **Client Secret**
9. Sửa trong `application.yml`:

```yaml
spring:
  security:
    oauth2:
      client:
        registration:
          google:
            client-id: "YOUR_CLIENT_ID.apps.googleusercontent.com"    # ← Thay
            client-secret: "GOCSPX-xxxxxxxxxxxxxxxx"                  # ← Thay
```

> **Lưu ý:** Google chỉ cho phép redirect URI có dạng `http://localhost:*` khi chạy local. Deploy lên server phải có HTTPS.

### 5.4. OAuth2 — Facebook Login (TÙY CHỌN)

> Credentials Facebook trong `application.yml` cũng **KHÔNG dùng được** — phải tạo riêng.

**Bước 1: Tạo Facebook App**

1. Vào https://developers.facebook.com/
2. Click **My Apps** → **Create App** → chọn **Business** → **Next**
3. Đặt tên app (ví dụ: `PetCore`) → **Create App**
4. Vào app vừa tạo → **Settings** → **Basic**
   - Copy **App ID** (tương đương Client ID)
   - Copy **App Secret** (tương đương Client Secret)
5. Vào menu bên trái → **Facebook Login** → **Settings**
   - **Valid OAuth Redirect URIs**: thêm:
     ```
     http://localhost:8080/login/oauth2/code/facebook
     ```
     Nếu deploy lên server:
     ```
     https://your-domain.com/login/oauth2/code/facebook
     ```
6. Click **Save Changes**
7. Sửa trong `application.yml`:

```yaml
spring:
  security:
    oauth2:
      client:
        registration:
          facebook:
            client-id: "YOUR_APP_ID"              # ← Thay bằng App ID
            client-secret: "YOUR_APP_SECRET"       # ← Thay bằng App Secret
```

> **Lưu ý:** Facebook App ở chế độ Development chỉ admin/test users mới login được. Phải chuyển sang **Live** hoặc thêm email test vào **App Dashboard** → **Roles** → **Tests Users**.

### 5.5. Email — Quên mật khẩu (TÙY CHỌN)

Nếu muốn chức năng "Quên mật khẩu" gửi email:

1. Vào https://myaccount.google.com/apppasswords
2. Tạo **App Password** mới (chọn "Mail" + "Other")
3. Copy password (16 ký tự, dạng `xxxx xxxx xxxx xxxx`)
4. Paste vào `application.yml`:

```yaml
spring:
  mail:
    username: "your_email@gmail.com"         # ← Gmail của bạn
    password: "xxxx xxxx xxxx xxxx"          # ← App Password (không phải password Gmail)
```

> **Lưu ý:** Phải dùng App Password, KHÔNG dùng password Gmail thường.

### 5.6. Tổng hợp file application.yml

> **Tin tốt:** File `application.yml` đã có sẵn giá trị mặc định — chạy ngay được sau khi tạo database. Chỉ cần nhập Gemini API key nếu muốn dùng chatbot.

```yaml
server:
  port: 8080                   # Port chạy server

spring:
  datasource:
    url: jdbc:mysql://localhost:3306/petcore_db?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=Asia/Ho_Chi_Minh&characterEncoding=UTF-8
    username: root              # ← Sửa
    password:                   # ← Sửa (để trống nếu không có password)
    driver-class-name: com.mysql.cj.jdbc.Driver
  jpa:
    hibernate:
      ddl-auto: none            # Không tự sửa schema
    show-sql: false
  thymeleaf:
    prefix: classpath:/templates/
    suffix: .html
    cache: false                # Tắt cache khi development
  mail:
    host: smtp.gmail.com
    port: 587
    username: ""                # ← Tùy chọn
    password: ""                # ← Tùy chọn
    properties:
      mail.smtp.auth: true
      mail.smtp.starttls.enable: true
  security:
    oauth2:
      client:
        registration:
          google:
            client-id: ""       # ← Tùy chọn (xem mục 5.3)
            client-secret: ""   # ← Tùy chọn
            scope: [email, profile]
            redirect-uri: "{baseUrl}/login/oauth2/code/google"
            client-name: Google
          facebook:
            client-id: ""       # ← Tùy chọn (xem mục 5.4)
            client-secret: ""   # ← Tùy chọn
            scope: [email, public_profile]
            redirect-uri: "{baseUrl}/login/oauth2/code/facebook"
            client-name: Facebook

app:
  jwt:
    secret: "PetCoreSecretKey2026VeryLongSecretKeyForJWTTokenSigningMustBe256BitsLongEnough"
    expiration-ms: 86400000            # 24 giờ
    refresh-expiration-ms: 2592000000  # 30 ngày
  ai:
    api-key: ""                        # ← TÙY CHỌN cho chatbot
    api-url: "https://generativelanguage.googleapis.com/v1beta/models/gemini-2.0-flash:generateContent"
    embedding-url: "https://generativelanguage.googleapis.com/v1beta/models/text-embedding-004:embedContent"
    model: "gemini-2.0-flash"
  email:
    from: "noreply@petcore.vn"
  upload:
    dir: "${user.dir}/uploads"
  payment:
    bank-name: "Vietcombank"
    bank-bin: "970436"
    account-number: "9941465348"
    account-holder: "CHAU QUOC TRIEU"
    unpaid-timeout-minutes: 1440       # 24 giờ
```

---

## 6. Chạy project

### Cách 1: Dùng Maven Wrapper (KHUYÊN DÙNG — không cần cài Maven)

**Windows:**
```cmd
cd petcore-backend
mvnw.cmd spring-boot:run
```

**macOS / Linux:**
```bash
cd petcore-backend
./mvnw spring-boot:run
```

### Cách 2: Dùng IntelliJ IDEA

1. Mở project trong IntelliJ
2. Tìm file `PetCoreApplication.java` (trong `src/main/java/com/petcore/`)
3. Click chuột phải → **Run 'PetCoreApplication.main()'**
4. Hoặc click nút **Run** (màu xanh lá) bên cạnh method `main()`

### Cách 3: Dùng VS Code

1. Mở terminal trong VS Code (Ctrl + `)
2. Gõ: `.\mvnw.cmd spring-boot:run`

### Dấu hiệu chạy thành công

```
  .   ____          _            __ _ _
 /\\ / ___'_ __ _ _(_)_ __  __ _ \ \ \ \
...
Tomcat started on port(s): 8080
Started PetCoreApplication in x.xxx seconds
```

> Nếu thấy **Started PetCoreApplication** nghĩa là thành công!

### Dừng server

- CMD/Terminal: nhấn `Ctrl + C`
- IntelliJ: click nút **Stop** (màu đỏ)

---

## 7. Đăng nhập lần đầu

### 7.1. Truy cập trang web

| Trang | URL |
|-------|-----|
| Trang chủ | http://localhost:8080 |
| Đăng nhập | http://localhost:8080/login.html |
| Đăng ký | http://localhost:8080/register.html |
| Cửa hàng | http://localhost:8080/shop.html |
| Chatbot | http://localhost:8080/chatbot.html |
| **Admin** | http://localhost:8080/admin/dashboard |

### 7.2. Tài khoản mặc định

| Quyền | Email | Mật khẩu | Ghi chú |
|-------|-------|-----------|---------|
| **Admin** | admin@petcore.com | admin123 | Quản trị hệ thống |
| **User** | user@petcore.com | user123 | Khách hàng |

> **Quan trọng:** Muốn vào trang Admin (`/admin/dashboard`) PHẢI đăng nhập bằng tài khoản **Admin** (`admin@petcore.com`). Tài khoản User chỉ xem được trang khách hàng.

### 7.3. Đăng ký tài khoản mới

1. Vào http://localhost:8080/register.html
2. Nhập: Họ tên, Email, Mật khẩu, Xác nhận mật khẩu
3. Click **Đăng ký**
4. Hệ thống tự đăng nhập

### 7.4. Đổi tài khoản thành Admin

Nếu muốn tài khoản của bạn có quyền Admin, mở MySQL và chạy:

```sql
USE petcore_db;
UPDATE user SET role = 'ADMIN' WHERE email = 'your_email@gmail.com';
```

Sau đó đăng nhập lại.

---

## 8. Cấu hình nâng cao

### 8.1. Thay đổi port

Sửa `application.yml`:
```yaml
server:
  port: 9090    # Thay đổi port
```

### 8.2. Thay đổi secret key JWT

```yaml
app:
  jwt:
    secret: "DayLaSecretKeyMoiCuaBanPhaiDu256BitsItNhat"   # Ít nhất 32 ký tự
```

### 8.3. Bật SQL log (debug)

```yaml
spring:
  jpa:
    show-sql: true
    properties:
      hibernate:
        format_sql: true
```

### 8.4. Cấu hình cho Production

Tạo file `application-prod.yml` (cùng thư mục với `application.yml`):

```yaml
spring:
  thymeleaf:
    cache: true          # Bật cache
  jpa:
    show-sql: false

logging:
  level:
    root: WARN
    com.petcore: INFO
```

Khi chạy:
```bash
java -jar target/petcore-backend-1.0.0.jar --spring.profiles.active=prod
```

---

## 9. Giải thích code

### 9.1. Cấu trúc thư mục

```
src/main/java/com/petcore/
├── PetCoreApplication.java        ← Entry point (chạy từ đây)
├── config/
│   ├── SecurityConfig.java        ← Cấu hình bảo mật (ai được xem gì)
│   ├── WebConfig.java             ← CORS, static resources
│   └── OAuth2Config.java          ← Cấu hình OAuth2
├── controller/
│   ├── AuthController.java        ← API đăng ký/đăng nhập
│   ├── ProductController.java     ← API sản phẩm
│   ├── CartController.java        ← API giỏ hàng
│   ├── OrderController.java       ← API đơn hàng + thanh toán
│   ├── ChatbotController.java     ← API chatbot AI
│   ├── PetController.java         ← API thú cưng
│   └── AdminController.java       ← API admin (CRUD + stats)
├── service/
│   ├── AuthService.java           ← Xác thực, brute-force protection
│   ├── ProductService.java        ← Tìm kiếm, CRUD sản phẩm
│   ├── OrderService.java          ← Đặt hàng, pessimistic locking
│   ├── ChatbotService.java        ← Chatbot RAG + Gemini AI
│   ├── RAGService.java            ← Xử lý documents, chunking, embedding
│   ├── EmbeddingService.java      ← Gọi Gemini Embedding API
│   └── PaymentService.java        ← VietQR QR code, xác nhận thanh toán
├── entity/
│   ├── User.java                  ← Bảng user
│   ├── Product.java               ← Bảng product
│   ├── Order.java                 ← Bảng orders
│   ├── Cart.java, CartItem.java   ← Bảng giỏ hàng
│   ├── Pet.java                   ← Bảng thú cưng
│   ├── ChatSession.java           ← Bảng phiên chat
│   ├── ChatMessage.java           ← Bảng tin nhắn chat
│   ├── KnowledgeDocument.java     ← Bảng tài liệu tri thức
│   ├── DocumentChunk.java         ← Bảng phân mảnh + embedding vector
│   └── ...                        ← Các entity khác
├── repository/
│   ├── ProductRepository.java     ← Query tìm kiếm sản phẩm (6 filter)
│   ├── OrderRepository.java       ← Query đơn hàng
│   └── ...                        ← Các repository khác
├── security/
│   ├── JwtTokenProvider.java      ← Tạo + validate JWT token
│   ├── JwtAuthenticationFilter.java ← Lấy token từ Header/Cookie
│   └── OAuth2SuccessHandler.java  ← Xử lý sau Google/Facebook login
└── dto/
    ├── request/                   ← DTO cho request body
    └── response/                  ← DTO cho response JSON
```

### 9.2. Database schema (bảng chính)

```
user              ← Tài khoản người dùng
product           ← Sản phẩm
category          ← Danh mục
brand             ← Thương hiệu
product_image     ← Ảnh sản phẩm (1 SP có nhiều ảnh)
cart              ← Giỏ hàng (1 user 1 cart)
cart_item         ← Sản phẩm trong giỏ
orders            ← Đơn hàng
order_item        ← Chi tiết đơn hàng
coupon            ← Mã giảm giá
pet               ← Thú cưng
weight_history    ← Lịch sử cân nặng
care_schedule     ← Lịch chăm sóc (tiêm phòng, tẩy giun)
chat_session      ← Phiên chatbot
chat_message      ← Tin nhắn chat
knowledge_document ← Tài liệu tri thức (RAG)
document_chunk    ← Phân mảnh document + embedding vector
product_review    ← Đánh giá sản phẩm
wishlist          ← Danh sách yêu thích
notification      ← Thông báo
password_reset_token ← Token đặt lại mật khẩu
shipping_partner  ← Đơn vị vận chuyển
```

### 9.3. Flow chính của ứng dụng

```
[Khách hàng]
   │
   ├── Truy cập shop.html → Xem sản phẩm
   │      └── Frontend gọi GET /api/products?keyword=...&categoryId=...
   │           └── ProductRepository.searchActive() query MySQL
   │
   ├── Thêm vào giỏ hàng → POST /api/cart/items
   │      └── CartService.addItem()
   │
   ├── Đặt hàng → POST /api/orders
   │      └── OrderService.placeOrder()
   │           ├── SELECT ... FOR UPDATE (pessimistic locking)
   │           ├── Tạo Order (status=PENDING, paymentStatus=UNPAID)
   │           ├── Trừ tồn kho
   │           └── Trả về QR code thanh toán
   │
   ├── Quét QR → Chuyển khoản ngân hàng
   │      └── Admin xác nhận → PaymentService.confirmPayment()
   │
   ├── Chatbot → POST /api/chat/message
   │      └── ChatbotService.sendMessage()
   │           ├── detectIntent() → phân loại câu hỏi
   │           ├── searchProducts() → tìm SP phù hợp
   │           ├── RAGService.retrieveRelevantChunks() → tìm document liên quan
   │           ├── generateGeminiResponse() → gọi Gemini AI
   │           └── Trả về câu trả lời + sản phẩm gợi ý
   │
   └── Đánh giá sản phẩm → POST /api/products/{id}/reviews
          └── ProductReviewService.create()
```

### 9.4. Các thuật ngữ quan trọng

| Thuật ngữ | Ý nghĩa |
|-----------|---------|
| **JWT** | JSON Web Token — token xác thực, chứa userId + email + role |
| **OAuth2** | Giao thức đăng nhập bên thứ 3 (Google, Facebook) |
| **RAG** | Retrieval-Augmented Generation — tìm document liên quan → đưa cho AI trả lời |
| **Embedding** | Biến text thành vector số (768 chiều) để so sánh độ tương tự |
| **Cosine Similarity** | Đo độ tương tự giữa 2 vector (0 = khác hoàn toàn, 1 = giống hệt) |
| **Pessimistic Locking** | Khoá dữ liệu khi đang giao dịch, tránh 2 người cùng mua 1 SP cuối |
| **Brute-force Protection** | Chống đoán password: sai 5 lần → khóa 15 phút |
| **VietQR** | Mã QR thanh toán ngân hàng Việt Nam |
| **DER** | Daily Energy Requirement — nhu cầu năng lượng hàng ngày của thú cưng |
| **Chunking** | Phân mảnh documents dài thành nhiều đoạn ngắn (500 từ/đoạn) |

---

## 10. Lỗi thường gặp

### Lỗi 1: `Communications link failure`

```
com.mysql.cj.jdbc.exceptions.CommunicationsException: Communications link failure
```

**Nguyên nhân:** MySQL chưa chạy hoặc sai port/password.

**Cách sửa:**
1. Kiểm tra MySQL đang chạy: `mysql -u root -p`
2. Kiểm tra port trong `application.yml` (mặc định 3306)
3. Kiểm tra username/password đúng

### Lỗi 2: `Access denied for user 'root'`

```
java.sql.SQLException: Access denied for user 'root'@'localhost'
```

**Cách sửa:**
- Sai password MySQL → sửa lại password trong `application.yml`
- Hoặc thử: `mysql -u root -p` → nhập password để kiểm tra

### Lỗi 3: `Unknown database 'petcore_db'`

```
java.sql.SQLException: Unknown database 'petcore_db'
```

**Cách sửa:** Chưa tạo database → làm lại Bước 4 (Tạo database)

### Lỗi 4: `Table 'petcore_db.user' doesn't exist`

```
org.springframework.dao.InvalidDataAccessResourceUsageException
```

**Cách sửa:** Chưa import `petcore_db.sql` → import lại

### Lỗi 5: Port 8080 đang bị chiếm

```
Web server failed to start. Port 8080 was already in use.
```

**Cách sửa (Windows):**
```cmd
netstat -ano | findstr :8080
taskkill /PID <PID_number> /F
```

**Hoặc đổi port:**
```yaml
server:
  port: 9090
```

### Lỗi 6: Chatbot không trả lời / Gemini API error

```
Gemini API failed: 403 Forbidden
```

**Cách sửa:**
1. Kiểm tra API key đúng chưa
2. Kiểm tra API key còn credit không (miễn phí 60 req/phút)
3. Chatbot sẽ dùng **fallback** (câu trả lời cứng) nếu API lỗi → vẫn chạy được

### Lỗi 7: `AttributeException: token is expired`

**Cách sửa:**
- Xóa cookie `petcore_token` trong trình duyệt (F12 → Application → Cookies)
- Hoặc dùng tabognito/Incognito
- Hoặc chờ server khởi động lại

### Lỗi 8: OAuth2 redirect error

```
Invalid redirect: does not match registered value
```

**Nguyên nhân:** Redirect URI trong Google/Facebook Console không khớp với URL mà server gửi.

**Cách sửa:**
- Kiểm tra redirect URI trong Console phải **đúng từng ký tự**:
  - Google: `http://localhost:8080/login/oauth2/code/google`
  - Facebook: `http://localhost:8080/login/oauth2/code/facebook`
- Không có dấu `/` cuối URL
- Phải đúng http/https
- Nếu deploy lên server, phải thêm cả URL domain thực vào Console

**Ví dụ deploy lên server `https://petcore.vn`:**
```
https://petcore.vn/login/oauth2/code/google
https://petcore.vn/login/oauth2/code/facebook
```

### Lỗi 9: IDE không detect Java

**IntelliJ:** File → Project Structure → SDK → chọn JDK 19

**VS Code:** Cài extension "Extension Pack for Java" → Reload

### Lỗi 10: `java.lang.OutOfMemoryError`

Tăng bộ nhớ JVM:

```bash
.\mvnw.cmd spring-boot:run -Dspring-boot.run.jvmArguments="-Xmx512m"
```

### Lỗi 11: Không vào được Admin Dashboard (vòng lặp redirect)

```
http://localhost:8080/login.html?redirect=/admin/dashboard
```

**Nguyên nhân:** Đăng nhập bằng tài khoản User (CUSTOMER) → không có quyền ADMIN.

**Cách sửa:**
1. Đăng nhập bằng tài khoản **Admin**: `admin@petcore.com` / `admin123`
2. Hoặc xóa cookies (F12 → Application → Cookies → xóa `petcore_token`)
3. Hoặc dùng Incognito (Ctrl+Shift+N) → đăng nhập lại

---

## 11. FAQ

### Q1: Project có thể chạy trên Linux/macOS không?

**A:** Được. Project dùng Java — cross-platform. Chỉ cần cài JDK 19 + MySQL trên macOS/Linux.

### Q2: Muốn đổi tên cửa hàng từ "PetCore" sang tên khác?

**A:** Tìm và thay thế "PetCore" trong các file HTML:
- `src/main/resources/static/index.html`
- `src/main/resources/static/shop.html`
- Tất cả file `.html` trong `src/main/resources/static/`

### Q3: Muốn thêm sản phẩm mới?

**A:** Cách 1: Vào admin dashboard → Products → Add new

Cách 2: SQL trực tiếp:
```sql
INSERT INTO product (name, description, price, stock_quantity, category_id, brand_id, status)
VALUES ('Tên SP', 'Mô tả', 150000, 50, 1, 1, 'ACTIVE');
```

### Q4: Muốn chạy trên port khác 8080?

**A:** Sửa `application.yml`:
```yaml
server:
  port: 9090
```

### Q5: Chatbot dùng model nào?

**A:** Dùng **Gemini 2.0 Flash** của Google. Miễn phí 60 requests/phút. Nếu API lỗi → dùng fallback (câu trả lời cứng cho dinh dưỡng, lịch tiêm, bệnh thường gặp).

### Q6: Thanh toán QR hoạt động thế nào?

**A:** Dùng VietQR (img.vietqr.io) tạo mã QR chuyển khoản ngân hàng. Hệ thống tự polling mỗi 5 giây kiểm tra thanh toán. Admin xác nhận trong trang quản trị.

### Q7: Muốn deploy lên server thực?

**A:**
1. Build jar: `.\mvnw.cmd package -DskipTests`
2. File jar: `target/petcore-backend-1.0.0.jar`
3. Upload lên server
4. Chạy: `java -jar petcore-backend-1.0.0.jar`
5. Cần cài JDK 19 + MySQL trên server

### Q8: Muốn thêm cổng thanh toán khác (VNPAY, Momo)?

**A:** Thêm class `VNPayService`, `MomoService` trong package `service/`. Tích hợp trong `OrderController`.

### Q9: Code này có thể dùng cho đồ án tốt nghiệp?

**A:** Được. Project đầy đủ tính năng: xác thực, phân quyền, CRUD, thanh toán, AI chatbot, RAG, thống kê, xuất file.

### Q10: Muốn thêm tính năng mới?

**A:** Tuân theo nguyên tắc:
1. Tạo **Entity** (bảng DB)
2. Tạo **Repository** (query)
3. Tạo **Service** (nghiệp vụ)
4. Tạo **Controller** (API endpoint)
5. Tạo **Frontend** (HTML + JS gọi API)

### Q11: OAuth2 Google/Facebook không login được?

**A:** Nguyên nhân phổ biến:
- **Google:** Consent screen ở chế độ Testing → phải thêm email test hoặc publish app
- **Facebook:** App ở chế độ Development → phải chuyển sang Live hoặc thêm test users
- **Redirect URI sai:** Phải khớp đúng 100% với URL trong Console (có/không dấu `/` cuối)
- **Chưa tạo credentials riêng:** Credentials trong `application.yml` là của project gốc, không dùng được

### Q12: Muốn tắt OAuth2 (chỉ dùng email/password)?

**A:** Xóa hoặc comment phần OAuth2 trong `application.yml`:
```yaml
  security:
    oauth2:
      client:
        registration: {}
```

---

## Hỗ trợ

- Email: [email của bạn]
- SĐT: [số điện thoại của bạn]

---

> **PetCore** — Built with Spring Boot 3.1.5, Gemini AI, and ❤️
