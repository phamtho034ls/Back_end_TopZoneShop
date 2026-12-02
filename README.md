# TopZone Shop - Backend

Spring Boot 3.5 / Java 21 / MySQL 8 / Flyway. Public catalog, guest checkout, admin API (JWT).

## Chạy dev

```bash
docker compose -f compose.dev.yml up -d          # MySQL tại localhost:3307
SPRING_PROFILES_ACTIVE=dev ./mvnw spring-boot:run
./mvnw verify                                    # test (cần Docker nếu test dùng container)
```

Profile `dev` nạp dữ liệu mẫu (`db/dev-seed`), bật Swagger UI (`/swagger-ui.html`), admin mặc định `admin@local.test` / `admin12345`.
Prod không có seed.

## Biến môi trường

| Biến | Bắt buộc | Ghi chú |
|---|---|---|
| `DB_URL` | có | vd `jdbc:mysql://mysql:3306/topzone` |
| `DB_USERNAME` / `DB_PASSWORD` | có | |
| `JWT_SECRET` | có | tối thiểu 32 byte, `openssl rand -base64 48` |
| `JWT_TTL` | không | mặc định `PT1H`. Không để dòng `JWT_TTL=` rỗng trong file env; hãy xóa hoặc comment |
| `CORS_ALLOWED_ORIGINS` | có | origin của frontend, phân cách bằng dấu phẩy |
| `ADMIN_EMAIL` / `ADMIN_PASSWORD` | có ở prod | mật khẩu tối thiểu 10 ký tự, nếu không app không khởi động. Chỉ dùng ở **lần khởi động đầu tiên**: admin chỉ được tạo khi email chưa có tài khoản, đổi `ADMIN_PASSWORD` về sau không có tác dụng |
| `ADMIN_RESET_PASSWORD` | không | mặc định `false`. `true` thì mỗi lần khởi động ghi đè mật khẩu của admin `ADMIN_EMAIL` bằng `ADMIN_PASSWORD` |

Compose prod còn dùng `DOMAIN` và `MYSQL_ROOT_PASSWORD` (xem `deploy/.env.example`). Các secret trong file mẫu để trống có chủ ý: compose từ chối khởi động cho tới khi điền đủ (`openssl rand -base64 48`).

### Đổi mật khẩu admin

1. Đặt `ADMIN_PASSWORD=<mật khẩu mới>` và `ADMIN_RESET_PASSWORD=true` trong `deploy/.env`.
2. `docker compose -f deploy/compose.prod.yml --env-file deploy/.env up -d backend` (log có dòng `ADMIN_RESET_PASSWORD: admin password overwritten`).
3. **Xóa `ADMIN_RESET_PASSWORD` (hoặc đặt `false`) rồi khởi động lại**, nếu không mỗi lần restart sẽ ghi đè mật khẩu.

JWT đã cấp không bị thu hồi: sau khi đổi mật khẩu, khóa (`enabled=false`) hoặc hạ quyền một tài khoản, token cũ vẫn dùng được tới hết hạn (`JWT_TTL`, mặc định 1 giờ). Cần cắt ngay thì đổi `JWT_SECRET` (mọi phiên đăng nhập đều mất).

## Deploy (Docker + Caddy TLS)

```bash
cp deploy/.env.example deploy/.env      # điền giá trị thật, DOMAIN trỏ DNS về server
docker compose -f deploy/compose.prod.yml --env-file deploy/.env up -d --build
curl https://$DOMAIN/actuator/health    # {"status":"UP"}
```

- Stack: `mysql` (không publish port, volume `mysql-data`), `backend` (image non-root uid 10001, cổng 8080), `caddy` (80/443, tự cấp chứng chỉ).
- Caddy chuyển `/api/*` và `/actuator/health` vào `backend:8080`, còn lại vào `frontend:3000`.
- Service `frontend` hiện đang được comment (chưa có Next.js `frontend/Dockerfile`), nên `/` trả 502 cho tới khi bật nó.
- Thử cục bộ: `DOMAIN=localhost` rồi `curl -k https://localhost/...` (Caddy dùng chứng chỉ nội bộ). Dùng `-p <tên>` để tách project khỏi stack khác.

## Backup / restore

```bash
deploy/backup.sh    # -> deploy/backups/topzone-YYYYmmdd-HHMM.sql.gz (quyền 600), xóa bản cũ hơn 14 ngày
```

Cron hằng ngày lúc 02:30:

```cron
30 2 * * * /đường/dẫn/tới/repo/deploy/backup.sh >> /var/log/topzone-backup.log 2>&1
```

Khôi phục (vào DB đang chạy):

```bash
gunzip -c deploy/backups/topzone-XXXX.sql.gz | docker compose -f deploy/compose.prod.yml --env-file deploy/.env \
  exec -T mysql sh -c 'mysql -uroot -p"$MYSQL_ROOT_PASSWORD" topzone'
```

Nên copy thư mục `deploy/backups/` ra ngoài server (rclone, rsync...).

## Việc còn lại

- Rate-limit đăng nhập đang lưu trong bộ nhớ, chưa dùng được khi chạy nhiều instance.
- Nâng Spring Boot 4.x.
- Giám sát lỗi (Sentry hoặc tương đương).
- CI (build, `./mvnw verify`, build image).
