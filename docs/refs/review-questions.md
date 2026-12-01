# Câu hỏi ôn tập

Tự trả lời trước, rồi mới mở đáp án.

## Ngày 0: Data model

### 1. Một tờ có nhiều thẻ, một thẻ nằm ở nhiều tờ. Cất quan hệ này ở đâu?

<details><summary>Đáp án chốt</summary>

Quan hệ **N-N** (many-to-many). Một ô trong Postgres chỉ chứa một giá trị, nên không nhét list vào TICKET hay TAG được. Phải có **bảng trung gian** (junction / mapping / association / bridge table), mỗi dòng là một cặp (tờ, thẻ):

| ticket_id | tag_id |
| --- | --- |
| A | cà phê |
| A | nghỉ |
| B | cà phê |

- Khoá chính là **cặp** `(ticket_id, tag_id)`, nên một cặp không xuất hiện hai lần.
- Cả hai cột đều là khoá ngoại (FK).
- Trong JPA: `@ManyToMany` + `@JoinTable` (học kỹ ở Ngày 8).

</details>

### 2. Một user có nhiều tờ. Cột nối nằm ở bảng nào, vì sao?

<details><summary>Đáp án chốt</summary>

Quan hệ **1-N**: một user nhiều tờ, một tờ thuộc đúng một user. Khoá ngoại nằm ở bên **"nhiều"**: TICKET có cột `user_id` (FK). USER không giữ gì về tờ, vì một ô không chứa được 30 tờ.

- Quy tắc nhớ: 1-N thì FK nằm bên N.
- Trong JPA: phía TICKET dùng `@ManyToOne`, phía TICKET là **owning side** (bên giữ khoá ngoại).

</details>

### 3. Cột ngày của tờ nên là `LocalDate` hay `LocalDateTime`? Giờ chi tiết thì lấy ở đâu?

<details><summary>Đáp án chốt</summary>

Dùng **hai cột, mỗi cột một việc**:

- `day`: `LocalDate` (Postgres: `date`). Trả lời câu "tờ này của ngày nào". Dùng cho unique và lọc theo khoảng ngày.
- `created_at`: `Instant` hoặc `OffsetDateTime` (Postgres: `timestamptz`). Trả lời câu "bấm lưu lúc mấy giờ". Dùng để ghi vết.

Nếu chỉ dùng `LocalDateTime` thì 8h sáng và 21h tối là hai giá trị khác nhau, database không biết chúng cùng một ngày. Còn dính múi giờ: 23h ở Việt Nam là 16h UTC, có khi lệch sang ngày khác.

</details>

### 4. Code đã kiểm "hôm nay có tờ chưa" rồi. Vì sao vẫn cần database chặn trùng?

<details><summary>Đáp án chốt</summary>

Vì **concurrent requests** gây ra **race condition** (kiểu lỗi "check-then-act"):

```mermaid
sequenceDiagram
    participant R1 as Request 1
    participant R2 as Request 2
    participant DB
    R1->>DB: hôm nay có tờ chưa?
    R2->>DB: hôm nay có tờ chưa?
    DB-->>R1: chưa
    DB-->>R2: chưa
    R1->>DB: INSERT tờ
    R2->>DB: INSERT tờ (trùng!)
```

Cả hai cùng kiểm *trước khi* bên nào kịp lưu, nên cả hai đều thấy "chưa". Code kiểm bao kỹ cũng không chặn được khe hở đó.

Database chặn được vì nó kiểm và lưu trong **cùng một bước**: `UNIQUE (user_id, day)`. Request tới sau bị từ chối, Spring ném `DataIntegrityViolationException`, code bắt lỗi này rồi trả **409 Conflict**.

Ví dụ đời thường: hai người cùng nhìn thấy ghế trống rồi cùng ngồi xuống. Ghế có gắn tên (unique) thì người tới sau bị mời đứng lên.

</details>

### 5. Unique constraint và optimistic locking khác nhau chỗ nào? Mỗi cái chặn chuyện gì?

<details><summary>Đáp án chốt</summary>

| | Unique constraint | Optimistic locking |
| --- | --- | --- |
| Chặn chuyện gì | **TẠO** trùng: hai dòng có cùng giá trị ở các cột đã khai báo | **SỬA** đè nhau: hai người cùng sửa một dòng, người sau xoá mất thay đổi của người trước |
| Nằm ở đâu | Database (`UNIQUE (user_id, day)`) | Ứng dụng + một cột `version` |
| Cách chạy | Database từ chối `INSERT`/`UPDATE` vi phạm | Mỗi lần sửa thì `version` tăng 1. Lúc lưu, `version` không khớp với lúc đọc thì báo lỗi |
| Trong Spring | `DataIntegrityViolationException` → 409 | `@Version` trên Entity, lỗi `ObjectOptimisticLockingFailureException` → 409 |

Hai cái không thay thế nhau, Sổ Sói dùng cả hai.

Ví dụ đời thường của optimistic locking: hai người cùng mở một file Google Sheet bản cũ. Người lưu sau được báo "file đã đổi, tải lại rồi sửa tiếp", chứ không âm thầm đè lên.

</details>

### 6. Thẻ dùng chung hay mỗi người một bộ? Chọn cái nào, cần thêm cột gì, luật unique gì?

<details><summary>Đáp án chốt</summary>

**Mỗi người một bộ thẻ.** Dùng chung thì một người đổi tên hay xoá thẻ sẽ làm tờ của người khác bị đổi theo.

- TAG thêm cột `user_id` (FK tới USER). Đây là quan hệ 1-N: một user nhiều thẻ.
- Luật: `UNIQUE (user_id, name)`. Trong sổ của một người không có hai thẻ trùng tên, nhưng hai người khác nhau thì đều có `cà phê` được.
- "Phình ra" không đáng lo: 1.000 người × 30 thẻ = 30.000 dòng, với Postgres là nhỏ.
- `Cà phê` và `cà phê`: Postgres mặc định so sánh **phân biệt hoa thường**, nên coi là khác nhau. Muốn coi là trùng thì chuẩn hoá trước khi lưu (ví dụ chuyển hết về chữ thường), hoặc tạo unique index trên `lower(name)`. Để sau.

</details>

## Ngày 1: Khởi tạo

### 1. Gõ `docker compose down` rồi `up -d` lại, dữ liệu trong `mydb_sosoi` còn không? Còn `docker compose down -v` thì sao?

Docs: [Docker: Volumes](https://docs.docker.com/engine/storage/volumes/)

<details><summary>Đáp án</summary>

- `down`: xoá **container**, giữ **volume** `pgdata`. Bật lại, container mới gắn vào đúng volume cũ, dữ liệu còn nguyên.
- `down -v`: xoá luôn volume. Bật lại là database trắng.
- Dữ liệu sống trong volume, không sống trong container. Dòng `pgdata:/var/lib/postgresql/data` nối thư mục dữ liệu của Postgres trong container ra volume.

Ví dụ đời thường: container là cái bàn, volume là cuốn sổ. Đổi bàn mới thì sổ vẫn còn. `-v` là vứt luôn cuốn sổ.

```mermaid
flowchart LR
    C1[container cũ] -- down --> X((xoá))
    C2[container mới] -- up --> V[(volume pgdata)]
    C1 -. đã gắn .-> V
    V -- down -v --> Y((xoá dữ liệu))
```

</details>

### 2. App đang gọi database bằng `localhost:5432`. Ngày 14 app cũng chạy trong compose, URL đổi thành gì? Vì sao `localhost` không dùng được nữa?

Docs: [Compose: Networking](https://docs.docker.com/compose/how-tos/networking/)

<details><summary>Đáp án</summary>

- Bây giờ app chạy trên máy Mac, `localhost:5432` là cổng Mac, được nối vào container nhờ `ports`.
- Khi app nằm trong container riêng, `localhost` là **chính container app**, ở đó không có Postgres.
- Compose tự tạo một mạng chung, các service gọi nhau bằng **tên service**: `jdbc:postgresql://db:5432/mydb_sosoi`. Đi trong mạng nội bộ này thì không cần `ports` nữa.

Ví dụ đời thường: ở nhà mình, "phòng bếp" là bếp nhà mình. Qua nhà hàng xóm nói "phòng bếp" là bếp nhà họ. Muốn chỉ đúng thì gọi theo tên nhà.

```mermaid
flowchart LR
    subgraph Mac
        A1[app chạy bằng mvnw] -- localhost:5432 --> P[ports 5432]
    end
    subgraph compose network
        A2[app container] -- db:5432 --> D[(db)]
    end
    P --> D
```

</details>

### 3. `ping()` trả về một `record PingResponse`, client nhận được chuỗi JSON. Ai biến object thành JSON?

Docs: [Building a RESTful Web Service](https://spring.io/guides/gs/rest-service/)

<details><summary>Đáp án</summary>

- `@RestController` = `@Controller` + `@ResponseBody`: giá trị trả về của method được ghi thẳng vào **body** của response, không đi tìm trang HTML.
- Spring đưa object cho **Jackson** (thư viện có sẵn trong `spring-boot-starter-webmvc`). Jackson đọc các field của record (`status`) và viết ra `{"status":"..."}`, kèm header `Content-Type: application/json`.
- Tên field trong record chính là key trong JSON. Đổi `status` thành `state` là client nhận key khác.

Ví dụ đời thường: anh viết thư bằng tiếng Việt (object Java), bưu điện (Jackson) dịch sang mẫu chung (JSON) để người nhận ở nước nào cũng đọc được.

```mermaid
sequenceDiagram
    participant C as curl
    participant S as Spring MVC
    participant P as ping()
    participant J as Jackson
    C->>S: GET /ping
    S->>P: gọi method
    P-->>S: PingResponse("...")
    S->>J: object
    J-->>S: {"status":"..."}
    S-->>C: 200 + JSON
```

</details>

## Ngày 2: Entity Account, Profile, Ticket

### 1. `@UniqueConstraint(name = "unique_profile_day", ...)` trong `Ticket`: ai thật sự chặn tạo trùng ngày? Xoá annotation rồi chạy lại app thì còn bị chặn không?

Docs: [Defining Unique Constraints in JPA](https://www.baeldung.com/jpa-unique-constraints) · Từ khoá: `hibernate ddl-auto update unique constraint`, `postgres unique constraint`

<details><summary>Đáp án</summary>

- **Postgres** chặn, không phải Hibernate. Annotation chỉ là bản mô tả: lúc app khởi động, `ddl-auto: update` đọc nó và chạy một lần câu `ALTER TABLE ticket ADD CONSTRAINT unique_profile_day UNIQUE (profile_id, day)`.
- Kiểm bằng `\d ticket`, phần `Indexes` có dòng `unique_profile_day`.
- Xoá annotation rồi chạy lại thì **vẫn bị chặn**, vì `update` chỉ thêm, không bao giờ xoá. Constraint chỉ mất khi bảng bị tạo lại (xoá volume). Lúc đó code và DB lệch nhau mà không ai báo, nên Ngày 13 mới chuyển sang migration.
- Dự án ở công ty thường không có annotation này: constraint nằm trong file migration (Flyway, Liquibase).

Ví dụ đời thường: annotation là tờ giấy dặn thợ xây "cửa này phải có khoá". Thợ lắp khoá một lần. Sau đó anh xé tờ giấy đi thì khoá vẫn nằm trên cửa.

```mermaid
flowchart LR
    A["@UniqueConstraint"] -->|app khởi động, ddl-auto| B[ALTER TABLE ... ADD CONSTRAINT]
    B --> C[(Postgres giữ luật)]
    D[App save] --> C
    E[psql INSERT] --> C
```

</details>

### 2. `Ticket` giữ `Profile profile` (object) chứ không giữ `UUID profileId`. Lúc `save()`, Hibernate ghi gì vào cột `profile_id`? Lấy object `Profile` từ một id bằng cách nào?

Docs: [Accessing Data with JPA](https://spring.io/guides/gs/accessing-data-jpa) · Từ khoá: `jpa ManyToOne save foreign key`, `findById vs getReferenceById`

<details><summary>Đáp án</summary>

- Với `@ManyToOne`, Hibernate lấy `profile.getId()` để ghi vào cột `profile_id`. Không có field id riêng để gán, nên phải đưa cho nó một object `Profile`.
- `profile` mà là `null` thì Postgres từ chối, vì cột `profile_id` là `NOT NULL`. DB chỉ **kiểm tra**, không tự điền.
- Response DTO thì vẫn chỉ trả `profileId`, như vậy là đúng: Entity là chuyện bên trong, DTO là chuyện bên ngoài.

| Cách | Dùng khi nào |
| --- | --- |
| `findById(id)`: chạy `SELECT`, trả `Optional` | Muốn chắc profile tồn tại, không có thì báo 404 |
| `getReferenceById(id)`: không `SELECT`, trả object đại diện mang id | Tin chắc id có thật, muốn bớt một câu SQL; id sai thì FK chặn lúc `INSERT` |

Ví dụ đời thường: gửi bưu kiện phải ghi người nhận. Bưu điện (DB) chỉ kiểm địa chỉ có thật không, không tự đoán gửi cho ai.

```mermaid
sequenceDiagram
    participant S as TicketService
    participant PR as ProfileRepository
    participant TR as TicketRepository
    participant DB as Postgres
    S->>PR: findById(profileId)
    PR->>DB: SELECT ... FROM profile
    DB-->>S: Profile
    S->>S: ticket.setProfile(profile)
    S->>TR: save(ticket)
    TR->>DB: INSERT ... profile_id = profile.getId()
```

</details>

### 3. `INSERT` bằng tay trong `psql` thì đi thẳng vào DB, bỏ qua Hibernate. Luật nào vẫn áp dụng, luật nào mất?

Docs: [PostgreSQL: Constraints](https://www.postgresql.org/docs/current/ddl-constraints.html) · Từ khoá: `hibernate CreationTimestamp vs database default`, `GenerationType UUID default value`

<details><summary>Đáp án</summary>

| Luật | Nằm ở đâu | `INSERT` trong `psql` |
| --- | --- | --- |
| `NOT NULL`, FK, `UNIQUE` | Trong Postgres | **Vẫn chặn** |
| `@GeneratedValue` (sinh `id`) | Trong Hibernate (Java) | **Mất**: cột `id` không có default, phải tự ghi id (`gen_random_uuid()`) |
| `@CreationTimestamp`, `@UpdateTimestamp` | Trong Hibernate | **Mất**: phải tự ghi `now()` |
| `@Min`, `@Max`, `@NotNull` (validation) | Trong Java | **Mất** hoàn toàn |

- Quy tắc nhớ: luật nào nằm trong **database** thì ai đi vào cũng phải theo. Luật nào nằm trong **Java** thì chỉ áp dụng cho ai đi qua app.
- Vì vậy luật quan trọng (không trùng ngày, phải có chủ) nên đặt ở database, đừng chỉ đặt trong Java.

Ví dụ đời thường: bảo vệ ở cổng công ty (Hibernate) kiểm thẻ nhân viên. Đi cửa sau (`psql`) thì không gặp bảo vệ, nhưng khoá cửa phòng (constraint DB) thì vẫn phải có chìa.

```mermaid
flowchart LR
    A[App] --> H[Hibernate: id, timestamp, validation]
    H --> DB[(Postgres: NOT NULL, FK, UNIQUE)]
    P[psql] --> DB
```

</details>

## Ngày 3: CRUD theo tầng

### 1. `@RequiredArgsConstructor` sinh constructor nhận những field nào? Nó dựa vào chữ gì để chọn?

Docs: [Lombok @RequiredArgsConstructor](https://projectlombok.org/features/constructor) · Từ khoá: `lombok RequiredArgsConstructor final fields`, `java final field must be initialized`

<details><summary>Đáp án</summary>

- Constructor nhận **mọi field `final` chưa có giá trị** (và field gắn `@lombok.NonNull`). Lombok chỉ nhìn chữ `final`, không nhìn `@NotNull` của validation.
- Lý do: Java bắt field `final` phải có giá trị đúng một lần, ngay lúc tạo object. Constructor là chỗ duy nhất để gán.
- Trong [TicketController.java:20](../../sosoi/src/main/java/com/example/sosoi/controllers/TicketController.java#L20), `ticketService` là `final`, nên constructor sinh ra là `TicketController(TicketService ticketService)`.

Ví dụ đời thường: nhân viên mới (object) phải nhận đủ đồ nghề bắt buộc (field `final`) ngay ngày đầu, không nhận thì không được vào làm. Đồ không bắt buộc thì phát sau cũng được.

```mermaid
flowchart LR
    A[Field có final] --> B[Lombok đưa vào constructor]
    C[Field không final] --> D[Lombok bỏ qua]
    B --> E[Spring thấy constructor cần TicketService, tự đưa bean vào]
```

</details>

### 2. Bỏ chữ `final` ở `ticketService` thì app vẫn compile, vẫn chạy lên. Gọi `POST /tickets` thì chuyện gì xảy ra, vì sao?

Docs: [Spring: Constructor-based Dependency Injection](https://docs.spring.io/spring-framework/reference/core/beans/dependencies/factory-collaborators.html) · Từ khoá: `spring constructor injection`, `NullPointerException injected field null`

<details><summary>Đáp án</summary>

- Không còn field `final`, Lombok sinh constructor **không tham số**.
- Spring tạo `TicketController` bằng constructor đó, không có chỗ nào để đưa `TicketService` vào, nên `ticketService` giữ giá trị mặc định là `null`.
- Gọi `POST`, tới `ticketService.createTicket(...)` thì ném **`NullPointerException`**, client nhận **500**.
- Bẫy ở chỗ: lỗi không hiện lúc compile, cũng không hiện lúc khởi động, mà chỉ hiện khi có request. Có `final` thì lỗi bị bắt sớm, ngay lúc compile.

Ví dụ đời thường: thuê thợ sửa ống nước nhưng quên đưa hộp đồ nghề. Thợ vẫn tới nhà (app chạy lên), tới lúc cần vặn ốc (gọi method) mới phát hiện tay không.

```mermaid
sequenceDiagram
    participant C as curl
    participant T as TicketController
    C->>T: POST /tickets
    T->>T: ticketService.createTicket(...)
    Note over T: ticketService = null
    T-->>C: 500 (NullPointerException)
```

</details>

### 3. Controller cần Service. Có 3 cách để Spring đưa Service vào. Vì sao constructor injection được khuyên dùng?

Docs: [Spring: Dependencies](https://docs.spring.io/spring-framework/reference/core/beans/dependencies/factory-collaborators.html) · Từ khoá: `constructor vs field vs setter injection`, `why field injection is not recommended`

<details><summary>Đáp án</summary>

| Cách | Dùng khi nào |
| --- | --- |
| Constructor injection (field `final` + constructor) | Mặc định. Thiếu dependency thì lỗi ngay khi tạo object, field không bị đổi sau đó, test thì `new TicketController(mockService)` được luôn |
| Field injection (`@Autowired` gắn thẳng lên field) | Hay gặp trong code cũ. Không dùng `final` được, test phải nhờ Spring hoặc reflection |
| Setter injection | Dependency không bắt buộc, có thể thay sau khi tạo |

- Ngày 12 viết test với Mockito, anh sẽ thấy rõ lợi ích của constructor injection.

Ví dụ đời thường: hợp đồng ghi rõ "phải có laptop mới nhận việc" (constructor) thì rõ ràng hơn "sẽ có người lén đặt laptop lên bàn sau" (field injection).

```mermaid
flowchart TD
    A[Spring tạo TicketController] --> B{Cách inject}
    B -->|Constructor| C[Đưa Service vào lúc tạo, thiếu thì lỗi ngay]
    B -->|Field @Autowired| D[Tạo xong mới gán; tự new trong test thì field null]
```

</details>

### 4. `getTicketById` gắn `@ResponseStatus(HttpStatus.FOUND)`. Gọi `curl -i` thì dòng đầu là gì? Frontend dùng `fetch` thì `res.ok` là `true` hay `false`?

Docs: [MDN: HTTP response status codes](https://developer.mozilla.org/en-US/docs/Web/HTTP/Status) · Từ khoá: `302 Found meaning`, `fetch response.ok`

<details><summary>Đáp án</summary>

- Dòng đầu là `HTTP/1.1 302`. `FOUND` là tên của mã **302**, nhóm 3xx (redirect), không phải "tìm thấy dữ liệu".
- `res.ok` chỉ `true` khi status nằm trong 200–299, nên ở đây là `false`. Frontend sẽ coi như lỗi.
- `GET` thành công không cần annotation: Spring mặc định trả **200**.

Ví dụ đời thường: hỏi thủ thư "có cuốn này không", thủ thư đưa sách nhưng miệng lại nói "sang thư viện khác mà mượn". Sách thì có, nhưng lời nói làm người hỏi hiểu sai.

```mermaid
flowchart LR
    A[GET /tickets/id] --> B{Status}
    B -->|200| C[res.ok = true, hiện tờ]
    B -->|302| D[res.ok = false, frontend báo lỗi]
```

</details>

### 5. `@PathVariable UUID id`: gọi `GET /tickets/abc` thì chuyện gì xảy ra? Code trong method có chạy không?

Docs: [Spring: @PathVariable / Type Conversion](https://docs.spring.io/spring-framework/reference/web/webmvc/mvc-controller/ann-methods/typeconversion.html) · Từ khoá: `MethodArgumentTypeMismatchException`, `spring path variable uuid invalid`

<details><summary>Đáp án</summary>

- Spring phải đổi chuỗi `"abc"` thành `UUID` **trước** khi gọi method. Đổi không được thì ném `MethodArgumentTypeMismatchException`.
- Spring Boot mặc định trả **400 Bad Request**. Method `getTicketById` **không chạy**, Service cũng không bị gọi.
- Đây là lợi ích của việc khai đúng kiểu `UUID` thay vì `String`: rác bị chặn ngay ở cửa.

Ví dụ đời thường: bảo vệ toà nhà thấy thẻ ra vào sai định dạng thì chặn ở cổng, không cần gọi lên phòng hỏi.

```mermaid
sequenceDiagram
    participant C as curl
    participant S as Spring
    participant T as TicketController
    C->>S: GET /tickets/abc
    S->>S: đổi "abc" sang UUID: lỗi
    S-->>C: 400 Bad Request
    Note over T: không được gọi
```

</details>

### 6. Service tìm tờ bằng `ticketRepository.findById(id)`. Nó trả kiểu gì? Id không có trong database thì nên trả status nào, và với code hiện tại (`orElseThrow(RuntimeException)` như POST) thì client nhận status nào?

Docs: [Spring Data: CrudRepository.findById](https://docs.spring.io/spring-data/commons/docs/current/api/org/springframework/data/repository/CrudRepository.html#findById(ID)) · Từ khoá: `java Optional orElseThrow`, `spring 404 not found exception`

<details><summary>Đáp án</summary>

- `findById` trả `Optional<Ticket>`: một cái hộp có thể rỗng. Phải mở hộp (`orElseThrow`, `map`...) mới lấy được `Ticket`.
- Không có tờ thì đúng ra là **404 Not Found**.
- Nếu ném `RuntimeException` trơn thì Spring không biết nghĩa của lỗi, trả **500**. Ngày 4 anh làm exception riêng + `@RestControllerAdvice` để đổi thành 404.

Ví dụ đời thường: hỏi mã đơn hàng không có, nhân viên nên nói "không có đơn này" (404), chứ không phải "hệ thống hỏng rồi" (500).

```mermaid
flowchart TD
    A["findById(id)"] --> B{Optional rỗng?}
    B -->|Không| C[Map sang TicketResponse, 200]
    B -->|Có| D[Ném exception]
    D --> E{Exception loại gì?}
    E -->|RuntimeException trơn| F[500, hiện tại]
    E -->|NotFound + advice| G[404, Ngày 4]
```

</details>

### 7. Trong `toTicketResponse`, lỡ tay đổi chỗ `ticket.getEat()` và `ticket.getDrink()`. Compiler có báo lỗi không? Trước khi tách hàm thì lỗi kiểu này phải soát ở mấy chỗ, giờ còn mấy?

Docs: [Java: Record Classes](https://docs.oracle.com/en/java/javase/21/language/records.html) · Từ khoá: `java record canonical constructor order`, `DTO mapper method`

<details><summary>Đáp án</summary>

- **Không báo**. `eat` và `drink` cùng kiểu `String`, constructor của `record` chỉ nhìn **thứ tự** và **kiểu**, không nhìn tên. App chạy bình thường, chỉ có JSON trả ra bị tráo: món ăn nằm ở ô đồ uống.
- Trước khi tách: mỗi endpoint một khối `new TicketResponse(...)`, POST + GET + PUT + list là 4 chỗ phải soát. Giờ chỉ còn **1 chỗ**: sai thì sai đồng loạt, nhưng sửa một lần là xong, và test một endpoint là phát hiện được.
- Đây là lý do nên tách mapping: không phải để code ngắn hơn, mà để **một sự thật chỉ nằm một chỗ**.

Ví dụ đời thường: công thức pha cà phê chép tay ra 4 tờ giấy. Sửa công thức mà quên một tờ thì một quầy pha sai. Dán một tờ duy nhất lên tường thì ai cũng đọc cùng một bản.

```mermaid
flowchart LR
    P[createTicket] --> M[toTicketResponse]
    G[getTicketById] --> M
    U[updateTicket, sắp làm] --> M
    M --> R[TicketResponse]
```

</details>

### 8. `toTicketResponse` là `private` trong `TicketService`. Có những chỗ nào khác để đặt hàm mapping, và khi nào chọn chỗ nào?

Docs: [Baeldung: Entity To DTO Conversion](https://www.baeldung.com/entity-to-and-from-dto-for-a-java-spring-application) · Từ khoá: `static factory method from entity`, `MapStruct`

<details><summary>Đáp án</summary>

| Cách | Dùng khi nào |
| --- | --- |
| `private` method trong Service (như anh làm) | Chỉ một Service cần. Đơn giản, đủ cho Ngày 3 |
| Static method trong DTO: `TicketResponse.from(ticket)` | Nhiều Service cùng cần, muốn mapping nằm cạnh định nghĩa DTO |
| Class mapper riêng (tự viết hoặc MapStruct) | Project lớn, nhiều DTO, nhiều chiều map |

- Không có cách "đúng duy nhất". Chuyển chỗ khi thấy **chỗ thứ hai** cần dùng, đừng làm sẵn từ đầu.

Ví dụ đời thường: chìa khoá xe máy để trong túi mình (private) khi chỉ mình đi. Cả nhà cùng đi thì treo lên móc cạnh cửa (static trong DTO). Công ty có đội xe thì có phòng quản lý chìa (mapper riêng).

```mermaid
flowchart TD
    A{Bao nhiêu chỗ cần map Ticket?} -->|1 Service| B[private trong Service]
    A -->|Nhiều Service| C[TicketResponse.from]
    A -->|Rất nhiều DTO| D[Mapper class / MapStruct]
```

</details>

### 9. Comment của anh ghi "chưa tính tới authenticate". Hiện tại ai biết `id` của một tờ là đọc được tờ đó. Ngày 11, gọi `GET /tickets/{id}` với tờ của **người khác** thì nên trả 403 hay 404? Vì sao?

Docs: [OWASP: Insecure Direct Object Reference](https://cheatsheetseries.owasp.org/cheatsheets/Insecure_Direct_Object_Reference_Prevention_Cheat_Sheet.html) · Từ khoá: `IDOR`, `403 vs 404 resource enumeration`

<details><summary>Đáp án</summary>

- Trả **404**. Trả 403 nghĩa là ngầm nói "tờ này **có tồn tại**, chỉ là anh không được xem". Kẻ xấu thử nhiều id sẽ biết id nào có thật.
- Cách làm hay gặp: tìm theo **cả hai** điều kiện, `id` và `profile` thuộc account đang đăng nhập. Không khớp thì coi như không có, ra cùng một lỗi 404 như id không tồn tại.
- Lỗi đọc được dữ liệu người khác chỉ bằng cách đổi id có tên riêng: **IDOR**. Đây là thứ anh cần soi kỹ khi review code của thợ.

Ví dụ đời thường: hỏi lễ tân khách sạn "phòng 305 có ai ở không". Lễ tân đúng mực trả lời "tôi không có thông tin", chứ không nói "có người nhưng anh không được lên".

```mermaid
flowchart TD
    A["GET /tickets/id + token"] --> B{Tìm theo id VÀ profile của mình}
    B -->|Có| C[200]
    B -->|Không có, hoặc của người khác| D[404, cùng một câu trả lời]
```

</details>
