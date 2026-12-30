# Dynamic Pathfinding in Complex Environments

Đồ án Cấu trúc dữ liệu và Giải thuật mô phỏng tìm đường trên lưới 2D bằng Java Swing. Lưới mặc định 30 × 30, đi bốn hướng và mỗi bước có chi phí 1. Chọn BFS, Dijkstra, A*, Repeated A* hoặc D* Lite để quan sát đường ngắn nhất, vùng tìm kiếm và cách tác tử phản ứng khi bản đồ thay đổi.

## Cài đặt và chạy

Cần **JDK 17 trở lên** và môi trường đồ họa để mở Swing. Xem [REQUIREMENTS.md](REQUIREMENTS.md) để cài JDK trên máy khác.

Trên Windows, mở `run-demo.cmd` hoặc chạy trong PowerShell:

```powershell
Set-Location D:/dsa
.\run-demo.cmd
```

Nếu muốn tự biên dịch với `javac` trên `PATH`, chạy từ thư mục dự án:

```powershell
New-Item -ItemType Directory -Force out | Out-Null
$sources = @(Get-ChildItem -Path src -Recurse -Filter '*.java' | ForEach-Object FullName)
javac --release 17 -encoding UTF-8 -d out $sources
java -cp out Main
```

## Sử dụng mô phỏng

1. Chọn thuật toán ở **Algorithm**. Trong **Mouse mode**, chọn **Set start** hoặc **Set goal**, rồi bấm vào ô cần đặt.
2. Chọn **Obstacles**. Bấm hoặc kéo chuột trái để đặt vật cản, dùng chuột phải để xóa. **Random obstacles** tạo bản đồ ngẫu nhiên với xác suất đặt vật cản 25% cho mỗi ô hợp lệ.
3. Bấm **Run search** để chạy từ điểm đầu, hoặc **Start moving** để tác tử đi trên đường đã tính. **Pause movement** tạm dừng. Thanh **Steps/s** chỉnh tốc độ.
4. Khi bản đồ đã có kết quả tìm kiếm, mỗi lần đổi vật cản sẽ lập kế hoạch lại từ vị trí hiện tại, kể cả khi đang tạm dừng. Nếu mất đường trong lúc đang chạy, tác tử chờ và tự đi tiếp khi đường mở lại.
5. **Reset simulation** đưa tác tử về điểm đầu, xóa đường và số liệu, giữ vật cản. **Clear map** cũng xóa vật cản.

Ô xanh lá là điểm đầu, đỏ là đích, xám đậm là vật cản, xanh dương là ô đã mở rộng, vàng là đường còn lại và cam là tác tử. Ô đích được tô đỏ khi hai đầu mút trùng nhau.

Khung chỉ số hiển thị thời gian, số lần mở rộng và độ dài đường của lượt tìm kiếm gần nhất, cộng với tổng số lần và tổng thời gian lập lại kế hoạch từ lúc bắt đầu lượt mô phỏng. Độ dài tính theo số bước. Một ô D* Lite có thể được mở rộng nhiều lần trong cùng một lượt sửa đường và mỗi lần được tính vào chỉ số. Thời gian đo bằng `System.nanoTime()`, gồm xử lý tìm kiếm và dựng đường, tách khỏi thao tác sửa lưới, đóng gói kết quả bất biến, ghi CSV, vẽ và hoạt ảnh.

## Kiểm thử và benchmark

Trên Windows, tệp chạy sẽ tự biên dịch trước:

```powershell
.\run-demo.cmd --test
.\run-demo.cmd --benchmark
# Đường dẫn CSV tùy chọn
.\run-demo.cmd --benchmark results/experiment.csv
```

- Kiểm thử xác nhận điểm đầu trùng đích, đích bị chặn, bản đồ trống, nhiều đường tối ưu, hành lang hẹp, tác tử chờ rồi đi tiếp và đến đích. Các lượt sửa bản đồ của D* Lite được đối chiếu với A* chạy mới bằng độ dài đường và kiểm tra từng bước đi.
- Benchmark chạy trên lưới 30, 50, 100 và 200 ô mỗi chiều. BFS, Dijkstra và A* chạy trên bản đồ trống, ngẫu nhiên, tường dạng mê cung và bản đồ bị chia cắt. Repeated A* và D* Lite chạy trên bản đồ thêm và xóa vật cản.
- Hai bộ lập kế hoạch động nhận cùng bản đồ đầu, cùng tám thay đổi và cùng dãy vị trí liền kề của tác tử. Bước chỉnh sửa đầu tiên đóng hoặc mở một lối tắt. So sánh theo từng bước để kiểm soát khác biệt do hai thuật toán chọn những đường tối ưu khác nhau.
- Mỗi kịch bản có seed `20261225 + kích thước lưới`, chạy khởi động một lượt, sau đó ghi ba lượt đo và thay đổi thứ tự thuật toán giữa các lượt.
- [CSV mặc định](results/benchmark.csv) ghi một dòng cho mỗi lần tìm đường. `initial` là lượt đầu, `replan` là lượt sau chỉnh sửa. `path_length = -1` nghĩa là không có đường. `total_replanning_ms` cộng dồn thời gian từ bước chỉnh sửa đầu tiên và chỉ tính các lượt `replan`.

Thời gian tuyệt đối phụ thuộc JVM, phần cứng và tải hệ thống. Nên xem cả số lần mở rộng, thời gian và hai kịch bản động khi đánh giá.

### Kết quả của lần chạy đi kèm

Các thuật toán cho cùng độ dài tối ưu trong 264 nhóm so sánh. Bảng cộng các lượt lập lại kế hoạch trên bốn kích thước và ba lượt đo, tính riêng mỗi kịch bản động.

| Kịch bản | Lượt mở rộng Repeated A* | Lượt mở rộng D* Lite | Thời gian Repeated A* (ms) | Thời gian D* Lite (ms) |
| --- | ---: | ---: | ---: | ---: |
| Thêm vật cản | 648.294 | 158.025 | 134,561 | 48,297 |
| Xóa vật cản | 8.688 | 570 | 4,487 | 0,456 |

Cả hai kịch bản đều ghi nhận D* Lite mở rộng ít ô hơn và dùng ít thời gian hơn khi lập lại kế hoạch. Lượt lập kế hoạch ban đầu có số liệu riêng trong CSV.

## Cấu trúc và tài liệu

- `src/model`, `src/algorithms` chứa lưới, kết quả và năm thuật toán.
- `src/gui`, `src/simulation` chứa giao diện Swing và mô phỏng.
- `src/evaluation` chứa kiểm thử và benchmark.
- [ALGORITHMS.md](ALGORITHMS.md) giải thích cấu trúc dữ liệu, độ phức tạp và nguồn tham khảo.

