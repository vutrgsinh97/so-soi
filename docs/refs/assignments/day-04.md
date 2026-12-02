# Đề Ngày 4: Validation và lỗi

Làm hết đề, tự kiểm, commit, rồi mới nhờ review một lần. Đề không có code mẫu. Bí quá 30 phút thì hỏi khái niệm, không xin code.

## Mục tiêu

Dữ liệu sai thì API trả **400** kèm danh sách lỗi. Không thấy tờ thì trả **404**. Mọi lỗi đều đi ra bằng `ApiResponse`, không còn trang lỗi mặc định của Spring, và không còn 500 cho lỗi của client.

## Trước khi code: chốt và ghi lý do

Ghi ngắn vào `docs/notes/log.md`, bằng tiếng Anh. Đây là quyết định của anh, không có đáp án đúng duy nhất.

- [ ] Field nào **bắt buộc** khi tạo tờ, field nào được bỏ trống: `eat`, `drink`, `shortDescription`, `feeling`, `day`, `profileId`.
- [ ] Response lỗi trông thế nào: `errorCode` gồm những giá trị gì (ví dụ cho "không thấy" và "dữ liệu sai"), danh sách lỗi từng field nằm ở đâu (`data`? field mới?).
- [ ] `message` cho response thành công: có cần không, nếu có thì gán bằng cách nào. Thiết kế chung với phần lỗi cho đều tay.

## Yêu cầu

### Validation

- [ ] `feeling` chỉ nhận 0 tới 5.
- [ ] `shortDescription` tối đa 280 ký tự.
- [ ] `day` không được ở tương lai.
- [ ] Các field anh đã chốt là bắt buộc thì không được thiếu.
- [ ] Áp dụng cho cả `POST /tickets` và `PUT /tickets/{id}`. PUT có thêm `version` bắt buộc.
- [ ] Validation nằm ở DTO request, không viết `if` kiểm tay trong service.

### Lỗi tập trung

- [ ] Một class `GlobalExceptionHandler` với `@RestControllerAdvice`.
- [ ] Exception riêng cho ca "không thấy tờ" (và "không thấy profile" khi POST), thay cho `RuntimeException` chung chung. Handler đổi nó thành 404.
- [ ] Lỗi validation thành 400, body có **đủ** các field sai trong một lần, không phải chỉ field đầu tiên.
- [ ] JSON hỏng hoặc sai kiểu (ví dụ `day: "01/11/2026"`, `feeling: "ba"`) thành 400 với message của anh, không để lộ chữ của Jackson.
- [ ] `id` trên đường dẫn không phải UUID (`/tickets/abc`) thành 400.
- [ ] `ApiResponse` có cách tạo response lỗi (theo thiết kế anh đã chốt ở trên). HTTP status và `status` trong body luôn khớp nhau.
- [ ] Lỗi không lường trước (exception khác) vẫn trả 500 qua `ApiResponse`, message chung chung, **không** gửi stack trace hay message gốc ra ngoài. Chi tiết chỉ ghi vào log.

## Ca test Postman

Lưu từng ca vào collection "Sổ Sói", thư mục `Ngày 4`.

| # | Request | Mong đợi |
| --- | --- | --- |
| 1 | `POST` body đủ, đúng | 201, `data` là tờ mới |
| 2 | `POST` `feeling: 9` | 400, lỗi chỉ ra `feeling` |
| 3 | `POST` `shortDescription` 281 ký tự | 400, lỗi chỉ ra `shortDescription` |
| 4 | `POST` `day` là ngày mai | 400, lỗi chỉ ra `day` |
| 5 | `POST` sai cùng lúc `feeling` và `day` | 400, **cả hai** lỗi trong một response |
| 6 | `POST` thiếu một field bắt buộc | 400 |
| 7 | `POST` `day: "01/11/2026"` | 400, message của anh |
| 8 | `POST` `profileId` không tồn tại | 404 |
| 9 | `GET /tickets/{id}` id ngẫu nhiên | 404 |
| 10 | `GET /tickets/abc` | 400 |
| 11 | `PUT` id ngẫu nhiên, body đúng | 404 |
| 12 | `PUT` thiếu `version` | 400 |
| 13 | `DELETE` id ngẫu nhiên | 404 |
| 14 | `DELETE` cùng một tờ hai lần | lần 1: 200, lần 2: 404 |

Mỗi ca: đọc **Status** trước, rồi đọc body. Body lỗi của mọi ca phải cùng một hình dạng.

## Không làm hôm nay

- 409 khi trùng ngày, `version` lệch (để 500 hoặc như hiện tại): Ngày 5.
- Lọc, phân trang: Ngày 6.
- Kiểm profile thuộc account nào: Ngày 11.
- Test tự động: Ngày 12.

## Tự kiểm trước khi nhờ review

- [ ] `./mvnw compile` không lỗi.
- [ ] Chạy đủ 14 ca Postman, kết quả khớp bảng. Ca nào lệch thì ghi vào `### Stuck` trong log.
- [ ] `git diff` đọc lại một lượt: không import thừa, comment khớp code.
- [ ] Commit (có thể nhiều commit nhỏ, mỗi commit một message riêng).
- [ ] Entry `log.md` cho buổi này.

Xong thì nhắn: "Review Ngày 4", kèm khoảng commit (ví dụ `abc123..def456`).

## Đọc thêm

- Validation, khác ràng buộc database: [04 §1](../04-validation-errors.md#1-validation)
- `@RestControllerAdvice`: [04 §2](../04-validation-errors.md#2-xử-lý-lỗi-tập-trung)
- Envelope và quy tắc HTTP status: [03 §6](../03-layers-dto.md#6-lớp-bọc-response-chung-envelope)
- Exception, `throw`, unchecked: [10 §1](../10-java-http-basics.md#1-java)
- 400 khác 404: [10 §2](../10-java-http-basics.md#2-http)
- Lỗi đã gặp ở Ngày 3 liên quan: `mistakes.md` #18, #21, #33, #38.
