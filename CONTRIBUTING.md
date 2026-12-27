# Quy tắc đóng góp

- Nhánh: `main` (production), `develop` (tích hợp), `feature/<mo-ta>`, `fix/<mo-ta>`.
- Commit theo Conventional Commits: `feat(appointment): ...`, `fix(billing): ...`, `ci:`, `docs:`, `test:`.
- Mọi thay đổi đi qua Pull Request, ít nhất 1 người review, CI xanh mới được merge.
- Không commit `.env`, mật khẩu, token, khoá SSH, dữ liệu người thật.
- Trước khi mở PR: `./gradlew check`.
- Migration đã merge thì không sửa; thêm file `V<n>__...sql` mới, tương thích ngược.
