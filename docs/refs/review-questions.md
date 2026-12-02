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

### 10. Body có `status`, method `POST` lại có `@ResponseStatus(CREATED)`. Nếu controller lỡ tạo lớp bọc với `status` là 200 cho `POST`, Postman thấy gì? Làm sao để hai con số này không bao giờ lệch nhau?

Docs: [ResponseEntity](https://docs.spring.io/spring-framework/reference/web/webmvc/mvc-controller/ann-methods/responseentity.html) · Từ khoá: `single source of truth`, `static factory method`

<details><summary>Đáp án</summary>

- Postman hiện HTTP status **201** (từ annotation), nhưng body ghi `"status": 200`. Hai nguồn nói hai điều khác nhau. FE đọc body thì thấy 200, axios đọc status thật thì thấy 201. Lệch kiểu này rất khó tìm.
- Nguyên nhân: cùng một con số được **gõ tay ở hai chỗ**.
- Cách sửa: cho con số chỉ có **một nguồn**. Ví dụ dùng `ResponseEntity` và lấy cùng một biến `HttpStatus` cho cả status thật lẫn body. Hoặc viết sẵn vài method tạo lớp bọc (như `created(data)`, `ok(data)`) để con số được điền ở một chỗ duy nhất.

Ví dụ đời thường: hoá đơn ghi tổng 200 nghìn, máy quẹt thẻ lại trừ 201 nghìn. Khách tin cái nào?

```mermaid
flowchart LR
    A["@ResponseStatus(CREATED)"] --> H[HTTP status: 201]
    B["status gõ tay: 200"] --> J[Body: status 200]
    H --> X{Lệch nhau}
    J --> X
```

</details>

### 11. Anh đổi tên class thành `ApiResponse` nhưng quên đổi tên file `apiResponse.java`. Chuyện gì xảy ra? Trên macOS còn bẫy gì nữa khi đổi tên file chỉ khác chữ hoa/thường?

Docs: [Java Language Spec §7.6](https://docs.oracle.com/javase/specs/jls/se21/html/jls-7.html#jls-7.6) · Từ khoá: `git mv case sensitive macOS`

<details><summary>Đáp án</summary>

- **Compile lỗi**: class `public` phải nằm trong file trùng tên, ví dụ `ApiResponse` phải ở `ApiResponse.java`. Compiler báo đại ý "class ApiResponse is public, should be declared in a file named ApiResponse.java".
- Bẫy macOS: ổ đĩa mặc định **không phân biệt hoa thường**. Đổi tên file trong Finder, git có thể không thấy thay đổi. Trên máy anh vẫn build được, nhưng CI chạy Linux (phân biệt hoa thường, Ngày 25) sẽ không tìm thấy file.
- Cách an toàn: `git mv apiResponse.java ApiResponse.java`, hoặc đổi tên bằng chức năng Rename của IDE.

Ví dụ đời thường: hồ sơ ghi tên "Nguyễn Văn A", thẻ căn cước ghi "Nguyễn Văn Á". Ở quê thì bỏ qua được, ra sân bay thì bị chặn.

```mermaid
flowchart TD
    A[Đổi tên class] --> B{Tên file khớp?}
    B -->|Không| C[Compile lỗi]
    B -->|Chỉ đổi hoa thường trên macOS| D{git có thấy?}
    D -->|Không| E[Máy mình chạy, CI Linux hỏng]
    D -->|Dùng git mv| F[OK mọi nơi]
```

</details>

### 12. Vì sao dùng `ApiResponse<T>` thay vì cho `data` kiểu `Object`? JSON trả ra có khác gì không?

Docs: [Generics (dev.java)](https://dev.java/learn/generics/) · Từ khoá: `type safety`, `ClassCastException`

<details><summary>Đáp án</summary>

- JSON trả ra **giống hệt nhau**. Jackson nhìn object thật lúc chạy, không quan tâm kiểu khai báo.
- Khác biệt nằm ở **code Java**: với `<T>`, compiler biết `data` là `List<TicketResponse>` hay `TicketResponse`. Gán nhầm kiểu thì báo lỗi ngay lúc compile.
- Với `Object`, chỗ nào lấy `data` ra (ví dụ trong test Ngày 12) cũng phải ép kiểu. Ép sai thì tới lúc chạy mới nổ `ClassCastException`.
- Giống TypeScript: `ApiResponse<T>` so với `data: any`.

Ví dụ đời thường: thùng hàng có dán nhãn "ly thuỷ tinh" thì ai bê cũng biết phải nhẹ tay. Thùng không nhãn thì mở ra mới biết, có khi đã vỡ.

```mermaid
flowchart LR
    A["ApiResponse&lt;T&gt;"] --> B[Sai kiểu: lỗi lúc compile]
    C["Object data"] --> D[Sai kiểu: lỗi lúc chạy]
```

</details>

### 13. `ApiResponse` có constructor nhưng chưa có getter. Ráp vào `GET /tickets/{id}` rồi gọi bằng Postman thì anh đoán sẽ thấy gì? Vì sao?

Docs: [Jackson annotations (Baeldung)](https://www.baeldung.com/jackson-annotations) · Từ khoá: `Jackson no serializer found for class`, `FAIL_ON_EMPTY_BEANS`

<details><summary>Đáp án</summary>

- Jackson đổi object ra JSON bằng cách tìm **getter** (`getStatus()`, `getData()`...) hoặc field `public`. Field `private` không có getter thì Jackson coi như class rỗng.
- Thường gặp lỗi kiểu "No serializer found for class ApiResponse", client nhận **500**. Có cấu hình thì ra `{}`. Cả hai đều không phải thứ anh muốn.
- Constructor chỉ lo việc **bỏ vào**, getter lo việc **lấy ra**. Trả response cần cả hai.

Ví dụ đời thường: két sắt bỏ tiền vào được, nhưng không có chìa để mở ra. Ngân hàng không trả tiền cho khách được.

```mermaid
flowchart LR
    A[Controller: new ApiResponse] --> B[Jackson tìm getter]
    B -->|Có getter| C[JSON đầy đủ]
    B -->|Không có| D[Lỗi 500 hoặc rỗng]
```

</details>

### 14. `@NoArgsConstructor` thường được thêm "cho Jackson". Nhưng Jackson cần constructor không tham số vào lúc nào: khi đọc JSON **vào** hay khi trả JSON **ra**? `ApiResponse` dùng cho chiều nào?

Docs: [Jackson deserialization (Baeldung)](https://www.baeldung.com/jackson-deserialization) · Từ khoá: `serialization vs deserialization`

<details><summary>Đáp án</summary>

- **Đọc JSON vào** (deserialization, ví dụ `@RequestBody`): Jackson phải **tạo** object. Kiểu class thường thì nó gọi constructor không tham số rồi dùng setter. Với `record` thì nó dùng constructor đầy đủ.
- **Trả JSON ra** (serialization): object đã có sẵn, Jackson chỉ cần **getter**, không cần constructor nào.
- `ApiResponse` chỉ dùng để trả ra, nên `@NoArgsConstructor` không ai dùng. Còn `CreateTicketRequest` mới là chỗ Jackson phải tạo object.

Ví dụ đời thường: thợ đóng thùng cần thùng rỗng để xếp hàng vào (đọc vào). Người nhận chỉ cần mở thùng ra xem (trả ra).

```mermaid
flowchart LR
    J1[JSON từ client] -->|deserialize: cần tạo object| O1[CreateTicketRequest]
    O2[ApiResponse] -->|serialize: chỉ cần getter| J2[JSON cho client]
```

</details>

### 15. `ApiResponse` hiện là `class` + Lombok. Đổi sang `record` thì mất gì, được gì? JSON trả ra có đổi tên field không?

Docs: [Java records (dev.java)](https://dev.java/learn/records/) · Từ khoá: `Jackson record support`

<details><summary>Đáp án</summary>

- **Được**: Java tự sinh constructor đầy đủ, accessor, `equals`, `toString`. Field không đổi được sau khi tạo, hợp với dữ liệu chỉ để trả ra. Không cần Lombok.
- **Mất**: không kế thừa được class khác, không có setter, không có constructor rỗng.
- Accessor của `record` tên là `status()`, không phải `getStatus()`. Jackson (từ 2.12) hiểu `record`, nên JSON vẫn ra key `status`, **không đổi tên**.
- `TicketResponse` của anh đã là `record`, nên dùng `record` cho `ApiResponse` sẽ đồng bộ. Cả hai cách đều đúng, anh chọn.

Ví dụ đời thường: `record` giống tờ biên lai in sẵn, in xong không sửa. `class` + setter giống tờ giấy viết chì, sửa được nhưng dễ bị sửa nhầm.

```mermaid
flowchart TD
    A{Chỉ chở dữ liệu, tạo xong không đổi?} -->|Có| B[record]
    A -->|Cần kế thừa hoặc cần sửa sau khi tạo| C[class + Lombok]
```

</details>

### 16. `status` đang là `HttpStatus`. Gọi `POST /tickets` bằng Postman, dòng `"status"` trong body sẽ là gì? Vì sao không phải `201`?

Docs: [Jackson enums (Baeldung)](https://www.baeldung.com/jackson-serialize-enums) · Từ khoá: `Jackson enum serialization name`, `@JsonValue`

<details><summary>Đáp án</summary>

- Body ra `"status": "CREATED"`. Mặc định Jackson ghi enum bằng **tên** (`name()`), không phải số bên trong.
- Muốn ra số thì làm field `int` và gọi `.value()` lúc tạo. Cũng có cách dùng `@JsonValue`, nhưng `HttpStatus` là enum của Spring, anh không gắn annotation vào được.
- Bài học khi đọc code: kiểu Java của field quyết định dạng JSON. Đổi kiểu field là đổi "hợp đồng" với FE.

Ví dụ đời thường: hỏi "phòng số mấy", lễ tân trả lời "phòng hướng biển". Đúng là phòng đó, nhưng không phải thứ mình cần.

```mermaid
flowchart LR
    A["HttpStatus.CREATED"] -->|Jackson mặc định| B["status: CREATED"]
    C["int 201 (từ .value())"] -->|Jackson| D["status: 201"]
```

</details>

### 17. `success(data)` và `success(status, data)` đều tự `new ApiResponse<T>(...)`. Sau này anh thêm một field (ví dụ `timestamp`), phải sửa mấy chỗ? Làm sao để chỉ còn một chỗ?

Docs: [Defining methods / overloading (dev.java)](https://dev.java/learn/classes-objects/defining-methods/) · Từ khoá: `method overloading delegate`, `DRY`

<details><summary>Đáp án</summary>

- Hiện tại phải sửa **2 chỗ**, quên một chỗ là có response thiếu field. Đây cũng là lý do `success(data)` đang lệch: nó tự điền `null` thay vì 200.
- Cách sửa: method ngắn **gọi lại** method đầy đủ, truyền giá trị mặc định (`HttpStatus.OK`). Chỉ method đầy đủ gọi `new`.
- Cùng một ý với `toTicketResponse` mà anh đã tự tách ra: một việc chỉ viết ở một chỗ.

Ví dụ đời thường: quán có hai cửa bán vé, nhưng cả hai đều in vé từ cùng một máy. Đổi mẫu vé thì chỉ thay máy in.

```mermaid
flowchart LR
    A["success(data)"] -->|"gọi với HttpStatus.OK"| B["success(status, data)"]
    B --> C["new ApiResponse(...)"]
```

</details>

### 18. Ngày 3 còn `DELETE` trả 204. Nếu ai đó viết `ApiResponse.success(HttpStatus.NO_CONTENT)` (một tham số) thì Java chọn method nào? Kết quả có đúng ý không?

Docs: [Overloading (JLS §15.12.2)](https://docs.oracle.com/javase/specs/jls/se21/html/jls-15.html#jls-15.12.2) · Từ khoá: `Java overload resolution generic`

<details><summary>Đáp án</summary>

- Một tham số thì chỉ khớp `success(T data)`. Java suy ra `T` là `HttpStatus`, nên `NO_CONTENT` bị coi là **data**, còn status thì theo mặc định của method đó.
- Compiler không báo lỗi, vì `T` nhận được mọi kiểu. Bẫy này chỉ thấy khi chạy thử.
- Cách tránh: đặt tên method nói rõ ý (ví dụ `ok(data)`, `created(data)`, `noContent()`), hoặc nhớ rằng 204 thì **không có body** nên có thể không cần `ApiResponse` cho `DELETE`.

Ví dụ đời thường: phiếu gửi hàng có ô "nội dung" và ô "ghi chú". Viết "hàng dễ vỡ" vào ô nội dung thì bưu điện tưởng anh gửi... một tờ giấy ghi "hàng dễ vỡ".

```mermaid
flowchart TD
    A["success(HttpStatus.NO_CONTENT)"] --> B{Có mấy tham số?}
    B -->|1| C["success(T data), T = HttpStatus"]
    C --> D["data: NO_CONTENT, status: mặc định"]
```

</details>

### 19. Ai đó gọi `success(HttpStatus.OK, ticket, "TICKET_NOT_FOUND", "Không thấy")`. FE dùng axios nhận được gì, và nên hiện "thành công" hay "lỗi"?

Docs: [Axios: Handling errors](https://axios-http.com/docs/handling_errors) · Từ khoá: `API response contract`, `make illegal states unrepresentable`

<details><summary>Đáp án</summary>

- Axios thấy HTTP 200 nên vào nhánh `then`, không vào `catch`. Nhưng body lại có `errorCode`. FE phải tự quyết tin bên nào, mỗi người viết FE sẽ quyết một kiểu.
- Đây là một **trạng thái vô lý** (vừa thành công vừa lỗi) mà code đang cho phép tạo ra.
- Cách chặn: thiết kế method sao cho không thể tạo ra trạng thái đó. `success` không nhận `errorCode`, `error` không nhận `data`. Người gọi muốn sai cũng không sai được.

Ví dụ đời thường: phiếu điểm ghi "Đậu", ô ghi chú lại viết "Rớt môn Toán". Phụ huynh đọc xong không biết mừng hay lo.

```mermaid
flowchart TD
    A["success(OK, data, errorCode, msg)"] --> B[HTTP 200 + errorCode]
    B --> C{FE tin cái nào?}
    C --> D[then: thành công]
    C --> E[đọc errorCode: lỗi]
```

</details>

### 20. Trước khi xoá một method, làm sao biết có chỗ nào đang gọi nó không? Nếu xoá nhầm method đang được gọi thì lỗi xuất hiện lúc nào?

Docs: [VS Code: Find All References](https://code.visualstudio.com/docs/editing/editingevolved#_find-all-references) · Từ khoá: `ripgrep`, `dead code`

<details><summary>Đáp án</summary>

- Cách tìm: trong IDE bấm chuột phải vào tên method, chọn **Find All References** (`Shift+F12`). Hoặc dùng terminal: `rg -n 'success\('`.
- Java là ngôn ngữ có kiểu tĩnh: xoá nhầm method đang được gọi thì **compile báo lỗi ngay**, không đợi tới lúc chạy. Đây là lợi thế so với JavaScript thuần.
- Method không ai gọi gọi là **dead code**. Khi review code của thợ, gặp nó thì hỏi "ai dùng cái này?".

Ví dụ đời thường: trước khi cắt một sợi dây điện trong tủ, dò xem nó nối tới ổ cắm nào.

```mermaid
flowchart LR
    A[Muốn xoá method] --> B[Find All References]
    B -->|0 chỗ gọi| C[Xoá an toàn]
    B -->|Có chỗ gọi| D[Sửa chỗ gọi trước]
```

</details>

### 21. Ngày 4, response lỗi không có `data`. Khi đó `ApiResponse<T>` nên có `T` là gì? JSON ra trông thế nào?

Docs: [Void (Java API)](https://docs.oracle.com/en/java/javase/21/docs/api/java.base/java/lang/Void.html) · Từ khoá: `ApiResponse<Void>`, `@JsonInclude NON_NULL`

<details><summary>Đáp án</summary>

- Dùng `ApiResponse<Void>`. `Void` (viết hoa) là kiểu chỉ có một giá trị duy nhất là `null`, nói rõ "chỗ này không có dữ liệu".
- JSON ra sẽ có `"data": null`. Muốn bỏ hẳn key `data` thì dùng `@JsonInclude(NON_NULL)`, như class anh đã đọc ở công ty.
- Giống TypeScript `ApiResponse<void>` hoặc `ApiResponse<never>`.

Ví dụ đời thường: phong bì gửi thông báo "hồ sơ bị trả lại": bên trong chỉ có lá thư, không có hồ sơ.

```mermaid
flowchart LR
    A["success: ApiResponse&lt;TicketResponse&gt;"] --> B["data: {...}"]
    C["error: ApiResponse&lt;Void&gt;"] --> D["data: null, errorCode, message"]
```

</details>

### 22. `createTicket` có `@ResponseStatus(HttpStatus.CREATED)` và trả `ResponseEntity.ok(...)`. Postman sẽ hiện status nào? Trong body `"status"` là bao nhiêu?

Docs: [ResponseEntity](https://docs.spring.io/spring-framework/reference/web/webmvc/mvc-controller/ann-methods/responseentity.html) · [@ResponseStatus](https://docs.spring.io/spring-framework/reference/web/webmvc/mvc-controller/ann-methods/responsestatus.html)

<details><summary>Đáp án</summary>

- Postman hiện **200**, body cũng `"status": 200`. Hai số khớp nhau, nhưng cả hai đều **sai** so với quy ước `POST` tạo mới phải là 201.
- Khi method trả `ResponseEntity`, Spring ghi status lấy từ `ResponseEntity`. Annotation `@ResponseStatus` vẫn nằm đó nhưng bị ghi đè.
- Bài học khi review: đừng tin annotation, hãy chạy thử và đọc dòng status. Hai cách đặt status cùng một lúc là dấu hiệu người viết chưa chọn.

Ví dụ đời thường: trên cửa dán "Mở cửa 8h", nhưng người giữ chìa 9h mới tới. Khách tin tờ giấy thì đứng chờ.

```mermaid
flowchart TD
    A["@ResponseStatus(CREATED)"] -.bị ghi đè.-> C[HTTP status gửi đi]
    B["ResponseEntity.ok"] --> C
    C --> D[200]
```

</details>

### 23. `getTicketById` luôn trả 200 khi thành công. Nó có cần `ResponseEntity` không? Khi nào thì `ResponseEntity` mới thật sự cần?

Docs: xem [03 §5 Trả status khác 200](03-layers-dto.md#trả-status-khác-200)

<details><summary>Đáp án</summary>

- Không bắt buộc. Trả thẳng `ApiResponse<TicketResponse>` thì Spring mặc định gửi 200. Lỗi (404) sẽ do `GlobalExceptionHandler` lo ở Ngày 4, không phải method này.
- `ResponseEntity` cần khi: status **thay đổi lúc chạy** (cùng method lúc 200, lúc 202), hoặc cần thêm **header** (ví dụ `Location` cho tờ vừa tạo, `ETag` cho `@Version`).
- Dùng `ResponseEntity` cho mọi endpoint để đồng bộ cũng là một lựa chọn hợp lệ. Miễn là chọn **một** cách cho mỗi method, không trộn với `@ResponseStatus`.

Ví dụ đời thường: gửi thư thường thì chỉ cần dán tem. Gửi bảo đảm (cần thêm thông tin) mới phải điền phiếu riêng.

```mermaid
flowchart TD
    A{Status cố định, không cần header?} -->|Có| B["Trả thẳng ApiResponse (+ @ResponseStatus nếu khác 200)"]
    A -->|Không| C[ResponseEntity]
```

</details>

### 24. Ở dòng `ResponseEntity.ok(ApiResponse.success(ticketService.createTicket(...)))`, nếu service ném exception (profile không tồn tại) thì `ApiResponse.success` có chạy không? Client nhận gì?

Docs: [Java: Exceptions (dev.java)](https://dev.java/learn/exceptions/) · Từ khoá: `Java evaluation order method arguments`

<details><summary>Đáp án</summary>

- Java tính **từ trong ra ngoài**: `createTicket(...)` chạy trước. Nó ném exception thì `ApiResponse.success` và `ResponseEntity.ok` **không bao giờ chạy**.
- Exception bay lên khỏi controller. Hiện chưa có handler, nên Spring trả **500** với body lỗi mặc định của Spring, không có dạng `ApiResponse`. Ngày 4 sẽ sửa bằng `GlobalExceptionHandler`.
- Tách kết quả service ra một biến thì dễ thấy thứ tự này hơn, và đặt breakpoint được ở giữa.

Ví dụ đời thường: dây chuyền đóng gói: máy nướng bánh hỏng thì máy bọc hộp phía sau không có gì để bọc.

```mermaid
flowchart LR
    A[createTicket] -->|ném exception| X[Dừng: 500 mặc định của Spring]
    A -->|thành công| B[ApiResponse.success]
    B --> C[ResponseEntity.ok]
```

</details>

### 25. Trong `getTickets`, anh viết `.map(this::toTicketResponse)` và để comment `.map(ticket -> toTicketResponse(ticket))`. Hai cách này có khác gì nhau không? Khi nào **không** dùng được method reference `::`?

Docs: [Method references (dev.java)](https://dev.java/learn/lambdas/method-references/)

<details><summary>Đáp án</summary>

- Hai cách **chạy giống hệt nhau**. `this::toTicketResponse` là cách viết ngắn của lambda khi lambda chỉ làm đúng một việc: chuyển tham số vào một method có sẵn.
- Không dùng được `::` khi lambda làm **thêm việc**, ví dụ truyền thêm tham số khác (`t -> toResponse(t, profile)`) hoặc có điều kiện (`t -> t.getFeeling() > 3 ? ... : ...`).
- Đọc code của thợ: thấy `::` thì hiểu là "gọi method này cho từng phần tử".

Ví dụ đời thường: "đưa từng lá thư cho bác đưa thư" so với "bác đưa thư ơi, bác giao giúp". Cùng một việc, một câu dài, một câu ngắn.

```mermaid
flowchart LR
    A["ticket -> toTicketResponse(ticket)"] -->|viết ngắn| B["this::toTicketResponse"]
    C["t -> toResponse(t, profile)"] -.không viết ngắn được.-> B
```

</details>

### 26. `getTickets` trả list tạo bằng `.toList()`. Nếu sau này controller gọi `tickets.add(...)` vào list đó thì chuyện gì xảy ra?

Docs: [Stream.toList (Java 21 API)](https://docs.oracle.com/en/java/javase/21/docs/api/java.base/java/util/stream/Stream.html#toList()) · Từ khoá: `unmodifiable list`, `Collectors.toList vs toList`

<details><summary>Đáp án</summary>

- `.toList()` (có từ Java 16) trả về list **không sửa được**. Gọi `add` hay `remove` sẽ ném `UnsupportedOperationException` **lúc chạy**, compiler không báo.
- `Collectors.toList()` (cách cũ) trả list sửa được, nhưng docs không hứa điều đó.
- Thường thì không sửa được là **tốt**: dữ liệu trả ra không ai được thêm bớt lén. Muốn sửa thì tạo list mới: `new ArrayList<>(tickets)`.
- Giống `Object.freeze([...])` trong JS.

Ví dụ đời thường: bản photo có đóng dấu "bản sao không sửa". Muốn ghi thêm thì photo một bản mới.

```mermaid
flowchart TD
    A[".toList()"] --> B[List không sửa được]
    B -->|add| C[UnsupportedOperationException]
    B -->|new ArrayList of it| D[List mới, sửa được]
```

</details>

### 27. Database chưa có tờ nào, gọi `GET /tickets`. Đi qua từng dòng của `getTickets`: `findAll`, `stream().map`, `toList`. Postman thấy status gì và body thế nào?

Docs: [CrudRepository.findAll](https://docs.spring.io/spring-data/commons/reference/repositories/core-concepts.html) · Từ khoá: `empty list vs null REST`

<details><summary>Đáp án</summary>

- `findAll()` trả **list rỗng**, không phải `null`. `stream()` của list rỗng chạy `map` 0 lần, `toList()` ra list rỗng.
- Controller bọc lại: status **200**, body `{"status": 200, "data": [], "errorCode": null, "message": null}`.
- Đúng như anh đã trả lời ở câu "thiếu gì": danh sách rỗng vẫn là kết quả hợp lệ, không phải 404. FE chỉ cần `data.length === 0` để hiện "chưa có tờ nào".

Ví dụ đời thường: hỏi "tháng này có thư nào không", câu trả lời đúng là "không có thư nào", chứ không phải "không tìm thấy hộp thư".

```mermaid
flowchart LR
    A["findAll: []"] --> B["stream().map: chạy 0 lần"]
    B --> C["toList: []"]
    C --> D["200, data: []"]
```

</details>

### 28. Comment PUT ghi ca "không có id". Nếu Postman gửi `PUT /tickets` (không có `/{id}`), request có vào được `updateTicket` không? Spring trả status gì?

Docs: [Spring MVC: Request Mapping](https://docs.spring.io/spring-framework/reference/web/webmvc/mvc-controller/ann-requestmapping.html) · Từ khoá: `405 Method Not Allowed`

<details><summary>Đáp án</summary>

- Không vào được. `/tickets` không khớp mẫu `/{id}`, nên Spring không bao giờ gọi `updateTicket`.
- Đường dẫn `/tickets` có tồn tại (cho `GET` và `POST`), nhưng không có `PUT`. Spring trả **405 Method Not Allowed**.
- Vậy "không có id" không phải ca anh tự xử lý trong code. Ca anh phải lo là "có id nhưng không có tờ đó" (404, Ngày 4), và "id không phải UUID" (400, Spring báo).

Ví dụ đời thường: tới đúng toà nhà nhưng gõ cửa phòng không có số. Bảo vệ nói "ở đây không làm việc đó", chứ không phải "không tìm thấy phòng".

```mermaid
flowchart TD
    A["PUT /tickets"] --> B{"Khớp mẫu nào?"}
    B -->|"/tickets: chỉ có GET, POST"| C["405"]
    D["PUT /tickets/abc"] --> E{"abc là UUID?"}
    E -->|Không| F["400"]
    E -->|Có| G["vào updateTicket"]
```

</details>

### 29. Client gửi PUT với body không có `eat` (JSON thiếu field đó). Sau khi lưu, cột `eat` của tờ là gì: giữ giá trị cũ hay thành `null`?

Docs: [MDN: PUT](https://developer.mozilla.org/en-US/docs/Web/HTTP/Methods/PUT) · Từ khoá: `PUT vs PATCH`

<details><summary>Đáp án</summary>

- Field thiếu trong JSON thì record nhận `null`. Nếu service gán thẳng `ticket.setEat(request.eat())` thì cột thành `null`.
- Đúng nghĩa của **PUT**: client gửi **toàn bộ** tờ mới, thay hẳn bản cũ. Thiếu field nghĩa là "field đó rỗng".
- Muốn "chỉ sửa field nào được gửi" thì đó là **PATCH**, phải viết thêm `if (... != null)` cho từng field. Sổ Sói đang làm PUT, nên FE phải gửi đủ cả tờ.
- Field bắt buộc mà thiếu thì Ngày 4 sẽ chặn bằng validation (400).

Ví dụ đời thường: PUT là nộp lại cả tờ đơn mới, ô nào để trống thì coi như trống. PATCH là nộp tờ "đính chính", chỉ ghi ô cần sửa.

```mermaid
flowchart LR
    A["Body thiếu eat"] --> B["request.eat() = null"]
    B --> C{"PUT hay PATCH?"}
    C -->|PUT| D["setEat(null): cột rỗng"]
    C -->|PATCH| E["bỏ qua: giữ giá trị cũ"]
```

</details>

### 30. `Ticket` đã có `@Version`. Ở PUT, anh lấy tờ bằng `findById` rồi set field từ request. Nếu không gán `version` từ request vào entity, thì client gửi `version` cũ có bị chặn không?

Docs: [Optimistic Locking in JPA](https://www.baeldung.com/jpa-optimistic-locking) · Từ khoá: `@Version detached entity`

<details><summary>Đáp án</summary>

- Không bị chặn. `findById` trả tờ với `version` **mới nhất** trong database. Hibernate so `version` của entity đó với database: luôn khớp, nên lần sửa nào cũng lọt.
- `version` trong body chỉ có tác dụng khi anh tự so nó với `version` của tờ vừa lấy (khác nhau thì báo xung đột), hoặc đưa nó vào entity trước khi lưu.
- Cách làm cụ thể là bài Ngày 5 (409). Ngày 3 chỉ cần biết: có `@Version` chưa đủ, phải dùng `version` client gửi lên.

Ví dụ đời thường: hai người cùng sửa một file Google Docs bản in. Người thứ hai chỉ biết mình đang sửa bản cũ nếu có người so số bản in với bản đang lưu.

```mermaid
sequenceDiagram
    participant A as Client A
    participant B as Client B
    participant S as Server
    A->>S: GET (version 1)
    B->>S: GET (version 1)
    A->>S: PUT version 1
    S-->>A: 200 (version 2)
    B->>S: PUT version 1
    S-->>B: Ngày 3: 200, ghi đè A / Ngày 5: 409
```

</details>

### 31. `updateTicket` gọi setter rồi trả về luôn, không `save`. Postman gọi PUT đổi `eat` thành "phở", rồi gọi `GET /tickets/{id}`. GET thấy `eat` là gì? `version` trong response PUT có tăng không?

Docs: [Spring Data JPA: Transactionality](https://docs.spring.io/spring-data/jpa/reference/jpa/transactions.html) · Từ khoá: `JPA detached entity dirty checking`

<details><summary>Đáp án</summary>

- `findById` chạy trong transaction riêng của repository. Xong là transaction đóng, entity thành **detached** (Hibernate không theo dõi nữa).
- Setter chỉ đổi object trong RAM. Không ai gửi `UPDATE` xuống database.
- Response PUT hiện "phở" (vì map từ object trong RAM), nhưng `version` và `updatedAt` **không đổi**. GET lại thì thấy món cũ.
- Dấu hiệu dễ nhận ra: sau PUT mà `version` không tăng thì nghi ngay là chưa lưu.

Ví dụ đời thường: sửa số điện thoại trong tờ photo hồ sơ, rồi đọc lại tờ photo thấy số mới. Hồ sơ gốc ở văn phòng vẫn số cũ.

```mermaid
sequenceDiagram
    participant S as Service
    participant H as Hibernate
    participant D as Database
    S->>H: findById
    H->>D: SELECT
    H-->>S: ticket (transaction đóng, detached)
    S->>S: setEat("phở") chỉ trong RAM
    S-->>S: map, trả về: trông như đã sửa
    Note over D: vẫn món cũ, version cũ
```

</details>

### 32. `version` là `Integer`. Anh đổi điều kiện thành `ticket.getVersion() != request.version()`. Test với version 1, 2, 3 đều đúng. Tới version 200 thì sao?

Docs: [Java: Autoboxing](https://docs.oracle.com/javase/tutorial/java/data/autoboxing.html) · Từ khoá: `Integer cache == 127`

<details><summary>Đáp án</summary>

- Với `Integer` (object), `==` và `!=` so **địa chỉ object**, không so giá trị.
- Java giữ sẵn object cho các số từ -128 tới 127, nên hai `Integer` bằng 1 thường là cùng một object: `!=` ra `false`, trông như đúng.
- Từ 128 trở đi, mỗi lần tạo là một object mới. Hai `Integer` cùng bằng 200 nhưng khác địa chỉ: `!=` ra `true`, báo xung đột sai.
- Dùng `equals` (hoặc `Objects.equals(a, b)` nếu một bên có thể `null`). So `<`, `>` thì Java tự mở hộp ra số, không bị lỗi này.
- So với TypeScript: `number` luôn so theo giá trị, nên dân FE hay mắc ở đây.

Ví dụ đời thường: hai tờ tiền 200 nghìn cùng mệnh giá nhưng khác số seri. Hỏi "có phải cùng một tờ không" khác với hỏi "có cùng giá trị không".

```mermaid
flowchart TD
    A["Integer a, Integer b"] --> B{"So bằng gì?"}
    B -->|"== / !="| C["so địa chỉ: đúng tới 127, sai từ 128"]
    B -->|"equals"| D["so giá trị: luôn đúng"]
```

</details>

### 33. Client gửi PUT mà body quên field `version`. Dòng `ticket.getVersion() < request.version()` chạy ra sao? Postman nhận status gì?

Docs: [Java: Autoboxing and Unboxing](https://docs.oracle.com/javase/tutorial/java/data/autoboxing.html) · Từ khoá: `unboxing null NullPointerException`

<details><summary>Đáp án</summary>

- Field thiếu thì record nhận `request.version()` là `null`.
- Phép `<` cần số thường (`int`), nên Java tự "mở hộp" `Integer` ra `int`. Mở hộp `null` thì ném `NullPointerException`.
- Chưa có handler (Ngày 4), nên Postman nhận **500**. Đúng ra đây là lỗi của client: phải là **400** ("thiếu version").
- Ngày 4: thêm `@NotNull` cho `version` trong `UpdateTicketRequest`, request bị chặn trước khi vào service.

Ví dụ đời thường: thu ngân bấm máy tính "tiền khách đưa trừ giá" khi khách chưa đưa đồng nào. Máy báo lỗi, nhưng lỗi thật là khách chưa trả tiền.

```mermaid
flowchart LR
    A["body thiếu version"] --> B["request.version() = null"]
    B --> C["< cần int: mở hộp null"]
    C --> D["NullPointerException"]
    D --> E["Ngày 3: 500"]
    D -.->|"Ngày 4: @NotNull"| F["400"]
```

</details>

### 34. Tờ đang ở `version` 3. Client gửi PUT với `version` 3, thành công. Response trả `version` bao nhiêu? Nếu dòng cuối vẫn là `toTicketResponse(ticket)` thay vì `savedTicket` thì response trả bao nhiêu?

Docs: [Spring Data JPA: Saving Entities](https://docs.spring.io/spring-data/jpa/reference/jpa/entity-persistence.html) · Từ khoá: `JPA merge returns new instance`

<details><summary>Đáp án</summary>

- `savedTicket`: **4**. `save` chạy trong transaction riêng. Lúc transaction kết thúc, Hibernate ghi `UPDATE ... SET version = 4 WHERE id = ? AND version = 3`, rồi tăng số trên object nó đang quản lý.
- `ticket`: **3**. Tờ đã có (không phải tờ mới) nên `save` dùng `merge`, và `merge` trả về một object **khác**. Object `ticket` của anh không được cập nhật.
- Client giữ số 3 rồi PUT lần nữa thì bị báo sai version, dù không ai sửa chen vào. Đó là lý do anh đổi sang `savedTicket`.

Ví dụ đời thường: nộp hồ sơ, văn phòng đóng dấu vào bản họ giữ và trả lại anh bản có dấu. Bản chưa dấu trong túi anh không tự có dấu.

```mermaid
flowchart LR
    A["ticket: version 3"] --> B["save = merge"]
    B --> C["savedTicket: version 4"]
    A -.->|"không đổi"| D["ticket vẫn 3"]
    C --> E["response đúng: 4"]
```

</details>

### 35. Dòng 95 so `version` rồi mới `save`. Hai request PUT cùng `version` 3 tới **cùng lúc**: cả hai đều qua được dòng 95 trước khi ai kịp lưu. Chuyện gì chặn request thứ hai?

Docs: [Optimistic Locking in JPA](https://www.baeldung.com/jpa-optimistic-locking) · Từ khoá: `check-then-act race condition`

<details><summary>Đáp án</summary>

- Dòng 95 là kiểu "kiểm rồi mới làm" (check-then-act). Giữa lúc kiểm và lúc lưu có một khoảng trống, nên hai request có thể cùng lọt qua.
- Lưới an toàn thật là `@Version`. Câu `UPDATE` có thêm `WHERE version = 3`. Request đầu đổi được 1 dòng, version lên 4. Request sau tìm không ra dòng nào có version 3, đổi được 0 dòng, nên Hibernate ném `ObjectOptimisticLockingFailureException`.
- Ngày 3: client thứ hai nhận 500. Ngày 5: bắt exception đó, trả **409**.
- Dòng 95 vẫn có ích: nó bắt sớm ca thường gặp nhất (client cầm bản cũ từ lâu) và cho ra lỗi dễ hiểu.

Ví dụ đời thường: hai người cùng thấy "còn 1 vé" rồi cùng bấm mua. Màn hình kiểm cho cả hai qua, nhưng chỉ có một người được ghi vào sổ, vì quầy chỉ giao vé khi vé còn nằm đúng chỗ.

```mermaid
sequenceDiagram
    participant A as PUT A (v3)
    participant B as PUT B (v3)
    participant D as Database
    A->>A: dòng 95: 3 == 3, qua
    B->>B: dòng 95: 3 == 3, qua
    A->>D: UPDATE ... WHERE version = 3
    D-->>A: 1 dòng, version 4
    B->>D: UPDATE ... WHERE version = 3
    D-->>B: 0 dòng: OptimisticLock exception
```

</details>

### 36. PUT đổi `day` của tờ sang một ngày đã có tờ khác của cùng profile. Hôm nay code chạy ra sao? Từ Ngày 5 thì khác gì?

Docs: [PostgreSQL: Unique Constraints](https://www.postgresql.org/docs/current/ddl-constraints.html#DDL-CONSTRAINTS-UNIQUE-CONSTRAINTS) · Từ khoá: `DataIntegrityViolationException 409`

<details><summary>Đáp án</summary>

- Hôm nay: chưa có `UNIQUE (profile_id, day)`, nên `save` thành công. Profile có **hai tờ cùng một ngày**: dữ liệu sai yêu cầu "mỗi ngày một tờ", mà không ai báo gì.
- Ngày 5: thêm unique, Postgres từ chối, Spring ném `DataIntegrityViolationException`. Anh bắt nó và trả **409**.
- POST cũng có ca này. PUT dễ quên hơn, vì người ta hay nghĩ "sửa thì đâu tạo thêm gì".

Ví dụ đời thường: đổi lịch hẹn khám sang 9h thứ Hai, mà khung giờ đó đã có người. Phòng khám phải từ chối, không được để hai người cùng một khung giờ.

```mermaid
flowchart TD
    A["PUT: day = ngày đã có tờ"] --> B{"Có UNIQUE (profile_id, day)?"}
    B -->|"Ngày 3: chưa"| C["lưu được: 2 tờ 1 ngày"]
    B -->|"Ngày 5: có"| D["DataIntegrityViolation"]
    D --> E["409"]
```

</details>

### 37. Anh viết `findById(...).orElseThrow(...)` rồi mới `delete(ticket)`. Spring Data còn có sẵn `deleteById(id)`. Với một `id` không có trong database, hai cách cho ra kết quả gì?

Docs: [CrudRepository.deleteById](https://docs.spring.io/spring-data/commons/docs/current/api/org/springframework/data/repository/CrudRepository.html#deleteById(ID)) · Từ khoá: `Spring Data 3 deleteById silently ignored`

<details><summary>Đáp án</summary>

- `deleteById(id)` (Spring Data 3.x): không có tờ thì **im lặng bỏ qua**, không ném lỗi. Controller vẫn trả 204, client tưởng đã xoá được.
- Cách của anh: không có tờ thì `orElseThrow` ném lỗi. Hôm nay ra 500, Ngày 4 ra 404. Client biết là `id` sai.
- Đánh đổi: cách của anh tốn thêm một câu `SELECT`, đổi lại báo lỗi rõ ràng. Ngày 11 còn cần bước "lấy tờ ra trước" để kiểm tờ có thuộc account đang đăng nhập không.

Ví dụ đời thường: nhờ người huỷ lịch hẹn số 42. Một người nói "xong" dù không có lịch số 42. Người kia tra sổ trước, nói "không có lịch số 42".

```mermaid
flowchart TD
    A["DELETE id không tồn tại"] --> B{"Cách nào?"}
    B -->|"deleteById"| C["bỏ qua im lặng"] --> D["204: client tưởng đã xoá"]
    B -->|"findById + orElseThrow"| E["ném lỗi"] --> F["Ngày 3: 500 / Ngày 4: 404"]
```

</details>

### 38. Khi nào dùng `void`, khi nào dùng `Void`? Vì sao `ApiResponse<void>` không viết được, còn `ApiResponse<Void>` thì được?

Docs: [Java Generics: Restrictions](https://docs.oracle.com/javase/tutorial/java/generics/restrictions.html) · Từ khoá: `java void vs Void generics`

<details><summary>Đáp án</summary>

- `void` là từ khoá nghĩa là "không trả gì". Nó không phải một kiểu, nên không đặt được vào `< >`. Generic Java chỉ nhận class, giống `List<int>` không được mà phải là `List<Integer>`.
- `Void` là class "giữ chỗ": dùng khi một generic bắt phải ghi kiểu, mà mình muốn nói "không có dữ liệu". Giá trị duy nhất của nó là `null`.
- Service xoá: `void`. Controller trả 204: `ResponseEntity<Void>`.
- So với TypeScript: TS dùng `void` được ở cả hai chỗ (`Promise<void>`). Java tách làm hai.

Ví dụ đời thường: ô "Số con" trong tờ khai bắt buộc phải điền. Không có con thì ghi "0", không được bỏ trống ô.

```mermaid
flowchart LR
    A["Không có dữ liệu trả về"] --> B{"Ở đâu?"}
    B -->|"kiểu trả về của method"| C["void"]
    B -->|"trong < > của generic"| D["Void (chỉ có null)"]
```

</details>

### 39. Gọi `DELETE /tickets/{id}` hai lần với cùng một `id`. Lần 1 và lần 2 nhận status gì? DELETE vẫn được gọi là idempotent, vậy có mâu thuẫn không?

Docs: [MDN: Idempotent](https://developer.mozilla.org/en-US/docs/Glossary/Idempotent) · Từ khoá: `DELETE idempotent 404 second call`

<details><summary>Đáp án</summary>

- Lần 1: tờ có, xoá được: **204**.
- Lần 2: `findById` không thấy: hôm nay **500**, Ngày 4 là **404**.
- Không mâu thuẫn. Idempotent nói về **trạng thái trên server**: gọi 1 lần hay 10 lần thì cuối cùng tờ đó đều không còn. Status trả về được phép khác nhau.
- Vì vậy FE gặp 404 khi xoá thì có thể coi là "đã xoá rồi", không cần báo lỗi to.

Ví dụ đời thường: bấm nút tắt đèn hai lần. Lần đầu đèn tắt, lần sau đèn đã tắt sẵn. Kết quả cuối cùng vẫn là đèn tắt.

```mermaid
sequenceDiagram
    participant C as Client
    participant S as Server
    C->>S: DELETE /tickets/42
    S-->>C: 204 (đã xoá)
    C->>S: DELETE /tickets/42
    S-->>C: 404 (Ngày 4), tờ vẫn không còn
```

</details>
