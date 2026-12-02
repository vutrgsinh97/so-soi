# Chia tầng và DTO

Dùng cho: Ngày 3 (CRUD theo tầng).

## 1. Ba tầng

Code được chia thành 3 tầng, mỗi tầng một việc:

1. **Controller**: nhận request, đọc tham số, trả response. Không chứa logic nghiệp vụ.
2. **Service**: chứa logic nghiệp vụ, ví dụ "mỗi profile chỉ có một tờ một ngày".
3. **Repository**: chỉ đọc và ghi database.

## 2. DTO

**DTO** (Data Transfer Object) là class dùng riêng để nhận và trả dữ liệu qua API. Vì sao không trả thẳng Entity?

- Tránh lộ dữ liệu nhạy cảm, ví dụ trả cả field `passwordHash` của Account.
- Tránh lỗi vòng lặp JSON khi hai Entity tham chiếu lẫn nhau.
- Đổi cấu trúc database không làm vỡ API mà frontend đang dùng.

Thường có 2 loại: `TicketRequest` (dữ liệu client gửi lên) và `TicketResponse` (dữ liệu trả về). Với Java 17+, dùng `record` cho DTO rất gọn.

## 3. Quy ước REST cơ bản

- `GET /tickets`: lấy danh sách.
- `GET /tickets/{id}`: lấy một cái.
- `POST /tickets`: tạo mới, trả 201 (cách trả: §5).
- `PUT /tickets/{id}`: cập nhật.
- `DELETE /tickets/{id}`: xoá, trả 204.

Docs: [Building REST services with Spring](https://spring.io/guides/tutorials/rest/) · [Entity vs DTO](https://www.baeldung.com/java-entity-vs-dto).

## 4. Tự hỏi trước khi làm endpoint

Chọn cái nào trước:
1. Cái nào **tạo** dữ liệu, cái nào **cần** dữ liệu có sẵn? Làm cái tạo trước.
2. Làm xong kiểm bằng gì (`curl`, `psql`)? Chưa trả lời được thì chưa phải bước tiếp theo.
3. Bước nhỏ nhất chạy được: đi trọn một đường request → DB → response, không làm rộng cả một tầng.

Làm một endpoint:
4. Vào là gì, ra là gì: method, URL, body, status trả về.
5. Mỗi field của Entity do ai lo: client gửi, server tự tính, hay DB/Hibernate tự sinh?
6. Mỗi tầng đổi dữ liệu thế nào: DTO → Entity → lưu → Entity → Response DTO.
7. Cái gì có thể sai (không thấy, trùng, sai dữ liệu)? Ghi ra trước, xử lý sau.

## 5. Controller nhận dữ liệu và trả status

### Dữ liệu vào từ 3 chỗ

| Annotation | Lấy từ đâu | Ví dụ |
| --- | --- | --- |
| `@PathVariable` | Một đoạn trong đường dẫn | `id` trong `GET /tickets/{id}` |
| `@RequestParam` | Query param sau dấu `?` | `from` trong `GET /tickets?from=2026-11-01` |
| `@RequestBody` | Body JSON của request | `CreateTicketRequest` trong `POST /tickets` |

Với `@RequestBody`, Spring dùng thư viện **Jackson** để đọc JSON rồi tạo ra record. Tên key trong JSON phải khớp với tên field của record (`shortDescription`, không phải `short_description`).

Bẫy hay gặp: **quên `@RequestBody`** thì Spring **không báo lỗi**. Nó cố đọc từng field từ query param, không thấy nên để `null` hết. Thấy mọi field đều `null` thì kiểm tra annotation này trước.

### Trả status khác 200

Mặc định method trong `@RestController` chạy xong thì trả **200**. Muốn trả status khác:

| Cách | Dùng khi nào |
| --- | --- |
| Gắn `@ResponseStatus(HttpStatus.CREATED)` lên method | Status luôn cố định, ví dụ `POST` lúc nào cũng 201, `DELETE` lúc nào cũng 204 |
| Trả về `ResponseEntity<T>`, tự chọn status, header, body | Status thay đổi tuỳ trường hợp, hoặc cần thêm header (ví dụ `Location` trỏ tới tờ vừa tạo) |

### Controller lấy Service bằng cách nào

Không `new TicketService()`. Khai báo một field `private final TicketService ticketService;` và một constructor nhận nó vào, Spring sẽ tự đưa bean vào (constructor injection). Lombok `@RequiredArgsConstructor` sinh constructor đó giúp mình.

Docs: [@RequestBody](https://docs.spring.io/spring-framework/reference/web/webmvc/mvc-controller/ann-methods/requestbody.html) · [ResponseEntity](https://docs.spring.io/spring-framework/reference/web/webmvc/mvc-controller/ann-methods/responseentity.html) · [Method arguments](https://docs.spring.io/spring-framework/reference/web/webmvc/mvc-controller/ann-methods/arguments.html)

## 6. Lớp bọc response chung (envelope)

Anh đã chốt (2026-12-01): mọi API trả cùng một dạng, ví dụ `{ success, code, message, data }`, để FE cấu hình axios một chỗ.

**Luật giữ nguyên:** có lớp bọc rồi, **HTTP status vẫn phải đúng**. Không thấy tờ thì status 404 kèm `success: false`, không trả 200 rồi ghi lỗi trong body. Postman, browser, cache và axios đều đọc status trước.

**Tự hỏi trước khi thiết kế** (anh trả lời, chưa có đáp án ở đây):

1. **`code`** là HTTP status (200, 404) hay mã riêng của app (ví dụ `TICKET_NOT_FOUND`)? Nếu là HTTP status thì nó có trùng với status thật không? `success` có suy ra được từ status không?
2. **Một class cho mọi kiểu `data`:** lúc `data` là một `TicketResponse`, lúc là `List<TicketResponse>`. Làm sao một class dùng được cho cả hai? Xem "Tự viết class generic" ở [10 §1](10-java-http-basics.md#1-java).
3. **Bọc ở tầng nào:** controller hay service? Service có nên biết gì về HTTP không? Xem lại việc của từng tầng ở [§1](#1-ba-tầng).

Ca lỗi (404, 400, 409) sẽ dùng lại chính lớp bọc này ở Ngày 4, qua `GlobalExceptionHandler`: [04 §2](04-validation-errors.md#2-xử-lý-lỗi-tập-trung).
