# TravelMate — Quy trình GitHub Issues và AI

Áp dụng cho 13 user stories của [TravelMate](https://github.com/Duc-Debug/TravelMate/issues). Mỗi issue có một người chịu trách nhiệm và một người review PR. Nếu giao việc cho AI, người phụ trách vẫn kiểm tra kết quả theo từng tiêu chí chấp nhận (AC).

## 1. Đọc issue và xác nhận phạm vi

`US-04` là mã backlog. `#4` trong các lệnh dưới đây là số issue minh họa. Lấy số thực tế trên GitHub trước khi thao tác.

```powershell
$repo = 'Duc-Debug/TravelMate'
$issueNumber = 4

gh issue view $issueNumber --repo $repo --json number,title,state,assignees,body,comments,url
git status --short --branch
git branch --show-current
git diff --stat
git diff --cached --stat
```

Đọc User Story, checklist AC và các bình luận đã thống nhất. Kiểm tra issue còn mở, phụ thuộc đã sẵn sàng và ai đang làm. Nếu cần thay đổi AC, trao đổi với người phụ trách trước khi triển khai phần bị ảnh hưởng. Người nhận việc chuyển issue sang **In progress** trên Project nếu nhóm đang dùng board. [GitHub CLI — gh issue view](https://cli.github.com/manual/gh_issue_view)

## 2. Gợi ý hoặc tạo nhánh

Chọn tiền tố theo loại công việc, ví dụ `feature/us-04-authentication`, `fix/session-expiry`, `docs/update-readme` hoặc `chore/update-issue-script`. CI cũng chấp nhận `hotfix/`, `refactor/`, `test/`, `ci/`, `build/`, `perf/`, `style/` và `revert/` cho PR vào `develop`. Khi chỉ được nhờ kiểm tra hoặc gợi ý, AI báo nhánh hiện tại và tên nhánh đề xuất. Khi đã nhận triển khai trên nhánh mới, tạo nhánh từ `origin/develop` sau khi kiểm tra cây làm việc.

```powershell
git fetch origin develop
git switch -c feature/us-04-authentication origin/develop
```

Chạy lệnh tạo nhánh khi cây làm việc sạch. Nếu nhánh của issue đã tồn tại, kiểm tra lịch sử và dùng lại nhánh phù hợp. Nếu đang có thay đổi chưa commit, xác định chúng thuộc issue nào trước khi chuyển nhánh.

## 3. Kiểm tra và commit

So từng AC với hành vi đã triển khai. Chạy lệnh liên quan theo [README](../README.md). Với backend, dùng `mvn test` trong `backend/` nếu có bộ test. Với frontend, dùng `npm run build` trong `frontend/`. Ghi rõ ca nào đã xác minh và điểm nào còn cần thử.

```powershell
git status --short
git diff --check
git diff
git add -p
git diff --cached --check
git diff --cached --stat
git commit -m "feat(auth): implement account access for US-04"
```

`git add -p` dùng để chọn từng phần thay đổi ở tệp đã được Git theo dõi. Với tệp mới, dùng `git add --` kèm đúng đường dẫn tệp. Đọc phần đã stage trước khi commit để kiểm tra nội dung thuộc issue. Khi AI được yêu cầu commit, kết quả bàn giao gồm tên nhánh, mã commit và kết quả kiểm tra.

## 4. Gán issue cho AI

### GitHub Copilot cloud agent

Trên GitHub, mở issue, chọn **Assignees → Copilot**, đọc lại phạm vi và chọn **Assign**. Nhóm có thể ghi thêm mô tả về tệp liên quan và cách kiểm thử. Cách này cần quyền phù hợp và Copilot cloud agent khả dụng trong repo. GitHub sẽ tạo PR để nhóm review. [Gán issue cho Copilot](https://docs.github.com/en/copilot/how-tos/copilot-on-github/use-copilot-agents/kick-off-a-task)

Trên PowerShell, dùng số issue đã xác minh ở bước 1.

```powershell
gh issue edit $issueNumber --repo $repo --add-assignee '@copilot'
gh issue view $issueNumber --repo $repo --json number,title,assignees,url
```

Với lựa chọn gán cho người dùng, thay `@copilot` bằng GitHub username. Có thể dùng `@me` để tự nhận issue. [GitHub CLI — gh issue edit](https://cli.github.com/manual/gh_issue_edit)

### Giao việc cho AI trong workspace

Người phụ trách vẫn đứng tên issue. Đưa cho AI URL hoặc số issue, mục tiêu và hành động Git được phép. AI dùng [AGENTS.md](../AGENTS.md) làm hướng dẫn trong repo.

> Đọc issue GitHub #4 của Duc-Debug/TravelMate, gồm mô tả và các bình luận. Đối chiếu AC với mã nguồn. Đề xuất nhánh, kế hoạch triển khai và cách kiểm tra từng AC.

> Triển khai issue GitHub #4 trên một nhánh riêng. Kiểm tra các AC, review diff và tạo commit local. Trả lại tên nhánh, mã commit và kết quả kiểm tra.

## 5. Review và bàn giao

- PR ghi nội dung thay đổi, kết quả kiểm tra và số issue cần liên kết.
- Với PR hoàn thành toàn bộ issue, thêm `Closes #4` vào mô tả PR và dùng số issue thực tế. GitHub đóng issue khi PR được merge vào nhánh mặc định. Với PR làm một phần công việc, dùng `Related to #4`. [Liên kết PR với issue](https://docs.github.com/en/issues/tracking-your-work-with-issues/using-issues/linking-a-pull-request-to-an-issue)
- Người review đối chiếu diff với từng AC và kiểm tra cả trường hợp thành công lẫn trường hợp lỗi. Với US-04, xác minh riêng luồng đăng ký, đăng nhập, đăng xuất và giới hạn quyền truy cập.
- Mở PR tính năng vào `develop` và mở PR từ `develop` khi đưa code lên `main`. Đồng bộ với nhánh đích và đợi `Branch Flow`, `Backend` và `Frontend` đều xanh trước khi merge.
- Chuyển **Done** khi các AC đã được xác minh và PR đã merge. GitHub tự đóng issue bằng từ khóa `Closes` khi PR được merge vào nhánh mặc định. Nếu nhóm chốt issue ngay sau khi merge vào `develop`, cập nhật trạng thái issue tại thời điểm đó.
