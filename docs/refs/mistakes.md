# Sổ lỗi

Ký hiệu: ✅ đã sửa · ⏳ chưa sửa

## Ngày 1

### 1. ⏳ Chưa `git init`

- **Lỗi**: thư mục `so-soi/` chưa phải git repo (`git status` báo `not a git repository`). Roadmap Ngày 1 mục đầu tiên.
- **Vì sao không nên**: không có commit thì không quay lại được bản chạy được gần nhất, không xem `git diff` để biết mình vừa đổi gì. Giống viết nhật ký bằng bút chì rồi tẩy liên tục: hôm nay sai, không còn bản hôm qua để so.
- **Cách thay thế**: `git init` ở gốc `so-soi/`, commit đầu tiên. `sosoi/.gitignore` của start.spring.io đã bỏ qua `target/`. Kiểm lại bằng `git status` trước khi commit, đừng để `target/` lọt vào.
- Docs: [git init](https://git-scm.com/docs/git-init)

### 2. ✅ `/ping` trả `pong`, yêu cầu là `ok`

- **Lỗi**: [GreetingController.java:13](../../sosoi/src/main/java/com/example/sosoi/GreetingController.java#L13) trả `{"status":"pong"}`. Roadmap ghi `{ "status": "ok" }`.
- **Vì sao không nên**: endpoint kiểu này thường để máy khác gọi kiểm tra (health check). Máy so chữ chính xác, lệch một chữ là báo app chết. Giống hẹn mật khẩu "trăng" mà tới cửa lại nói "trời".
- **Cách thay thế**: đổi giá trị trả về cho đúng yêu cầu.

### 3. ✅ Mật khẩu database viết thẳng trong file

> Đã chuyển sang `.env`. Còn một việc lúc `git init`: thêm `.env` vào `.gitignore` ở gốc `so-soi/` (`sosoi/.gitignore` không phủ tới gốc).

- **Lỗi**: [docker-compose.yml:7-8](../../docker/docker-compose.yml#L7-L8) và [application.yaml:6-7](../../sosoi/src/main/resources/application.yaml#L6-L7) đều ghi `admin`/`admin`.
- **Vì sao không nên**: chạy trên máy mình thì chưa sao, nhưng commit lên git là mật khẩu nằm trong lịch sử mãi mãi, xoá file cũng không mất. Giống dán mật khẩu wifi lên cửa nhà: ở trong nhà thì tiện, ai đi ngang cũng đọc được.
- **Cách thay thế**:

| Cách | Dùng khi nào |
| --- | --- |
| File `.env` cạnh compose, trong compose ghi `${POSTGRES_PASSWORD}`, thêm `.env` vào `.gitignore` | Docker, máy cá nhân |
| `application.yaml` ghi `${DB_PASSWORD}`, giá trị lấy từ biến môi trường | Spring, mọi môi trường |
| Giữ `admin` nhưng ghi rõ "chỉ dùng local" | Tạm thời, tới Ngày 13 tách `application-dev.yml` / `application-prod.yml` |

- Docs: [Compose: environment variables](https://docs.docker.com/compose/how-tos/environment-variables/), [Spring Boot: externalized configuration](https://docs.spring.io/spring-boot/reference/features/external-config.html)

### 4. ✅ Cổng Postgres mở cho mọi mạng

- **Lỗi**: [docker-compose.yml:11](../../docker/docker-compose.yml#L11) `"5432:5432"` mở cổng trên mọi card mạng của máy, kể cả wifi quán cà phê.
- **Vì sao không nên**: người cùng mạng gõ đúng IP máy anh là thử đăng nhập được, mà mật khẩu đang là `admin`. Giống để cửa nhà mở ra hẻm chứ không chỉ ra phòng khách.
- **Cách thay thế**: `"127.0.0.1:5432:5432"`, chỉ máy mình gọi được.
- Docs: [Compose: ports](https://docs.docker.com/reference/compose-file/services/#ports)

> Lần sửa 1: [docker-compose.yml:13](../../docker-compose.yml#L13) đổi thành `"${DB_HOST}:5432"`, nhưng `.env` chưa có `DB_HOST`, nên compose báo biến rỗng. Container đang chạy vẫn là bản cũ (`0.0.0.0:5432`), vì chưa `up -d` lại. Biến này giữ cả IP lẫn cổng mà tên là `HOST` thì dễ hiểu lầm; viết thẳng `"127.0.0.1:5432:5432"` là đủ, IP này không phải bí mật.

### 6. ✅ `env_file` trỏ sai chỗ

- **Lỗi**: [docker-compose.yml:6-7](../../docker-compose.yml#L6-L7) ghi `../.env`. Đường dẫn tính từ thư mục chứa compose, nên nó tìm `learning/.env`, không có. `docker compose config` báo `env file ... not found`, lần `up` tới sẽ hỏng.
- **Vì sao không nên**: dời file mà quên đổi đường dẫn. Giống chuyển nhà mà vẫn ghi địa chỉ cũ trên thư.
- **Cách thay thế**:

| Cách | Dùng khi nào |
| --- | --- |
| Bỏ hẳn `env_file`. Compose tự đọc `.env` **cạnh compose** để điền `${DB_USER}`, `${DB_PASSWORD}` | Như bây giờ: chỉ cần biến để điền vào compose |
| Giữ `env_file`, sửa thành `.env` | Muốn đẩy **mọi** biến trong file vào container |

- Docs: [Compose: environment variables](https://docs.docker.com/compose/how-tos/environment-variables/)

> Lần sửa 1: compose dời về `docker/`, nên `../.env` giờ trỏ đúng `so-soi/.env`, container nhận được biến. Nhưng `env_file` chỉ **đẩy biến vào container**. Còn `${DB_USER}`, `${DB_PASSWORD}`, `${DB_HOST}` trong file compose thì compose điền bằng `.env` **cạnh compose** (`docker/.env`, không có), nên cả ba thành rỗng. Thêm nữa `.env` đang ghi `BD_HOST` (đảo chữ), không phải `DB_HOST`.
>
> | Cách | Dùng khi nào |
> | --- | --- |
> | Chạy `docker compose --env-file ../.env up -d` | Giữ một file `.env` ở gốc, dùng chung cho Spring và compose |
> | Dời compose về gốc `so-soi/`, cạnh `.env` | Muốn gõ lệnh ngắn |
>
> Lần sửa 2: compose về lại gốc, nhưng `env_file` vẫn là `../.env` (lại trỏ ra `learning/`), `.env` vẫn chưa có `DB_HOST`. Dời compose thì tên project đổi theo thư mục (`docker` → `so-soi`), volume mới là `so-soi_pgdata`, trống; dữ liệu cũ nằm ở `docker_pgdata`.

### 5. ✅ Tên class không khớp việc nó làm

- **Lỗi**: [GreetingController.java:7](../../sosoi/src/main/java/com/example/sosoi/GreetingController.java#L7) tên là `Greeting` (chép từ guide) nhưng chỉ làm `/ping`.
- **Vì sao không nên**: người đọc (hay thợ) tìm chỗ xử lý `/ping` sẽ không nghĩ tới `Greeting`. Giống dán nhãn "muối" lên hũ đường.
- **Cách thay thế**: `PingController` hoặc `HealthController`. Nhớ đổi cả tên file.

## Ngày 3

### 15. ✅ `GET` thành công lại trả `302 Found`

- **Lỗi**: [TicketController.java:46](../../sosoi/src/main/java/com/example/sosoi/controllers/TicketController.java#L46) `@ResponseStatus(HttpStatus.FOUND)`. `FOUND` nghe như "tìm thấy", nhưng thật ra là **302**, mã của redirect: "thứ anh cần nằm ở chỗ khác, đi tới `Location`".
- **Vì sao không nên**: client tưởng phải chuyển hướng. Frontend viết `if (!res.ok) throw ...` sẽ coi là lỗi, vì `res.ok` chỉ đúng với 200–299. Giống hỏi "có hàng không", người bán đáp "có" nhưng lại chỉ tay sang tiệm bên cạnh.
- **Cách thay thế**:

| Cách | Dùng khi nào |
| --- | --- |
| Bỏ hẳn `@ResponseStatus`, Spring mặc định trả **200 OK** | `GET`, `PUT` thành công, có body trả về |
| `@ResponseStatus(HttpStatus.CREATED)` | `POST` tạo mới (như anh đã làm) |
| `@ResponseStatus(HttpStatus.NO_CONTENT)` | `DELETE` thành công, không có body |

- Docs: [MDN: 302 Found](https://developer.mozilla.org/en-US/docs/Web/HTTP/Status/302) · [MDN: 200 OK](https://developer.mozilla.org/en-US/docs/Web/HTTP/Status/200)

> Lần sửa 1: anh trả lời đúng "mặc định 200", nhưng dòng `@ResponseStatus(HttpStatus.FOUND)` vẫn còn, giờ ở [TicketController.java:55](../../sosoi/src/main/java/com/example/sosoi/controllers/TicketController.java#L55).

### 16. ✅ Nhờ review khi code chưa compile

- **Lỗi**: [TicketController.java:49](../../sosoi/src/main/java/com/example/sosoi/controllers/TicketController.java#L49) `return null` thiếu dấu `;`. App không build được.
- **Vì sao không nên**: lỗi cú pháp thì compiler chỉ ra nhanh và chính xác hơn người review. Giống nộp bài khi chưa đọc lại một lượt: người chấm mất thời gian vào lỗi chính tả thay vì ý chính.
- **Cách thay thế**: trước khi nhờ review, chạy `./mvnw -q compile` (hoặc xem tab Problems trong VS Code). Hết đỏ rồi mới gửi.

### 17. ✅ Formatter tự ngắt dòng làm hỏng comment

- **Lỗi**: [TicketService.java:43-47](../../sosoi/src/main/java/com/example/sosoi/services/TicketService.java#L43-L47). Comment dài quá giới hạn dòng, formatter ngắt ra: chữ `login` rơi xuống một dòng riêng lệch tận cột 70, và `// TODO ngày 5` thành `// // TODO ngày 5`.
- **Vì sao không nên**: `// // TODO` nhiều công cụ không còn nhận là TODO nữa, dễ bị sót. Giống ghi chú dán tủ lạnh bị gấp đôi: vẫn còn đó nhưng không ai đọc được.
- **Cách thay thế**:

| Cách | Dùng khi nào |
| --- | --- |
| Đưa comment lên dòng riêng **phía trên** code, ngắn gọn | Mặc định cho TODO, ghi chú dài |
| Rút gọn: `// TODO Ngày 11: check owner` | Muốn giữ cuối dòng |

- Sau khi format, nhìn lại `git diff` một lượt trước khi commit.

> Lần sửa 1: anh chọn xoá hẳn 2 TODO (roadmap đã ghi việc của Ngày 5, 11). Gọn, không còn comment hỏng.
>
> Gặp lại 2026-12-02: [TicketService.java:59-60](../../sosoi/src/main/java/com/example/sosoi/services/TicketService.java#L59-L60), comment bước 5 bị ngắt, chữ `data)` rơi xuống dòng riêng. Rút gọn comment cho vừa một dòng. Lỗi lặp lại nghĩa là nên soát `git diff` trước mỗi commit. Nguyên nhân: formatter Java của VS Code (dựa trên Eclipse) mặc định tự ngắt comment dài quá khoảng 80 cột, khi anh bấm Format Document.

### 18. ⏳ Comment hứa 404 nhưng code đang ra 500

- **Lỗi**: [TicketController.java:48](../../sosoi/src/main/java/com/example/sosoi/controllers/TicketController.java#L48) ghi "không có tờ thì báo NOT_FOUND", còn [TicketService.java:71](../../sosoi/src/main/java/com/example/sosoi/services/TicketService.java#L71) ném `RuntimeException` trơn, client nhận **500**.
- **Vì sao không nên**: người đọc tin comment, không chạy thử, sẽ hiểu sai. Giống biển "còn chỗ đỗ xe" mà bãi đã đầy.
- **Cách thay thế**: giữ code như hiện tại (đúng tiến độ), nhưng thêm `// TODO Ngày 4: 404` cạnh `orElseThrow`, hoặc sửa comment thành "hiện trả 500, Ngày 4 đổi sang 404".

> Ghi chú 2026-12-01: anh chọn không thêm TODO. Comment giữ như mô tả mục tiêu; lỗi này tự hết khi Ngày 4 làm 404.

### 19. ✅ Tên class viết thường chữ đầu

- **Lỗi**: [apiResponse.java:3](../../sosoi/src/main/java/com/example/sosoi/common/apiResponse.java#L3) `public class apiResponse<T>`.
- **Vì sao không nên**: Java quy ước tên class viết hoa chữ đầu (PascalCase), biến và method mới viết thường (camelCase). Compiler không báo lỗi, nhưng người đọc thấy `apiResponse` sẽ tưởng đó là một biến. Khi review code của thợ, đây là dấu hiệu code viết vội. Giống ghi tên người "nguyễn văn a" trên thiệp mời: vẫn đọc được, nhưng trông cẩu thả.
- **Cách thay thế**: đổi thành `ApiResponse`, đổi **cả tên file** cho khớp (`ApiResponse.java`). Với class `public`, tên file phải trùng tên class. Trên macOS, đổi chỉ chữ hoa/thường của tên file thì git có thể không nhận ra, nên dùng `git mv` (hoặc đổi tên trong IDE).

Docs: [Java naming conventions (Oracle)](https://www.oracle.com/java/technologies/javase/codeconventions-namingconventions.html)

### 20. ✅ Class giữ dữ liệu nhưng không có cách đưa vào hay đọc ra

- **Lỗi**: [apiResponse.java:3-7](../../sosoi/src/main/java/com/example/sosoi/common/apiResponse.java#L3-L7): 3 field `private`, không có constructor, không có getter.
- **Vì sao không nên**: field `private` thì ngoài class không gán được, mà class lại không có constructor nhận giá trị, nên controller không có cách nào bỏ `data` vào. Jackson đổi object ra JSON bằng **getter**: không có getter thì nó không thấy field nào, không ra được JSON đúng. Giống cái hộp kín: không có nắp để bỏ đồ vào, cũng không có nắp để lấy ra.
- **Cách thay thế**:

| Cách | Dùng khi nào |
| --- | --- |
| `record ApiResponse<T>(...)` | Chỉ chở dữ liệu, tạo xong không đổi. Giống `TicketResponse` anh đã làm |
| `class` + Lombok `@Getter` + `@AllArgsConstructor` | Cần thêm thứ mà `record` không cho, ví dụ kế thừa |

Docs: [Java records (dev.java)](https://dev.java/learn/records/) · xem thêm [10 §1 `record`](10-java-http-basics.md#1-java)

> Ghi chú 2026-12-01: anh đã thêm `@AllArgsConstructor` (bỏ dữ liệu vào được), nhưng **vẫn chưa có getter** nên Jackson chưa đọc ra được. Còn ⏳.
>
> Ghi chú 2026-12-01 (sau): anh chuyển sang `record`, có sẵn constructor và accessor, bỏ Lombok. ✅

### 21. ✅ `errorCode` kiểu `Integer` thì khó đọc

- **Lỗi**: [apiResponse.java:6](../../sosoi/src/main/java/com/example/sosoi/common/apiResponse.java#L6) `private Integer errorCode`.
- **Vì sao không nên**: anh đã có `status` là số. Thêm một số nữa (ví dụ `1003`) thì FE phải tra bảng mới biết nghĩa, dễ nhầm với status. Giống mã lỗi "E1003" trên máy giặt: phải lật sách hướng dẫn mới hiểu.
- **Cách thay thế**: chưa sai, và Ngày 4 mới cần tới nó, nên có thể để sau. Khi làm thì cân nhắc:

| Cách | Dùng khi nào |
| --- | --- |
| `String` như `"TICKET_NOT_FOUND"` | Đọc là hiểu, đơn giản |
| `enum ErrorCode` rồi trả ra tên | Muốn compiler chặn gõ sai mã, gom mọi mã vào một chỗ |
| `Integer` | Đã có quy ước số với team khác (ví dụ app mobile cũ) |

### 22. ✅ Gắn annotation và import khi chưa cần

- **Lỗi**: [ApiResponse.java:5](../../sosoi/src/main/java/com/example/sosoi/common/ApiResponse.java#L5) import `Setter` mà không dùng; [ApiResponse.java:9](../../sosoi/src/main/java/com/example/sosoi/common/ApiResponse.java#L9) `@NoArgsConstructor` trong khi class không có setter.
- **Vì sao không nên**: `@NoArgsConstructor` tạo object mà mọi field đều `null`, lại không có setter nên không điền vào được: object đó vô dụng. Import thừa thì người đọc tưởng có dùng setter ở đâu đó. Khi review code của thợ, annotation "gắn cho chắc" là dấu hiệu người viết chưa hiểu nó làm gì. Giống mang ô ra đường mỗi ngày mà không biết ô dùng để che mưa hay che nắng.
- **Cách thay thế**: mỗi annotation phải trả lời được "ai cần nó". Không ai cần thì xoá. Import thừa: dùng Organize Imports của IDE (VS Code: `Shift+Alt+O`).
- **Cập nhật 2026-12-02 (gặp lại)**: [TicketService.java:6](../../sosoi/src/main/java/com/example/sosoi/services/TicketService.java#L6) `import javax.management.RuntimeErrorException;`, không dùng ở đâu. IDE tự thêm khi gõ gần giống `RuntimeException`. Gói `javax.management` không liên quan gì tới app web. Đọc lại khối import trong `git diff` trước khi commit.

### 23. ✅ Field `status` kiểu enum thì JSON ra chữ, không ra số

- **Lỗi**: [ApiResponse.java:6](../../sosoi/src/main/java/com/example/sosoi/common/ApiResponse.java#L6) `HttpStatus status`, trong khi comment ghi "status code theo chuẩn httpStatus".
- **Vì sao không nên**: Jackson đổi enum ra JSON bằng **tên** của nó, nên body sẽ là `"status": "CREATED"`, không phải `201`. FE muốn so sánh với `error.response.status` (số) của axios thì lệch kiểu. Giống bảng giá ghi "hai trăm nghìn" bằng chữ, máy tính tiền không cộng được.
- **Cách thay thế**:

| Cách | Dùng khi nào |
| --- | --- |
| Field `int`, method nhận `HttpStatus` rồi gọi `.value()` khi tạo | Muốn JSON ra số, vẫn được compiler chặn gõ sai ở chỗ gọi |
| Giữ enum, chấp nhận JSON ra chữ `"CREATED"` | FE thống nhất đọc chữ (ít gặp) |

### 24. ✅ `success(data)` để `status` là `null`

- **Lỗi**: [ApiResponse.java:21](../../sosoi/src/main/java/com/example/sosoi/common/ApiResponse.java#L21) `new ApiResponse<T>(null, data, null, null)`.
- **Vì sao không nên**: HTTP status thật là 200, body lại ghi `"status": null`. Hai nguồn nói khác nhau, đúng cái bẫy anh đã nhận ra ở class của công ty, chỉ là lần này "lệch" theo kiểu khác. Giống phiếu giao hàng để trống ô "tình trạng".
- **Cách thay thế**: `success(data)` không nhận status thì nghĩa là 200. Cho nó **gọi lại** method kia với `HttpStatus.OK`, để chỉ một chỗ tạo object.

### 25. ✅ Còn để code chép từ chỗ khác trong comment

- **Lỗi**: [ApiResponse.java:11-18](../../sosoi/src/main/java/com/example/sosoi/common/ApiResponse.java#L11-L18) đoạn `builder()` của công ty bị comment lại.
- **Vì sao không nên**: code chết làm người đọc tưởng có `builder()` hoặc field `success`, mà class không có. Code công ty còn không nên nằm trong repo cá nhân. Giống dán tờ hướng dẫn của máy giặt nhà hàng xóm lên máy nhà mình.
- **Cách thay thế**: xoá. Muốn giữ để tham khảo thì ghi ý chính bằng lời vào `docs/notes/`, không chép code.

### 26. ✅ Method tên `success` lại nhận `errorCode`, và chưa ai gọi tới

- **Lỗi**: [ApiResponse.java:20-22](../../sosoi/src/main/java/com/example/sosoi/common/ApiResponse.java#L20-L22) `success(HttpStatus status, T data, String errorCode, String message)`.
- **Vì sao không nên**:
  - Tên nói "thành công" mà lại cho truyền mã lỗi. Người gọi có thể tạo ra response `200` kèm `errorCode`, FE không biết tin cái nào. Giống phiếu điểm ghi "Đậu" nhưng ô ghi chú lại viết "Rớt môn Toán".
  - Chưa có chỗ nào gọi method này (tìm bằng `rg -n 'success\('` hoặc Find All References). Lỗi là việc của Ngày 4, qua `GlobalExceptionHandler`.
  - Lại có thêm một chỗ `new` (dòng 17 và 21), thêm field thì phải sửa 2 nơi.
- **Cách thay thế**: xoá method này. Tới Ngày 4 viết một method riêng cho lỗi, ví dụ `error(status, errorCode, message)`, với `data` là `null`. Nếu thật sự cần `message` cho ca thành công (ví dụ FE hiện toast), thêm `success(status, data, message)`, không có `errorCode`.

### 27. ✅ `POST` có `@ResponseStatus(CREATED)` nhưng trả `ResponseEntity.ok(...)`

- **Lỗi**: [TicketController.java:42-46](../../sosoi/src/main/java/com/example/sosoi/controllers/TicketController.java#L42-L46): annotation nói 201, `ResponseEntity.ok` nói 200, `ApiResponse.success(data)` cũng nói 200.
- **Vì sao không nên**: khi method trả `ResponseEntity`, status trong `ResponseEntity` là thứ được gửi đi, nên client nhận **200** chứ không phải 201. Annotation còn đó nhưng không có tác dụng, người đọc tin nó sẽ hiểu sai. Ba chỗ cùng nói về status, mà mỗi chỗ phải tự giữ cho khớp. Giống ba cái đồng hồ trong nhà, mỗi cái chỉnh tay một lần.
- **Cách thay thế** (status chỉ nên được viết ở **một** chỗ):

| Cách | Dùng khi nào |
| --- | --- |
| Bỏ `ResponseEntity`, giữ `@ResponseStatus(CREATED)`, gọi `success(HttpStatus.CREATED, ...)` | Status luôn cố định, không cần header |
| Bỏ `@ResponseStatus`, dùng `ResponseEntity.status(...)` và `success(...)` lấy **cùng một biến** `HttpStatus` | Cần chọn status lúc chạy, hoặc cần header như `Location` |

Docs: xem [03 §5 Trả status khác 200](03-layers-dto.md#trả-status-khác-200)

> Ghi chú 2026-12-02: anh bỏ `@ResponseStatus`, dùng `ResponseEntity.status(201)` và `success(HttpStatus.CREATED, ...)`. Hai số đã khớp. Còn nhỏ: 201 vẫn viết ở 2 chỗ (một chỗ là số trần), gom về một biến `HttpStatus` thì chắc hơn.

### 28. ✅ Comment mô tả kiểu trả về đã cũ

- **Lỗi**: [TicketController.java:38](../../sosoi/src/main/java/com/example/sosoi/controllers/TicketController.java#L38) ghi `type: TicketResponse`, nhưng method giờ trả `ResponseEntity<ApiResponse<TicketResponse>>`.
- **Vì sao không nên**: đổi code mà không đổi comment thì comment thành thông tin sai. Giống biển chỉ đường vẫn ghi tên cũ sau khi đường đã đổi tên.
- **Cách thay thế**: mỗi lần đổi chữ ký method, đọc lại comment ngay trên nó. Hoặc bỏ phần comment lặp lại thứ code đã nói rõ (kiểu trả về đã nằm trong chữ ký method).

### 29. ✅ Một dòng lồng ba lời gọi

- **Lỗi**: [TicketController.java:46](../../sosoi/src/main/java/com/example/sosoi/controllers/TicketController.java#L46) `ResponseEntity.ok(ApiResponse.success(ticketService.createTicket(...)))`.
- **Vì sao không nên**: phải đọc từ trong ra ngoài, khó đặt breakpoint ở giữa để xem service trả gì. Giống câu nói có ba lớp ngoặc đơn.
- **Cách thay thế**: tách kết quả service ra một biến (`TicketResponse ticket = ...`), dòng `return` chỉ còn phần bọc.

### 30. ⏳ Khoảng trắng thừa và tên biến kiểu `listOfX`

- **Lỗi**: [TicketController.java:65-69](../../sosoi/src/main/java/com/example/sosoi/controllers/TicketController.java#L65-L69): hai dòng trống liền nhau, `public  ResponseEntity`, `return  ResponseEntity` (hai dấu cách); biến `listOfTicket` ở controller và [TicketService.java:81](../../sosoi/src/main/java/com/example/sosoi/services/TicketService.java#L81).
- **Vì sao không nên**: không sai, nhưng code không đều làm `git diff` lẫn những thay đổi vô nghĩa, người review mất tập trung. Tên `listOfTicket` vừa dài vừa lặp lại thứ kiểu dữ liệu đã nói (`List<...>`). Giống ghi trên hộp "hộp chứa bút" thay vì chỉ ghi "bút".
- **Cách thay thế**: bấm Format Document (`Shift+Alt+F`) trước khi commit. Danh sách thì đặt tên số nhiều: `tickets`, hoặc `ticketResponses` nếu cần phân biệt với `List<Ticket>`.

### 31. ✅ Đường dẫn có `{id}` nhưng method không nhận `id`

- **Lỗi**: [TicketController.java:79-80](../../sosoi/src/main/java/com/example/sosoi/controllers/TicketController.java#L79-L80) `@PutMapping("/{id}")` nhưng tham số chỉ có `@RequestBody UpdateTicketRequest request`. Comment "Input" ở dòng 74 cũng chỉ nhắc DTO.
- **Vì sao không nên**: `{id}` trên đường dẫn chỉ là chỗ trống để khớp URL. Spring không tự đưa giá trị đó vào đâu cả nếu method không xin. Không có `id` thì service không biết sửa tờ nào. Giống phiếu sửa xe ghi đủ "thay lốp, thay dầu" nhưng không ghi biển số xe.
- **Cách thay thế**: thêm tham số giống `getTicketById` ở dòng 62, rồi truyền cả `id` và `request` xuống service.

### 32. ✅ Một endpoint ghi hai status thành công khác nghĩa nhau

- **Lỗi**: [TicketController.java:75](../../sosoi/src/main/java/com/example/sosoi/controllers/TicketController.java#L75) "200 OK hoặc 204 NO_CONTENT", trong khi kiểu trả về là `ApiResponse<TicketResponse>` (có body).
- **Vì sao không nên**: 204 nghĩa là "xong, **không có body**". Đã trả tờ vừa sửa trong body thì không thể là 204. Để hai lựa chọn thì người viết FE không biết phải đọc body hay không. Giống quán ghi "giao hàng kèm hoá đơn hoặc không kèm": khách không biết có nên chờ hoá đơn.
- **Cách thay thế**:

| Cách | Dùng khi nào |
| --- | --- |
| 200 + body là tờ đã sửa | Client cần `version` mới, `updatedAt` mới ngay sau khi sửa (Sổ Sói cần, vì PUT lần sau phải gửi `version`) |
| 204, không body | Client không cần gì thêm, ví dụ `DELETE` |

### 33. ⏳ Mục "thiếu gì" chưa nhắc `version` và trùng ngày

- **Lỗi**: [TicketController.java:76](../../sosoi/src/main/java/com/example/sosoi/controllers/TicketController.java#L76) chỉ ghi "id không tồn tại, thiếu fields".
- **Vì sao không nên**: PUT là endpoint nhiều cách hỏng nhất trong 5 cái. `UpdateTicketRequest` có `version` và `day`, nên còn hai ca: gửi `version` cũ (người khác đã sửa trước), và đổi `day` sang ngày đã có tờ. Không ghi ra thì dễ quên khi tới Ngày 5. Giống dặn thợ sửa nhà "nhớ kiểm tra điện" mà quên dặn "kiểm tra nước".
- **Cách thay thế**: mỗi ca ghi kèm ngày xử lý: id không có → Ngày 4 (404); field sai → Ngày 4 (400); `version` cũ → Ngày 5 (409); trùng `day` → Ngày 5 (409).

### 34. ✅ `return` một exception thay vì `throw`

- **Lỗi**: [TicketService.java:96](../../sosoi/src/main/java/com/example/sosoi/services/TicketService.java#L96) `return new RuntimeException(...)`. Build báo: `incompatible types: RuntimeException cannot be converted to TicketResponse`.
- **Vì sao không nên**: `return` nghĩa là "đây là kết quả", nên giá trị phải đúng kiểu method hứa trả (`TicketResponse`). `throw` nghĩa là "dừng lại, có chuyện", không cần khớp kiểu trả về. Giống quán đáng lẽ báo "hết món" lại bưng ra một tờ giấy ghi "hết món" đặt vào đĩa như một món ăn.
- **Cách thay thế**: đổi `return` thành `throw`, giống `orElseThrow` ở dòng 91. Đây là lỗ hổng Java core: anh ghi vào danh sách của mình.
- **Cập nhật 2026-12-02**: đã bỏ `return`, compile được, nhưng dòng 96 còn `new RuntimeException(...)` đứng một mình. Tạo exception mà không `throw` thì nó chỉ là một object bị bỏ đi, code chạy tiếp như không có gì: kiểm `version` thành vô dụng. Giống viết xong biên bản phạt rồi bỏ vào thùng rác, không đưa cho ai.

### 35. ✅ Kiểm `version` ngược chiều và chưa lo `null`

- **Lỗi**: [TicketService.java:95](../../sosoi/src/main/java/com/example/sosoi/services/TicketService.java#L95) `ticket.getVersion() < request.version()`.
- **Vì sao không nên**: ca xung đột thật là client cầm bản **cũ**, tức `version` client gửi **nhỏ hơn** trong database. Điều kiện hiện tại chỉ bắt ca client gửi số lớn hơn, ca gần như không xảy ra. Thêm nữa, `request.version()` là `Integer`, body thiếu field thì nó là `null`, so sánh `<` sẽ ném `NullPointerException`. Giống soát vé mà chỉ chặn người cầm vé của chuyến **sau**, còn vé chuyến trước thì cho lên.
- **Cách thay thế**: xung đột là khi hai số **khác nhau**. Với `Integer` thì so bằng `equals` (hoặc `Objects.equals`), không dùng `!=` (xem câu hỏi 32). Mã 409 cho ca này là bài Ngày 5; Ngày 3 chỉ cần đúng điều kiện.

### 36. ✅ Sửa entity mà không `save`

- **Lỗi**: [TicketService.java:99-105](../../sosoi/src/main/java/com/example/sosoi/services/TicketService.java#L99-L105) gọi setter rồi `return toTicketResponse(ticket)` ngay.
- **Vì sao không nên**: service chưa có `@Transactional`, nên sau `findById` entity đã rời khỏi Hibernate. Setter chỉ đổi object trong RAM, database không đổi gì. Response trông như đã sửa, nhưng `version` và `updatedAt` vẫn là số cũ, và `GET` lại thì thấy dữ liệu cũ. Giống sửa bản nháp trên giấy mà không nộp lại cho văn phòng.
- **Cách thay thế**:

| Cách | Dùng khi nào |
| --- | --- |
| `ticketRepository.save(ticket)`, map từ kết quả `save` (như `createTicket` dòng 57) | Ngày 3, rõ ràng, dễ đọc |
| `@Transactional` trên method, Hibernate tự ghi khi method kết thúc (dirty checking) | Khi đã học transaction (Ngày 10) |

- **Cập nhật 2026-12-02**: đã gọi `ticketRepository.save(ticket)` nhưng bỏ giá trị trả về, vẫn map từ `ticket` cũ. Với tờ đã có (không phải tờ mới), `save` dùng `merge`: nó trả về một object **khác**, object đó mới có `version` tăng và `updatedAt` mới. `ticket` của anh vẫn giữ số cũ. Client nhận `version` cũ, lần PUT sau gửi số cũ đó lên thì bị báo sai version, dù không ai sửa chen. Giống nộp hồ sơ, văn phòng đóng dấu vào bản họ giữ và đưa lại anh bản có dấu, anh lại cầm bản chưa dấu đi tiếp. Sửa: giữ kết quả `save` vào biến, map từ biến đó, như `createTicket` dòng 57.

### 37. ✅ Nhầm `Void` với `void`, rồi `return` một lời gọi không trả gì

- **Lỗi**: [TicketService.java:112](../../sosoi/src/main/java/com/example/sosoi/services/TicketService.java#L112) `public Void deleteTicket(...)` và [dòng 117](../../sosoi/src/main/java/com/example/sosoi/services/TicketService.java#L117) `return ticketRepository.delete(ticket);`. Build báo: `incompatible types: void cannot be converted to java.lang.Void`.
- **Vì sao không nên**: `void` (chữ thường) nghĩa là "method này không trả gì". `Void` (chữ hoa) là một **class**, chỉ dùng chỗ cần ghi một kiểu vào trong `< >`, ví dụ `ResponseEntity<Void>`. `delete(...)` là `void`, không có giá trị nào để `return`. Giống bảo shipper "giao xong thì đưa tôi biên nhận", trong khi dịch vụ đó không có biên nhận.
- **Cách thay thế**:

| Cách | Dùng khi nào |
| --- | --- |
| `void` + gọi `delete(...)` trên một dòng riêng, không `return` | Method service không cần trả gì |
| `Void` | Chỉ trong generic: `ResponseEntity<Void>`, `ApiResponse<Void>` |

Đây là lỗ hổng Java core: anh ghi vào danh sách của mình.

### 38. ✅ Comment nói 204 không body, code trả 200 có body

- **Lỗi**: [TicketController.java:87-95](../../sosoi/src/main/java/com/example/sosoi/controllers/TicketController.java#L87-L95): comment ghi "không có body, 204", code trả `ResponseEntity.ok(ApiResponse.success(null))` và chưa gọi service.
- **Vì sao không nên**: `ok(...)` luôn ra 200, kèm body `{"status":200,"data":null,...}`. Comment và code nói hai điều khác nhau, người đọc phải đoán bên nào đúng (giống #18, #27). Giống bảng ở cửa ghi "đóng cửa" mà cửa vẫn mở.
- **Cách thay thế**: chọn một rồi cho comment, kiểu trả về và code cùng nói một điều.

| Cách | Dùng khi nào |
| --- | --- |
| 204, không body: `ResponseEntity<Void>`, dựng bằng method "no content" của `ResponseEntity` | Đúng quy ước REST trong roadmap; FE không cần đọc gì |
| 200 + `ApiResponse<Void>` có `message` | Team muốn mọi response đều có envelope, kể cả DELETE |

- **Cập nhật 2026-12-02**: anh chọn 200 + `ApiResponse<Void>` (lý do: sau này hầu hết response đều có `message`). Controller đã gọi service, code khớp lựa chọn. Còn lại: comment [dòng 88](../../sosoi/src/main/java/com/example/sosoi/controllers/TicketController.java#L88) vẫn ghi "không có body", và `message` hiện luôn là `null` vì chưa có cách nào trong `ApiResponse` để gán nó.

## English


### 7. ✅ Mục `Done` dùng động từ nguyên mẫu, chưa chia quá khứ

- **Lỗi**: [log.md:10](../notes/log.md#L10) `insert data ... and use returning`.
- **Vì sao không nên**: `Done` kể việc đã xong, nên động từ phải ở past simple. Nếu để nguyên mẫu, câu đọc ra giống một mệnh lệnh ("hãy insert"), người đọc dễ hiểu nhầm là việc còn phải làm. Giống tờ giấy dán tủ lạnh ghi "mua sữa": không biết là đã mua hay còn phải mua.
- **Cách thay thế**: `Inserted ... with psql and used RETURNING`. Dùng `with psql`, không dùng `by psql`.

| Mục | Dạng động từ |
| --- | --- |
| `Done` | past simple: `Inserted`, `Learned` |
| `Next` | nguyên mẫu (mệnh lệnh): `Write`, `Add` |

### 8. ✅ Tự ghép tiền tố phủ định cho từ không có dạng đó

- **Lỗi**: [log.md:14-15](../notes/log.md#L14-L15) dùng `unknow`, `un-catch`.
- **Vì sao không nên**: tiếng Anh không cho gắn `un-` vào động từ nào cũng được. `unknow` là sai chính tả (chỉ có tính từ `unknown`), còn `un-catch` không phải là một từ. Giống tự chế từ "bất ăn" thay cho "không ăn".
- **Cách thay thế**: muốn phủ định một hành động thì dùng `don't` / `didn't`: `I don't know ...`, `I didn't get ...`. Hoặc dùng tính từ có sẵn: `... is still unclear to me`.

### 9. ✅ Danh từ đếm được sau số nhiều chưa thêm `-s`

- **Lỗi**: [log.md:12](../notes/log.md#L12) `5 api`.
- **Vì sao không nên**: sau số lớn hơn 1 thì danh từ phải ở số nhiều. Viết tắt cũng vậy: `APIs`. Giống ghi "5 quả táo" mà lại vẽ ra có một quả.
- **Cách thay thế**: `5 endpoints` hoặc `5 APIs`. Với Ngày 3 thì `endpoints` chính xác hơn, vì cả 5 cái đều thuộc một API `/tickets`.

### 10. ✅ Sau `to` dùng dạng `-ing` thay vì động từ nguyên mẫu

- **Lỗi**: [log.md:11](../notes/log.md#L11) `Need to mapping dto-entity`.
- **Vì sao không nên**: sau `need to`, `want to`, `have to` luôn là động từ **nguyên mẫu**. Thêm `-ing` vào thì câu lủng củng, giống nói "cần phải đang ăn" thay vì "cần phải ăn".
- **Cách thay thế**: `Need to map the DTO to the entity before save()`. Đây là bài học rút ra chứ không phải việc đã xong, nên có thể viết thành `Learned: map the DTO to an entity before save()`.

| Cấu trúc | Ví dụ |
| --- | --- |
| `need to` + nguyên mẫu | `need to map` |
| `before` + `-ing` | `before saving` |

### 11. ⏳ Mục `Done` chỉ có cụm danh từ, thiếu động từ

- **Lỗi**: [log.md:10](../notes/log.md#L10) `First POST endpoint with step-by-step`. Lần sửa 2026-11-30: đã thêm động từ (`Build ...`) nhưng chưa chia quá khứ (xem lỗi 7) và vẫn còn `with step-by-step`.
- **Vì sao không nên**: không có động từ thì người đọc không biết anh đã **làm gì** với endpoint đó: viết, test hay chỉ đọc. `step-by-step` là tính từ/trạng từ, không đứng sau `with` như danh từ được. Giống ghi "bữa cơm, từng bước" mà không nói là đã nấu hay đã ăn.
- **Cách thay thế**: bắt đầu bằng động từ past simple (xem lỗi 7): `Built my first POST endpoint step by step` hoặc `Wrote POST /tickets: controller, service, test with curl`.

### 12. ✅ `myself` đặt sai chỗ làm đổi nghĩa câu

- **Lỗi**: [log.md:14](../notes/log.md#L14) `Review myself 03-layers-dto.md`.
- **Vì sao không nên**: `review myself` đọc ra là "tự xem xét bản thân mình", rồi `03-layers-dto.md` bị lơ lửng phía sau. Giống nói "tự soi mình cái gương" thay vì "tự soi gương".
- **Cách thay thế**: `Re-read 03-layers-dto.md on my own` hoặc `Review 03-layers-dto.md by myself`. Ý "tự mình" đặt ở **cuối** câu.

### 13. ✅ Sai chính tả do gõ nhanh, chưa soát lại

- **Lỗi**: [log.md:16-17](../notes/log.md#L16-L17) `Chance` (đúng là `Change`), `Foggot` (đúng là `Forgot`).
- **Vì sao không nên**: `chance` là một từ có thật, nghĩa là "cơ hội", nên spell-checker không báo, còn người đọc thì hiểu sai câu. Giống gõ nhầm "đổi port" thành "đói port".
- **Cách thay thế**: trước khi lưu, đọc lại từng dòng một lần. Trong VS Code có thể cài extension Code Spell Checker để nó gạch chân từ lạ như `Foggot`.

### 14. ✅ Câu thiếu chủ ngữ và động từ chia đúng, người đọc phải đoán ý

- **Lỗi**: [log.md:18](../notes/log.md#L18) `take time in cli curl`.
- **Vì sao không nên**: không rõ ai mất thời gian, mất vào việc gì, và đó là đã xảy ra hay đang xảy ra. Giống ghi "lâu ở chợ": không biết là đi lâu, chờ lâu hay tìm đồ lâu.
- **Cách thay thế**: nói rõ **cái gì** tốn thời gian, động từ ở quá khứ: `Writing curl commands took me a long time` hoặc `Spent too long writing my first curl command`.

