# Thuật toán tìm đường

Mỗi ô là một đỉnh, mã hóa bằng `row * columns + column`. Các ô kề dọc hoặc ngang tạo cung hai chiều, với chi phí 1 nếu cả hai ô đều đi được. Gọi `V` là số ô, `E` là số cung kề. Mỗi ô có tối đa bốn cung nên `E = O(V)`.

| Thuật toán | Cấu trúc dữ liệu và thứ tự duyệt | Thời gian xấu nhất trên lưới | Bộ nhớ làm việc |
| --- | --- | --- | --- |
| BFS | `ArrayDeque` FIFO, mảng cha đánh dấu ô đã phát hiện | O(V + E) | O(V) |
| Dijkstra | `PriorityQueue` theo chi phí g, mảng khoảng cách và cha | O((V + E) log V) | O(V) |
| A* | `PriorityQueue` theo f = g + h, mảng khoảng cách và cha | O((V + E) log V) | O(V) |
| Repeated A* | Dữ liệu của một lượt A*, tạo mới mỗi lần lập kế hoạch | O((R + 1)(V + E) log V) cho lượt đầu và R lần lập lại | O(V) mỗi lượt |
| D* Lite | Mảng g, rhs, hàng đợi khóa hai thành phần và danh sách phần tử đang hoạt động | Phụ thuộc số cập nhật và thao tác heap ở lượt sửa hiện tại | O(V) cho trạng thái tìm kiếm giữa các lượt |

## BFS, Dijkstra và A*

**BFS** lấy ô từ đầu hàng đợi và thêm ô mới phát hiện vào cuối. Trên lưới đồng chi phí, các ô được duyệt theo lớp khoảng cách, nên lần đầu tới đích cho đường ngắn nhất. BFS dễ triển khai và có chi phí mỗi lượt thấp nhưng có thể mở rộng nhiều ô ở phía xa đích.

**Dijkstra** lấy ô có chi phí tích lũy `g` nhỏ nhất, rồi thử cải thiện chi phí tới từng ô kề. Lý thuyết Dijkstra hỗ trợ chi phí không âm. Lưới hiện tại dùng chi phí cố định bằng 1, nên BFS và Dijkstra tìm được cùng độ dài tối ưu, với chi phí quản lý heap ở Dijkstra.

**A*** dùng khoảng cách Manhattan `h = |row - goalRow| + |col - goalCol|`. Trên lưới bốn hướng đồng chi phí, mỗi bước làm Manhattan thay đổi tối đa 1, nên heuristic nhất quán và không đánh giá quá cao chi phí. Giữa hai ô cùng `f = g + h`, chương trình ưu tiên `g` lớn hơn để hướng về đích. Bản đồ có nhiều chướng ngại có thể buộc A* mở rộng nhiều ô vì Manhattan bỏ qua vật cản.

Dijkstra và A* chia sẻ bước nới lỏng cạnh và dựng đường qua mảng cha. Khi có chi phí tốt hơn, chúng thêm một phần tử mới vào heap. Lúc lấy ra, chúng bỏ phần tử cũ nếu chi phí của nó đã lỗi thời.

## Repeated A* và D* Lite

**Repeated A*** gọi A* từ vị trí hiện tại mỗi khi có một lần thay đổi bản đồ. Ưu điểm là đơn giản và mọi lần tìm được xử lý giống nhau. Khối lượng công việc tìm kiếm được tính lại cho mỗi lần chỉnh sửa, kể cả khi phần bản đồ thay đổi nằm xa đường đi.

**D* Lite** tìm ngược từ đích và lưu hai chi phí cho mỗi ô:

- `g(u)` là chi phí tới đích đã được ghi nhận.
- `rhs(u)` là chi phí một bước nhìn trước, lấy giá trị nhỏ nhất của `c(u,v) + g(v)` trên các ô kề. `rhs(goal) = 0`.
- Khi `g(u) != rhs(u)`, ô cần được xử lý. Khóa ưu tiên theo thứ tự từ điển là `[min(g,rhs) + h(start,u) + km, min(g,rhs)]`. `km` tăng theo Manhattan giữa vị trí lập kế hoạch trước và vị trí mới để cập nhật khóa khi tác tử di chuyển.

Thêm vật cản đổi chi phí cung kề ô đó từ 1 thành vô hạn. Xóa vật cản khôi phục chi phí 1 ở các cung có hai đầu thông thoáng. Chương trình gọi `updateVertex` cho ô vừa sửa và các ô kề, sau đó lan truyền sai lệch qua hàng đợi. Lượt sửa dừng khi vị trí hiện tại đã nhất quán và hàng đợi không còn khóa nhỏ hơn nó. Đường đi chọn ô kế tiếp có `c(u,v) + g(v)` nhỏ nhất, và `g` giảm ở mỗi bước. Nếu chi phí từ vị trí hiện tại vô hạn thì không có đường.

Heap giữ các phần tử đã bị thay thế cho đến khi chúng lên đầu. Mỗi ô trỏ tới phần tử hiện hành, nên phần tử cũ bỏ qua được mà không cần tìm giữa heap. Heap được thu gọn khi vượt quá hai lần số ô để giữ kích thước O(V).

Với `P` thao tác heap và `U` lần cập nhật ô trên lưới bậc tối đa 4, chi phí một lượt sửa xấp xỉ `O(P log V + U + L)`, trong đó `L` là độ dài đường trả về và chi phí thu gọn heap được phân bổ qua các lần thêm. Lượt khởi tạo còn có O(V) chi phí tạo và điền mảng. Khi thay đổi nhỏ, phần lớn chi phí đã tính được tái sử dụng. Khi mất hành lang chính, vùng ảnh hưởng có thể trải rộng. Số ô mở rộng và thời gian thực tế còn phụ thuộc cách xử lý khóa bằng nhau. Ví dụ A* của dự án dùng `g` lớn hơn để đi sâu khi cùng `f`, trong khi D* Lite sử dụng khóa hai thành phần theo thuật toán gốc.

## Phạm vi và nguồn tham khảo

Dự án xử lý vật cản nhị phân, di chuyển bốn hướng, chi phí đồng nhất và cập nhật từng ô. Đổi điểm đích, điểm đầu hoặc thuật toán sẽ khởi tạo lại lượt mô phỏng. Benchmark cấp toàn bộ thông tin chỉnh sửa cho cả hai bộ lập kế hoạch.

- **PathFinding.js** (MIT). Tham khảo cách biểu diễn lưới, lựa chọn heuristic và các bộ tìm kiếm BFS, Dijkstra, A*. [Kho mã nguồn](https://github.com/qiao/PathFinding.js)
- **D* Lite Pathplanner** (MIT). Tham khảo cách một mô phỏng mã nguồn mở truyền thay đổi vật cản tới bộ lập kế hoạch tăng dần. [Kho mã nguồn](https://github.com/Sollimann/Dstar-lite-pathplanner)
- **Sven Koenig và Maxim Likhachev (2002), D* Lite**. Tham khảo thuật toán gốc, đặc biệt Hình 3 về khóa ưu tiên, `UpdateVertex` và điều kiện dừng. [Bài báo AAAI](https://aaai.org/Papers/AAAI/2002/AAAI02-072.pdf)

Mã Java trong dự án được tự triển khai bằng thư viện chuẩn.

