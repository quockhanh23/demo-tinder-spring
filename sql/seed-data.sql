-- =====================================================================
--  Dữ liệu mẫu cho demo-tinder-spring (MySQL, database: demo_tinder)
--
--  Cách dùng:
--    1. Chạy app 1 lần để Hibernate (ddl-auto=update) tạo bảng.
--    2. Chạy file này:  mysql -u root -p demo_tinder < sql/seed-data.sql
--
--  LƯU Ý: file sẽ XOÁ TOÀN BỘ dữ liệu cũ trong các bảng rồi nạp lại.
--  Mật khẩu (lưu dạng băm BCrypt):
--    admin / admin123      các user còn lại / 123456
--
--  Enum lưu dạng chữ: user.status = ACTIVE / INACTIVE / BANED / DELETED,
--                     block.status = BLOCKED / UN_BLOCK
--
--  KỊCH BẢN TEST (mở 2 trình duyệt / 1 tab ẩn danh để test realtime giữa 2 người)
--    Đăng nhập / khoá  : spammer (11) bị khoá -> không đăng nhập được
--                        hongnhung (22) tạm ẩn -> đăng nhập được, không hiện ở Khám phá của ai
--    Khám phá + lọc    : minhanh (2) lọc nữ 20-30 tuổi -> không thấy admin, người đã match (thuha),
--                        người bị khoá / tạm ẩn, người ngoài khoảng tuổi
--    Hoàn tác          : minhanh quẹt bỏ qua / thích ở Khám phá rồi bấm nút hoàn tác
--    Match (toast)     : thuha (12) ở Khám phá bấm Hoàn tác (đã bỏ qua vanhung từ trước) -> hiện lại vanhung (7),
--                        bấm Thích -> match ngay (vanhung đã thích thuha)
--                        hoặc minhanh vào Match > "Thả tim", thích thanhtam (17) -> match
--    Chat / Đã xem     : minhanh <-> thuha (đã match, minhanh có 1 tin chưa đọc)
--    Online            : minhanh và thuha cùng đăng nhập -> khung chat hiện "Đang hoạt động"
--    Thả tim (toast)   : bichngoc (19) đang online, minhanh vào hồ sơ bichngoc bấm thả tim (chưa match mới thả tim được)
--    Bỏ match          : giabao (10) - bichngoc (19) đã bỏ match -> không nhắn tin được nữa
--    Chặn              : thuytrang (21) đã chặn spammer (11)
--    Admin             : admin / admin123 -> thống kê, 2 báo cáo chờ xử lý (về vanhung, quynhanh)
-- =====================================================================

SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

TRUNCATE TABLE user_role;
TRUNCATE TABLE chat_message;
TRUNCATE TABLE conversation;
TRUNCATE TABLE matches;
TRUNCATE TABLE like_user;
TRUNCATE TABLE dislike_user;
TRUNCATE TABLE drop_heart_message;
TRUNCATE TABLE block;
TRUNCATE TABLE report;
TRUNCATE TABLE image;
TRUNCATE TABLE setting;
TRUNCATE TABLE history_login;
TRUNCATE TABLE auth_token;
TRUNCATE TABLE `user`;
TRUNCATE TABLE role;

SET FOREIGN_KEY_CHECKS = 1;

-- ---------------------------------------------------------------------
-- ROLE
-- ---------------------------------------------------------------------
INSERT INTO role (id, name, created_at, updated_at) VALUES
(1, 'ADMIN', '2026-01-01 08:00:00', NULL),
(2, 'USER',  '2026-01-01 08:00:00', NULL);

-- ---------------------------------------------------------------------
-- USER  (1 admin + 10 nam + 11 nữ; user 11 bị khoá BANED, user 22 tạm ẩn INACTIVE)
-- ---------------------------------------------------------------------
INSERT INTO `user` (id, username, password, full_name, date_of_bird, avatar, cover_image,
                    created_at, updated_at, status, gender, bio,
                    province_id, district_id, ward_id, address,
                    education_level, smoke, drink_alcohol) VALUES
(1,  'admin',    '$2a$10$rCpjdhV9SEoxCoWD6uMQFu6kIHBJvhDWxJjcTh/eSEVGEvUuPxj8u', 'Administrator',     NULL,         NULL, NULL, '2026-01-01 08:00:00', NULL, 'ACTIVE', NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL),
-- Nam
(2,  'minhanh',  '$2a$10$S.Tq3GEgeQencE1bRe7RXO4sYH5KkaVFyt9X1sbi1kVSNKK25e/tu', 'Nguyễn Minh Anh',    '1998-03-12', 'https://i.pravatar.cc/400?img=11', 'https://picsum.photos/seed/cover2/1200/400',  '2026-02-01 09:00:00', NULL, 'ACTIVE', 'MALE', 'Thích du lịch bụi và chụp ảnh phong cảnh.',      '01', '005', NULL, 'Cầu Giấy, Hà Nội',        'UNIVERSITY',  'NO',        'SOMETIMES'),
(3,  'quanghuy', '$2a$10$S.Tq3GEgeQencE1bRe7RXO4sYH5KkaVFyt9X1sbi1kVSNKK25e/tu', 'Trần Quang Huy',     '1996-07-25', 'https://i.pravatar.cc/400?img=12', 'https://picsum.photos/seed/cover3/1200/400',  '2026-02-02 10:15:00', NULL, 'ACTIVE', 'MALE', 'Dev Java, mê cà phê và bóng đá.',                '01', '006', NULL, 'Đống Đa, Hà Nội',         'UNIVERSITY',  'NO',        'NO'),
(4,  'ducthang', '$2a$10$S.Tq3GEgeQencE1bRe7RXO4sYH5KkaVFyt9X1sbi1kVSNKK25e/tu', 'Lê Đức Thắng',       '1995-11-02', 'https://i.pravatar.cc/400?img=13', 'https://picsum.photos/seed/cover4/1200/400',  '2026-02-03 14:20:00', NULL, 'ACTIVE', 'MALE', 'Gym 5 buổi/tuần, nấu ăn cũng tạm ổn.',           '79', '760', NULL, 'Quận 1, TP. Hồ Chí Minh', 'POSTGRADUATE',  'NO',        'SOMETIMES'),
(5,  'hoanglong','$2a$10$S.Tq3GEgeQencE1bRe7RXO4sYH5KkaVFyt9X1sbi1kVSNKK25e/tu', 'Phạm Hoàng Long',    '1999-01-19', 'https://i.pravatar.cc/400?img=14', 'https://picsum.photos/seed/cover5/1200/400',  '2026-02-04 08:45:00', NULL, 'ACTIVE', 'MALE', 'Chơi guitar, hay đi cắm trại cuối tuần.',        '79', '770', NULL, 'Quận 3, TP. Hồ Chí Minh', 'COLLEGE', 'SOMETIMES', 'YES'),
(6,  'tuankiet', '$2a$10$S.Tq3GEgeQencE1bRe7RXO4sYH5KkaVFyt9X1sbi1kVSNKK25e/tu', 'Võ Tuấn Kiệt',       '2000-05-30', 'https://i.pravatar.cc/400?img=15', 'https://picsum.photos/seed/cover6/1200/400',  '2026-02-05 19:30:00', NULL, 'ACTIVE', 'MALE', 'Sinh viên năm cuối, thích đọc sách.',            '48', '492', NULL, 'Hải Châu, Đà Nẵng',       'UNIVERSITY',  'NO',        'NO'),
(7,  'vanhung',  '$2a$10$S.Tq3GEgeQencE1bRe7RXO4sYH5KkaVFyt9X1sbi1kVSNKK25e/tu', 'Đặng Văn Hùng',      '1994-09-08', 'https://i.pravatar.cc/400?img=33', 'https://picsum.photos/seed/cover7/1200/400',  '2026-02-06 11:00:00', NULL, 'ACTIVE', 'MALE', 'Kỹ sư xây dựng, thích leo núi.',                 '01', '008', NULL, 'Hoàng Mai, Hà Nội',       'UNIVERSITY',  'YES', 'YES'),
(8,  'baonam',   '$2a$10$S.Tq3GEgeQencE1bRe7RXO4sYH5KkaVFyt9X1sbi1kVSNKK25e/tu', 'Bùi Bảo Nam',        '2001-12-14', 'https://i.pravatar.cc/400?img=51', 'https://picsum.photos/seed/cover8/1200/400',  '2026-02-07 16:40:00', NULL, 'ACTIVE', 'MALE', 'Game thủ, thích mèo.',                           '79', '769', NULL, 'Thủ Đức, TP. Hồ Chí Minh','HIGH_SCHOOL',     'NO',        'SOMETIMES'),
(9,  'thanhson', '$2a$10$S.Tq3GEgeQencE1bRe7RXO4sYH5KkaVFyt9X1sbi1kVSNKK25e/tu', 'Hồ Thanh Sơn',       '1997-04-03', 'https://i.pravatar.cc/400?img=52', 'https://picsum.photos/seed/cover9/1200/400',  '2026-02-08 07:50:00', NULL, 'ACTIVE', 'MALE', 'Bác sĩ nội trú, ít thời gian nhưng chân thành.', '48', '493', NULL, 'Sơn Trà, Đà Nẵng',        'POSTGRADUATE',  'NO',        'NO'),
(10, 'giabao',   '$2a$10$S.Tq3GEgeQencE1bRe7RXO4sYH5KkaVFyt9X1sbi1kVSNKK25e/tu', 'Ngô Gia Bảo',        '1998-08-21', 'https://i.pravatar.cc/400?img=53', 'https://picsum.photos/seed/cover10/1200/400', '2026-02-09 13:10:00', NULL, 'ACTIVE', 'MALE', 'Designer, mê phim Ghibli.',                      '01', '001', NULL, 'Ba Đình, Hà Nội',         'UNIVERSITY',  'NO',        'SOMETIMES'),
(11, 'spammer',  '$2a$10$S.Tq3GEgeQencE1bRe7RXO4sYH5KkaVFyt9X1sbi1kVSNKK25e/tu', 'Tài Khoản Spam',     '1993-02-02', 'https://i.pravatar.cc/400?img=59', NULL,                                         '2026-02-10 22:00:00', '2026-03-20 10:00:00', 'BANED', 'MALE', 'Kết bạn bốn phương...',                '79', '778', NULL, 'Quận 7, TP. Hồ Chí Minh', 'HIGH_SCHOOL',     'YES', 'YES'),
-- Nữ
(12, 'thuha',    '$2a$10$S.Tq3GEgeQencE1bRe7RXO4sYH5KkaVFyt9X1sbi1kVSNKK25e/tu', 'Nguyễn Thu Hà',      '1999-06-15', 'https://i.pravatar.cc/400?img=5',  'https://picsum.photos/seed/cover12/1200/400', '2026-02-01 12:00:00', NULL, 'ACTIVE', 'FEMALE', 'Giáo viên tiếng Anh, thích trà sữa.',            '01', '005', NULL, 'Cầu Giấy, Hà Nội',        'UNIVERSITY',  'NO',        'NO'),
(13, 'ngoclan',  '$2a$10$S.Tq3GEgeQencE1bRe7RXO4sYH5KkaVFyt9X1sbi1kVSNKK25e/tu', 'Trần Ngọc Lan',      '1997-10-09', 'https://i.pravatar.cc/400?img=9',  'https://picsum.photos/seed/cover13/1200/400', '2026-02-02 15:30:00', NULL, 'ACTIVE', 'FEMALE', 'Marketing, yêu chó và yoga.',                    '01', '003', NULL, 'Tây Hồ, Hà Nội',          'UNIVERSITY',  'NO',        'SOMETIMES'),
(14, 'phuongthao','$2a$10$S.Tq3GEgeQencE1bRe7RXO4sYH5KkaVFyt9X1sbi1kVSNKK25e/tu','Lê Phương Thảo',     '1996-12-28', 'https://i.pravatar.cc/400?img=10', 'https://picsum.photos/seed/cover14/1200/400', '2026-02-03 09:20:00', NULL, 'ACTIVE', 'FEMALE', 'Kế toán, cuối tuần hay đi bơi.',                 '79', '760', NULL, 'Quận 1, TP. Hồ Chí Minh', 'POSTGRADUATE',  'NO',        'NO'),
(15, 'khanhlinh','$2a$10$S.Tq3GEgeQencE1bRe7RXO4sYH5KkaVFyt9X1sbi1kVSNKK25e/tu', 'Phạm Khánh Linh',    '2000-02-17', 'https://i.pravatar.cc/400?img=16', 'https://picsum.photos/seed/cover15/1200/400', '2026-02-04 18:00:00', NULL, 'ACTIVE', 'FEMALE', 'Thích nghe nhạc indie và đi concert.',           '79', '765', NULL, 'Bình Thạnh, TP. Hồ Chí Minh','COLLEGE','NO',        'SOMETIMES'),
(16, 'myduyen',  '$2a$10$S.Tq3GEgeQencE1bRe7RXO4sYH5KkaVFyt9X1sbi1kVSNKK25e/tu', 'Võ Mỹ Duyên',        '2001-07-07', 'https://i.pravatar.cc/400?img=20', 'https://picsum.photos/seed/cover16/1200/400', '2026-02-05 20:10:00', NULL, 'ACTIVE', 'FEMALE', 'Sinh viên Kinh tế, thích làm bánh.',             '48', '492', NULL, 'Hải Châu, Đà Nẵng',       'UNIVERSITY',  'NO',        'NO'),
(17, 'thanhtam', '$2a$10$S.Tq3GEgeQencE1bRe7RXO4sYH5KkaVFyt9X1sbi1kVSNKK25e/tu', 'Đặng Thanh Tâm',     '1995-03-23', 'https://i.pravatar.cc/400?img=23', 'https://picsum.photos/seed/cover17/1200/400', '2026-02-06 10:40:00', NULL, 'ACTIVE', 'FEMALE', 'Dược sĩ, hướng nội nhưng dễ thương.',            '01', '004', NULL, 'Long Biên, Hà Nội',       'UNIVERSITY',  'NO',        'NO'),
(18, 'hoaian',   '$2a$10$S.Tq3GEgeQencE1bRe7RXO4sYH5KkaVFyt9X1sbi1kVSNKK25e/tu', 'Bùi Hoài An',        '2002-01-11', 'https://i.pravatar.cc/400?img=24', 'https://picsum.photos/seed/cover18/1200/400', '2026-02-07 08:30:00', NULL, 'ACTIVE', 'FEMALE', 'Thích vẽ tranh màu nước.',                       '01', '007', NULL, 'Hai Bà Trưng, Hà Nội',    'HIGH_SCHOOL',     'NO',        'SOMETIMES'),
(19, 'bichngoc', '$2a$10$S.Tq3GEgeQencE1bRe7RXO4sYH5KkaVFyt9X1sbi1kVSNKK25e/tu', 'Hồ Bích Ngọc',       '1998-09-05', 'https://i.pravatar.cc/400?img=25', 'https://picsum.photos/seed/cover19/1200/400', '2026-02-08 17:15:00', NULL, 'ACTIVE', 'FEMALE', 'Tiếp viên hàng không, hay bay xa.',              '01', '001', NULL, 'Ba Đình, Hà Nội',         'UNIVERSITY',  'NO',        'SOMETIMES'),
(20, 'quynhanh', '$2a$10$S.Tq3GEgeQencE1bRe7RXO4sYH5KkaVFyt9X1sbi1kVSNKK25e/tu', 'Ngô Quỳnh Anh',      '1999-11-30', 'https://i.pravatar.cc/400?img=26', 'https://picsum.photos/seed/cover20/1200/400', '2026-02-09 21:00:00', NULL, 'ACTIVE', 'FEMALE', 'Content creator, thích ăn ngon.',                '79', '770', NULL, 'Quận 3, TP. Hồ Chí Minh', 'COLLEGE', 'SOMETIMES', 'YES'),
(21, 'thuytrang','$2a$10$S.Tq3GEgeQencE1bRe7RXO4sYH5KkaVFyt9X1sbi1kVSNKK25e/tu', 'Mai Thùy Trang',     '1997-05-19', 'https://i.pravatar.cc/400?img=32', 'https://picsum.photos/seed/cover21/1200/400', '2026-02-10 09:45:00', NULL, 'ACTIVE', 'FEMALE', 'Kiến trúc sư, mê không gian tối giản.',          '79', '778', NULL, 'Quận 7, TP. Hồ Chí Minh', 'POSTGRADUATE',  'NO',        'NO'),
(22, 'hongnhung','$2a$10$S.Tq3GEgeQencE1bRe7RXO4sYH5KkaVFyt9X1sbi1kVSNKK25e/tu', 'Lý Hồng Nhung',      '1998-04-22', 'https://i.pravatar.cc/400?img=24', 'https://picsum.photos/seed/cover22/1200/400', '2026-02-11 10:00:00', '2026-03-25 09:00:00', 'INACTIVE', 'FEMALE', 'Đang tạm nghỉ dùng app một thời gian.', '01', '003', NULL, 'Tây Hồ, Hà Nội', 'UNIVERSITY', 'NO', 'NO');

-- ---------------------------------------------------------------------
-- USER_ROLE
-- ---------------------------------------------------------------------
INSERT INTO user_role (user_id, role_id) VALUES
(1, 1),
(2, 2), (3, 2), (4, 2), (5, 2), (6, 2), (7, 2), (8, 2), (9, 2), (10, 2), (11, 2),
(12, 2), (13, 2), (14, 2), (15, 2), (16, 2), (17, 2), (18, 2), (19, 2), (20, 2), (21, 2), (22, 2);

-- ---------------------------------------------------------------------
-- SETTING (tiêu chí tìm kiếm của từng user)
-- ---------------------------------------------------------------------
INSERT INTO setting (id, id_user, start_age, end_age, gender, same_province,
                     education_level, smoke, drink_alcohol, default_setting, created_at, updated_at) VALUES
(1,  2,  20, 30, 'FEMALE',  b'0', NULL,      NULL,    NULL, b'1', '2026-02-01 09:05:00', NULL),
(2,  3,  22, 32, 'FEMALE',  b'1', NULL,      'NO', NULL, b'0', '2026-02-02 10:20:00', NULL),
(3,  4,  20, 35, 'FEMALE',  b'0', 'UNIVERSITY', NULL,    NULL, b'0', '2026-02-03 14:25:00', NULL),
(4,  5,  18, 30, 'FEMALE',  b'0', NULL,      NULL,    NULL, b'1', '2026-02-04 08:50:00', NULL),
(5,  6,  18, 28, 'FEMALE',  b'1', NULL,      NULL,    NULL, b'0', '2026-02-05 19:35:00', NULL),
(6,  7,  20, 35, 'FEMALE',  b'0', NULL,      NULL,    NULL, b'1', '2026-02-06 11:05:00', NULL),
(7,  8,  18, 30, 'FEMALE',  b'0', NULL,      NULL,    NULL, b'1', '2026-02-07 16:45:00', NULL),
(8,  9,  22, 35, 'FEMALE',  b'0', NULL,      'NO', 'NO', b'0', '2026-02-08 07:55:00', NULL),
(9,  10, 20, 32, 'FEMALE',  b'0', NULL,      NULL,    NULL, b'1', '2026-02-09 13:15:00', NULL),
(10, 12, 22, 35, 'MALE', b'0', NULL,      'NO', NULL, b'0', '2026-02-01 12:05:00', NULL),
(11, 13, 24, 35, 'MALE', b'1', 'UNIVERSITY', NULL,    NULL, b'0', '2026-02-02 15:35:00', NULL),
(12, 14, 25, 40, 'MALE', b'0', NULL,      NULL,    NULL, b'1', '2026-02-03 09:25:00', NULL),
(13, 15, 20, 32, 'MALE', b'0', NULL,      NULL,    NULL, b'1', '2026-02-04 18:05:00', NULL),
(14, 16, 20, 30, 'MALE', b'0', NULL,      NULL,    NULL, b'1', '2026-02-05 20:15:00', NULL),
(15, 17, 25, 38, 'MALE', b'0', NULL,      'NO', 'NO', b'0', '2026-02-06 10:45:00', NULL),
(16, 18, 20, 30, 'MALE', b'1', NULL,      NULL,    NULL, b'0', '2026-02-07 08:35:00', NULL),
(17, 19, 22, 35, 'MALE', b'0', NULL,      NULL,    NULL, b'1', '2026-02-08 17:20:00', NULL),
(18, 20, 20, 35, NULL,  b'0', NULL,      NULL,    NULL, b'1', '2026-02-09 21:05:00', NULL),
(19, 21, 25, 40, 'MALE', b'0', 'POSTGRADUATE', NULL,    NULL, b'0', '2026-02-10 09:50:00', NULL);

-- ---------------------------------------------------------------------
-- IMAGE (ảnh trong album của user)
-- ---------------------------------------------------------------------
INSERT INTO image (id, id_user, image_url, status, created_at, updated_at) VALUES
(1,  2,  'https://picsum.photos/seed/u2a/600/800',  'ACTIVE',  '2026-02-01 09:10:00', NULL),
(2,  2,  'https://picsum.photos/seed/u2b/600/800',  'ACTIVE',  '2026-02-01 09:11:00', NULL),
(3,  3,  'https://picsum.photos/seed/u3a/600/800',  'ACTIVE',  '2026-02-02 10:30:00', NULL),
(4,  4,  'https://picsum.photos/seed/u4a/600/800',  'ACTIVE',  '2026-02-03 14:30:00', NULL),
(5,  4,  'https://picsum.photos/seed/u4b/600/800',  'DELETED', '2026-02-03 14:31:00', '2026-02-20 08:00:00'),
(6,  5,  'https://picsum.photos/seed/u5a/600/800',  'ACTIVE',  '2026-02-04 09:00:00', NULL),
(7,  6,  'https://picsum.photos/seed/u6a/600/800',  'ACTIVE',  '2026-02-05 19:40:00', NULL),
(8,  10, 'https://picsum.photos/seed/u10a/600/800', 'ACTIVE',  '2026-02-09 13:20:00', NULL),
(9,  12, 'https://picsum.photos/seed/u12a/600/800', 'ACTIVE',  '2026-02-01 12:10:00', NULL),
(10, 12, 'https://picsum.photos/seed/u12b/600/800', 'ACTIVE',  '2026-02-01 12:11:00', NULL),
(11, 13, 'https://picsum.photos/seed/u13a/600/800', 'ACTIVE',  '2026-02-02 15:40:00', NULL),
(12, 14, 'https://picsum.photos/seed/u14a/600/800', 'ACTIVE',  '2026-02-03 09:30:00', NULL),
(13, 15, 'https://picsum.photos/seed/u15a/600/800', 'ACTIVE',  '2026-02-04 18:10:00', NULL),
(14, 16, 'https://picsum.photos/seed/u16a/600/800', 'ACTIVE',  '2026-02-05 20:20:00', NULL),
(15, 19, 'https://picsum.photos/seed/u19a/600/800', 'ACTIVE',  '2026-02-08 17:25:00', NULL),
(16, 21, 'https://picsum.photos/seed/u21a/600/800', 'ACTIVE',  '2026-02-10 09:55:00', NULL);

-- ---------------------------------------------------------------------
-- LIKE_USER
--   Like 2 chiều -> match: (2,12) (3,13) (4,14) (5,15) (6,16)
--   Like 1 chiều: 7->12, 8->12, 13->9, 17->2, 18->3
--   (cặp 10-19 đã bỏ match nên không còn like nào giữa 2 người)
-- ---------------------------------------------------------------------
INSERT INTO like_user (id, id_user_action, id_user_affected, created_at, updated_at) VALUES
(1,  12, 2,  '2026-03-01 20:00:00', NULL),
(2,  2,  12, '2026-03-02 08:30:00', NULL),
(3,  3,  13, '2026-03-02 09:00:00', NULL),
(4,  13, 3,  '2026-03-02 21:15:00', NULL),
(5,  14, 4,  '2026-03-03 10:00:00', NULL),
(6,  4,  14, '2026-03-03 12:40:00', NULL),
(7,  5,  15, '2026-03-04 19:00:00', NULL),
(8,  15, 5,  '2026-03-04 22:10:00', NULL),
(9,  16, 6,  '2026-03-05 07:30:00', NULL),
(10, 6,  16, '2026-03-05 11:00:00', NULL),
(11, 7,  12, '2026-03-06 13:00:00', NULL),
(12, 8,  12, '2026-03-06 15:20:00', NULL),
(13, 13, 9,  '2026-03-07 09:45:00', NULL),
(14, 17, 2,  '2026-03-07 18:00:00', NULL),
(15, 18, 3,  '2026-03-08 20:30:00', NULL);

-- ---------------------------------------------------------------------
-- DISLIKE_USER
--   10->19 : 10 đã bỏ match 19 (unmatch xoá like của cả 2 phía, người bỏ match có thêm dislike)
-- ---------------------------------------------------------------------
INSERT INTO dislike_user (id, id_user_action, id_user_affected, from_unmatch, created_at, updated_at) VALUES
(1, 2,  18, b'0', '2026-03-02 08:31:00', NULL),
(2, 12, 7,  b'0', '2026-03-06 14:00:00', NULL),
(3, 14, 8,  b'0', '2026-03-07 10:00:00', NULL),
(4, 10, 19, b'1', '2026-03-15 22:00:00', NULL);

-- ---------------------------------------------------------------------
-- MATCHES
-- ---------------------------------------------------------------------
INSERT INTO matches (id, id_user1, id_user2, status, created_at, updated_at) VALUES
(1, 2, 12, 'MATCHED', '2026-03-02 08:30:00', NULL),
(2, 13, 3, 'MATCHED', '2026-03-02 21:15:00', NULL),
(3, 4, 14, 'MATCHED', '2026-03-03 12:40:00', NULL),
(4, 15, 5, 'MATCHED', '2026-03-04 22:10:00', NULL),
(5, 6, 16, 'MATCHED', '2026-03-05 11:00:00', NULL);

-- ---------------------------------------------------------------------
-- CONVERSATION
--   6: cặp 10-19 đã bỏ match -> UNMATCHED
-- ---------------------------------------------------------------------
INSERT INTO conversation (id, sender_id, recipient_id, status, created_at, updated_at) VALUES
(1, 2, 12, NULL,        '2026-03-02 08:30:00', NULL),
(2, 13, 3, NULL,        '2026-03-02 21:15:00', NULL),
(3, 4, 14, NULL,        '2026-03-03 12:40:00', NULL),
(4, 15, 5, NULL,        '2026-03-04 22:10:00', NULL),
(5, 6, 16, NULL,        '2026-03-05 11:00:00', NULL),
(6, 10, 19, 'UNMATCHED', '2026-03-09 08:00:00', '2026-03-15 22:00:00');

-- ---------------------------------------------------------------------
-- CHAT_MESSAGE (status: SENT / SEEN)
-- ---------------------------------------------------------------------
INSERT INTO chat_message (id, id_conversation, sender_id, content, status, created_at, updated_at) VALUES
-- 2 <-> 12
(1,  1, 2,  'Chào Hà, rất vui vì tụi mình match nhé!',               'SEEN', '2026-03-02 08:35:00', '2026-03-02 09:00:00'),
(2,  1, 12, 'Chào Anh, mình cũng vui lắm :)',                         'SEEN', '2026-03-02 09:01:00', '2026-03-02 09:05:00'),
(3,  1, 2,  'Thấy Hà thích trà sữa, cuối tuần đi uống không?',        'SEEN', '2026-03-02 09:06:00', '2026-03-02 12:00:00'),
(4,  1, 12, 'Được đó, chủ nhật nhé!',                                 'SENT', '2026-03-02 12:01:00', NULL),
-- 13 <-> 3
(5,  2, 13, 'Hi Huy, bạn làm dev ở đâu thế?',                         'SEEN', '2026-03-02 21:20:00', '2026-03-02 21:30:00'),
(6,  2, 3,  'Mình làm ở một công ty outsource ở Cầu Giấy.',           'SEEN', '2026-03-02 21:31:00', '2026-03-02 21:40:00'),
(7,  2, 13, 'Gần chỗ mình ghê, hôm nào cà phê nhé.',                  'SENT', '2026-03-02 21:41:00', NULL),
(8,  2, 13, 'Bạn thích cà phê muối không?',                           'SENT', '2026-03-02 21:42:00', NULL),
-- 4 <-> 14
(9,  3, 4,  'Chào Thảo, cuối tuần bạn hay bơi ở đâu vậy?',            'SEEN', '2026-03-03 13:00:00', '2026-03-03 18:00:00'),
(10, 3, 14, 'Mình bơi ở hồ Kỳ Đồng, Quận 3 á.',                       'SEEN', '2026-03-03 18:05:00', '2026-03-03 18:10:00'),
-- 15 <-> 5
(11, 4, 15, 'Anh chơi guitar lâu chưa?',                              'SEEN', '2026-03-04 22:15:00', '2026-03-04 22:20:00'),
(12, 4, 5,  'Khoảng 5 năm rồi, hôm nào đàn cho em nghe.',             'SENT', '2026-03-04 22:21:00', NULL),
-- 6 <-> 16
(13, 5, 6,  'Chào Duyên, mình cũng ở Hải Châu nè.',                   'SENT', '2026-03-05 11:05:00', NULL),
-- 10 <-> 19 (đã unmatch, vẫn giữ lịch sử)
(14, 6, 19, 'Hello Bảo!',                                             'SEEN', '2026-03-09 08:05:00', '2026-03-09 09:00:00'),
(15, 6, 10, 'Chào Ngọc, bạn bay tuyến nào vậy?',                      'SEEN', '2026-03-09 09:01:00', '2026-03-09 10:00:00');

-- ---------------------------------------------------------------------
-- DROP_HEART_MESSAGE (thả tim)
-- ---------------------------------------------------------------------
INSERT INTO drop_heart_message (id, id_user_drop_heart, id_user_receive, created_at) VALUES
(1, 17, 2,  '2026-03-07 18:01:00'),
(2, 18, 4,  '2026-03-08 20:35:00'),
(3, 20, 5,  '2026-03-09 21:10:00'),
(4, 8,  13, '2026-03-10 15:00:00');

-- ---------------------------------------------------------------------
-- BLOCK (status: BLOCKED / UN_BLOCK)
-- ---------------------------------------------------------------------
INSERT INTO block (id, id_user_action, id_user_affected, status, created_at, updated_at) VALUES
(1, 21, 11, 'BLOCKED', '2026-03-18 09:00:00', NULL),
(2, 9,  20, 'UN_BLOCK', '2026-03-10 10:00:00', '2026-03-12 10:00:00');

-- ---------------------------------------------------------------------
-- REPORT (PENDING / RESOLVED / REJECTED)
-- ---------------------------------------------------------------------
INSERT INTO report (id, id_user_report, id_user_reported, reason, status, created_at, updated_at) VALUES
(1, 21, 11, 'Gửi tin nhắn quảng cáo, spam liên tục.',       'RESOLVED', '2026-03-18 09:05:00', '2026-03-20 10:00:00'),
(2, 15, 11, 'Tài khoản giả mạo, ảnh lấy trên mạng.',        'RESOLVED', '2026-03-19 14:00:00', '2026-03-20 10:00:00'),
(3, 13, 8,  'Nghi ngờ tài khoản ảo.',                        'REJECTED', '2026-03-11 08:00:00', '2026-03-12 09:00:00'),
(4, 12, 7,  'Nhắn tin thiếu tôn trọng.',                     'PENDING',  '2026-03-21 20:00:00', NULL),
(5, 16, 20, 'Ảnh đại diện không phù hợp.',                   'PENDING',  '2026-03-22 11:30:00', NULL);

-- ---------------------------------------------------------------------
-- HISTORY_LOGIN
-- ---------------------------------------------------------------------
INSERT INTO history_login (id, id_user_login, created_at) VALUES
(1,  1,  '2026-03-20 09:55:00'),
(2,  2,  '2026-03-02 08:25:00'),
(3,  12, '2026-03-02 08:58:00'),
(4,  3,  '2026-03-02 21:28:00'),
(5,  13, '2026-03-02 21:10:00'),
(6,  4,  '2026-03-03 12:35:00'),
(7,  14, '2026-03-03 17:55:00'),
(8,  5,  '2026-03-04 22:18:00'),
(9,  15, '2026-03-04 22:05:00'),
(10, 6,  '2026-03-05 10:55:00'),
(11, 10, '2026-03-09 08:55:00'),
(12, 19, '2026-03-09 08:00:00'),
(13, 21, '2026-03-18 08:50:00'),
(14, 2,  '2026-03-21 19:00:00'),
(15, 12, '2026-03-21 19:45:00');
