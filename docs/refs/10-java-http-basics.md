# Java và HTTP cơ bản

Dùng cho: Ngày 1–6, 10–12

Bảng tra do Claude soạn.

## 1. Java

**Class và object.** Class là bản vẽ, object là cái nhà xây từ bản vẽ đó. Một class tạo được nhiều object.

- **Field**: biến nằm trong class, giữ dữ liệu của object (ví dụ `title`, `pages` của một cuốn sách).
- **Constructor**: hàm đặc biệt, cùng tên class, chạy khi `new`. Dùng để gán giá trị đầu cho field.
- **Method**: hàm nằm trong class, làm một việc với dữ liệu của object.
- **`static`**: thuộc về class, không thuộc object nào. Gọi bằng tên class, không cần `new`.
- **Access modifier**: `private` chỉ class đó thấy, `public` ai cũng thấy. Field thường `private`, method cần gọi từ ngoài thì `public`.

```java
Book b = new Book("Sách A", 120);   // new gọi constructor
int n = b.getPages();               // gọi method
```

**Wrapper và primitive.** `int`, `long`, `boolean` là primitive: nhanh, không thể là `null`. `Integer`, `Long`, `Boolean` là wrapper: là object, được phép `null`. Cột database cho phép trống thì field Java nên dùng wrapper. Xem thêm [00-data-modeling.md, mục 3](00-data-modeling.md#3-kiểu-dữ-liệu).

**Interface và implementation.** Interface chỉ khai báo "làm được gì", class implementation viết "làm thế nào".

```java
interface Greeter { String greet(); }
class VnGreeter implements Greeter { public String greet() { return "Chào"; } }
```

Spring Data JPA khác thường ở chỗ: anh chỉ viết interface Repository, Spring tự sinh phần implementation.

**Generics.** Dấu `<T>` cho biết "chứa kiểu gì". `List<Book>` là danh sách các `Book`. `Optional<Book>` là hộp có thể chứa một `Book` hoặc rỗng, thay cho việc trả `null`.

```java
Optional<Book> found = repo.findById(1L);
Book b = found.orElseThrow();   // rỗng thì ném exception
```

**Tự viết class generic.** Không chỉ dùng `List<T>` có sẵn, anh tự khai báo được class có `<T>`, giống `type Box<T> = { value: T }` trong TypeScript. Ai dùng thì điền kiểu vào: `Box<String>`, `Box<List<Book>>`.

```java
record Box<T>(T value) {}
Box<String> b = new Box<>("hello");   // <> : Java tự đoán T là String
```

**`record`.** Class ngắn gọn, chỉ giữ dữ liệu, field không đổi được. Java tự sinh constructor và getter.

```java
record BookDto(String title, int pages) {}
```

**Exception.** Khi có lỗi, code `throw` một exception. Chỗ khác `try/catch` để bắt và xử lý.

- **Unchecked** (kế thừa `RuntimeException`): không bắt buộc `try/catch`. Hay dùng cho lỗi nghiệp vụ, ví dụ "không tìm thấy".
- **Checked** (ví dụ `IOException`): trình biên dịch bắt buộc `try/catch` hoặc khai báo `throws`.
- Spring có thể gom exception ném ra từ Controller về một chỗ: xem [04-validation-errors.md, mục 2](04-validation-errors.md#2-xử-lý-lỗi-tập-trung).

```java
try { risky(); } catch (IllegalStateException e) { /* xử lý */ }
```

### Từ TypeScript sang Java: mấy chỗ hay hụt

Anh quen TypeScript, nên đặt hai bên cạnh nhau cho dễ nhớ.

**`Optional` hay `List` rỗng?**

| Kết quả | Kiểu trả về | Không có gì thì |
| --- | --- | --- |
| **Một** món, có thể không có (`findById`) | `Optional<Book>` | `Optional` rỗng, gọi `orElseThrow()` để báo lỗi |
| **Nhiều** món (`findAll`) | `List<Book>` | `List` rỗng (`[]`), **không bao giờ** `null` |

Không bọc `Optional<List<...>>`: danh sách rỗng đã tự nói "không có món nào". Giống cái giỏ đi chợ: về tay không thì giỏ vẫn còn, chỉ là rỗng.

**Biến danh sách A thành danh sách B** (giống `arr.map(...)` của TS):

| Cách | Viết thế nào | Dùng khi nào |
| --- | --- | --- |
| Vòng `for` | Tạo `new ArrayList<>()`, lặp, `add` từng món | Mới học, cần debug từng bước, hoặc cần `break` giữa chừng |
| `stream().map()` | `books.stream().map(Book::title).toList()` | Chỉ đổi từng món sang dạng khác, ngắn gọn, giống `.map` của TS |

Khác TS ở chỗ: `List` của Java **không có** `.map` trực tiếp. Phải mở `stream()` trước, `map` xong thì gom lại bằng `toList()`.

**Method reference `::`.** `Book::title` là cách viết ngắn của `b -> b.title()`. Gọi method của chính class đang đứng thì viết `this::tenMethod`.

| TypeScript | Java |
| --- | --- |
| `arr.map(b => b.title)` | `list.stream().map(b -> b.title()).toList()` |
| `type Box<T> = { value: T }` | `record Box<T>(T value) {}` |
| `x ?? defaultValue` | `optional.orElse(defaultValue)` |
| `undefined` / `null` | `null`, hoặc `Optional` rỗng cho giá trị trả về |

Docs: [Java Streams (dev.java)](https://dev.java/learn/api/streams/) · [Optional (Baeldung)](https://www.baeldung.com/java-optional) · [Generics (dev.java)](https://dev.java/learn/generics/)

**Annotation.** Dấu `@` là nhãn dán lên class, field hoặc method để framework biết cách xử lý. Nhãn không tự chạy gì, framework đọc nhãn rồi mới hành động. Ví dụ `@GetMapping` nói "hàm này nhận `GET`". Xem bảng thuật ngữ trong [README.md](README.md).

## 2. HTTP

**Request** gồm 4 phần: method, path, headers, body.

```
POST /books HTTP/1.1
Content-Type: application/json
{"title": "Sách A", "pages": 120}
```

| Method | Dùng để | Idempotent? |
| --- | --- | --- |
| `GET` | Lấy dữ liệu | Có |
| `POST` | Tạo mới | Không (gọi hai lần tạo hai cái) |
| `PUT` | Cập nhật | Có |
| `DELETE` | Xoá | Có |

**Idempotent**: gọi nhiều lần cho kết quả cuối giống gọi một lần.

**Status code** là con số server trả về để báo kết quả:

| Nhóm | Nghĩa | Mã hay gặp |
| --- | --- | --- |
| 2xx | Thành công | `200` OK, `201` Created (tạo xong), `204` No Content (xong, không có body) |
| 4xx | Client gửi sai | `400` dữ liệu sai, `404` không thấy, `409` xung đột (ví dụ trùng) |
| 5xx | Server lỗi | `500` lỗi không lường trước |

**JSON** là chữ có cấu trúc. Object trong `{}`, danh sách trong `[]`, cặp `"khoá": giá trị`.

```json
{"title": "Sách A", "pages": 120, "tags": ["java", "học"]}
```

**Header** là thông tin kèm theo request hoặc response:

- `Content-Type: application/json`: body đang là JSON.
- `Authorization: Bearer <token>`: gửi token để chứng minh mình là ai (xem [06-security-jwt.md](06-security-jwt.md)).

**Path variable và query param:**

- Path variable: một phần của đường dẫn, chỉ định **cái nào**: `GET /books/5` (sách số 5).
- Query param: sau dấu `?`, lọc hoặc chia trang: `GET /books?page=0&size=10`.

## 3. curl

`curl` là lệnh gửi request HTTP từ terminal.

| Cờ | Làm gì |
| --- | --- |
| `-i` | In cả status và header của response |
| `-X <METHOD>` | Chọn method (`GET`, `POST`, `PUT`, `DELETE`) |
| `-H "..."` | Thêm header |
| `-d '...'` | Gửi body (có `-d` thì curl tự dùng `POST`) |

```bash
curl -i http://localhost:8080/books/1
curl -i -X POST http://localhost:8080/books -H "Content-Type: application/json" \
  -d '{"title": "Sách A", "pages": 120}'
```

Đọc dòng đầu của kết quả (ví dụ `HTTP/1.1 201`) để biết status trước khi đọc body.

## 4. Postman

Postman là app gửi request HTTP có giao diện. Làm cùng việc với `curl`, nhưng lưu lại được request để chạy lại.

| Thao tác | Làm ở đâu |
| --- | --- |
| Tạo **collection** (thư mục chứa request), ví dụ "Books" | Sidebar → Collections → `+` |
| Tạo **environment** với biến `baseUrl` = `http://localhost:8080` | Sidebar → Environments; chọn environment ở góc trên bên phải |
| Dùng biến trong URL | `{{baseUrl}}/books/1` |
| Chọn method | Ô bên trái thanh URL (`GET`, `POST`, `PUT`, `DELETE`) |
| Gửi body JSON | Tab Body → raw → chọn JSON (Postman tự thêm `Content-Type: application/json`) |
| Thêm header | Tab Headers, ví dụ `Authorization` = `Bearer <token>` |
| Đọc kết quả | Góc phải phía trên khung response: **Status**, thời gian, kích thước; dưới là Body và Headers |
| Lưu request | `Ctrl/Cmd + S`, đặt tên theo endpoint, ví dụ `POST /books` |

Ví dụ: tạo sách

- Method `POST`, URL `{{baseUrl}}/books`
- Body → raw → JSON: `{"title": "Sách A", "pages": 120}`
- Gửi, thấy Status `201 Created` và body có `id` mới

So với `curl` ở §3: cùng một request, `-X POST` là ô method, `-H` là tab Headers, `-d` là tab Body, `-i` là phần Status và Headers của response.

Mẹo: Postman có nút **Code** (`</>`) để xem request hiện tại dưới dạng lệnh `curl`. Dùng nó để tập đọc `curl`.

## 5. Link

- [Java tutorial (dev.java)](https://dev.java/learn/)
- [MDN: HTTP overview](https://developer.mozilla.org/en-US/docs/Web/HTTP/Overview)
- [MDN: HTTP status codes](https://developer.mozilla.org/en-US/docs/Web/HTTP/Status)
- [curl man page](https://curl.se/docs/manpage.html)
- [Postman: Send your first request](https://learning.postman.com/docs/getting-started/first-steps/sending-the-first-request/)
- [Postman: Variables](https://learning.postman.com/docs/sending-requests/variables/variables/)
