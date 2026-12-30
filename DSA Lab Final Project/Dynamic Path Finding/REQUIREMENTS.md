# Yêu cầu môi trường

| Thành phần | Yêu cầu |
| --- | --- |
| Java | JDK 17 trở lên, gồm `java` và `javac`. Máy phát triển đã kiểm tra bằng Microsoft OpenJDK 21. |
| Giao diện | Môi trường desktop để chạy Java Swing. Kiểm thử và benchmark chạy được từ dòng lệnh. |
| Thư viện | Java SE chuẩn, gồm Swing, Collections và I/O. |
| Quyền ghi | Quyền tạo thư mục `out/` khi biên dịch và `results/` khi xuất benchmark. |

## Cài trên máy Windows khác

1. Cài JDK 17 hoặc 21 phù hợp với kiến trúc máy. [Microsoft Build of OpenJDK](https://learn.microsoft.com/java/openjdk/download)
2. Đặt `JAVA_HOME` trỏ đến thư mục gốc JDK hoặc thêm thư mục `bin` của JDK vào `PATH`. Mở lại terminal sau khi thay đổi.
3. Từ thư mục dự án, chạy `.\run-demo.cmd` trong PowerShell hoặc mở tệp `run-demo.cmd` bằng File Explorer.

```powershell
.\run-demo.cmd
.\run-demo.cmd --test
.\run-demo.cmd --benchmark
```

Tệp chạy tự biên dịch mã nguồn rồi mở giao diện hoặc chạy chế độ được chọn. Tệp ưu tiên JDK cài riêng cho demo tại `%LOCALAPPDATA%\Programs\dsa-java\jdk` nếu có, sau đó tìm JDK theo `JAVA_HOME` và `PATH`.

## Biên dịch trên macOS hoặc Linux

Sau khi cài JDK, mở terminal tại thư mục dự án và chạy:

```sh
mkdir -p out
javac --release 17 -encoding UTF-8 -sourcepath src -d out src/Main.java
java -cp out Main
```

Thêm `--test` hoặc `--benchmark` sau `Main` để chạy từ dòng lệnh.
