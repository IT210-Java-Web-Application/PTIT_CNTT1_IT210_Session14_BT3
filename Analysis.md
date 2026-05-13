# Phần 1 - Phân Tích Transaction & Concurrency Trong Hibernate

## 1. Bối cảnh nghiệp vụ

Rikkei Store tổ chức Flash Sale cho sản phẩm iPhone 15 với số lượng cực kỳ giới hạn:

- Chỉ còn **5 sản phẩm** trong kho

Khi khách hàng nhấn `"Mua ngay"`:

1. Hệ thống phải kiểm tra tồn kho
2. Nếu còn hàng → Trừ stock ngay lập tức
3. Nếu hết hàng → Thông báo `"Hết hàng"`

---

## 2. Vấn đề nguy hiểm

Trong môi trường nhiều người dùng:

- Nhiều khách hàng có thể mua cùng lúc
- Các Thread đồng thời đọc cùng một stock

Ví dụ:

| Thread | Stock đọc được |
|---|---|
| User A | 5 |
| User B | 5 |
| User C | 5 |

Nếu xử lý không đúng, cả 10 người đều mua thành công mặc dù kho chỉ còn 5 sản phẩm.

> Đây gọi là **Over-selling (Bán vượt tồn kho)**.

---

## 3. Đoạn code nguy hiểm hiện tại

```java
public void buyProduct(Long productId) {

    Session session = HibernateUtils
            .getSessionFactory()
            .openSession();

    try {

        Product product = session.get(
                Product.class,
                productId
        );

        if (product.getStock() <= 0) {
            System.out.println("Hết hàng");
            return;
        }

        // Giả lập delay
        Thread.sleep(3000);

        product.setStock(
                product.getStock() - 1
        );

        session.update(product);

        System.out.println("Mua thành công");

    } catch (Exception e) {

        System.out.println("Lỗi: " + e.getMessage());

    } finally {
        session.close();
    }
}
```

---

## 4. Trace luồng xử lý gây lỗi

### Bước 1 — User A đọc stock

```java
Product product = session.get(...);
```

Stock hiện tại: `5`

### Bước 2 — User B đọc stock gần như cùng lúc

Do chưa có Lock, User B cũng đọc được: `5`

### Bước 3 — Delay xử lý

```java
Thread.sleep(3000);
```

> Trong thời gian này, nhiều Thread khác tiếp tục đọc cùng stock.

### Bước 4 — Các Thread cùng trừ stock

Mỗi Thread đều thực hiện:

```java
product.setStock(product.getStock() - 1);
```

Kết quả:

- Nhiều giao dịch cùng thành công
- Stock có thể âm
- Bán vượt số lượng thực tế

---

## 5. Nguyên nhân gốc rễ

**Hệ thống đang thiếu Concurrency Control.** Cụ thể:

- Không có Lock
- Không có Isolation Level
- Không có Version Control

---

## 6. Rủi ro thực tế

Nếu xảy ra trong production:

- Bán vượt tồn kho
- Khách thanh toán nhưng không còn hàng
- Sai dữ liệu kho
- Khiếu nại khách hàng
- Hoàn tiền hàng loạt
- Mất uy tín hệ thống

---

## 7. Giải pháp đúng

Có 2 hướng xử lý phổ biến:

### Cách 1 — Pessimistic Lock

Khoá dữ liệu ngay khi đọc:

```java
LockMode.PESSIMISTIC_WRITE
```

Ý nghĩa:

- Thread khác phải chờ
- Không được sửa cùng lúc

### Cách 2 — Optimistic Lock

Sử dụng annotation `@Version`. Hibernate sẽ:

- Kiểm tra version trước khi update
- Nếu dữ liệu đã bị người khác sửa → ném `OptimisticLockException`

---

## 8. Giải pháp bài này sử dụng

Bài này sử dụng **Pessimistic Lock** vì:

- Dễ hiểu
- Dễ demo race condition
- Đảm bảo an toàn tuyệt đối cho stock

---

## 9. Logic xử lý chuẩn

```
1. Begin Transaction
2. Lock Product
3. Kiểm tra stock
4. Trừ stock
5. Commit
6. Release Lock

Nếu lỗi → rollback()
```

---

## 10. Kết luận

Bài toán này minh hoạ **Concurrency trong hệ thống nhiều người dùng**.

Nếu không có Lock, nhiều Thread sẽ thao tác cùng lúc và gây sai dữ liệu nghiêm trọng.

**Giải pháp bắt buộc:**

- Dùng Transaction
- Kết hợp Pessimistic Lock hoặc Optimistic Lock
- Đảm bảo dữ liệu nhất quán trong môi trường concurrent