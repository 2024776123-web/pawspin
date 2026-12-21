-- PawsPin database schema
CREATE DATABASE IF NOT EXISTS pawspin;
USE pawspin;

CREATE TABLE IF NOT EXISTS reports (
  id INT AUTO_INCREMENT PRIMARY KEY,
  username VARCHAR(100) NOT NULL,
  category ENUM('Needs Help','Feeding Spot','Up for Adoption') NOT NULL,
  description TEXT NOT NULL,
  latitude DOUBLE NOT NULL,
  longitude DOUBLE NOT NULL,
  user_agent VARCHAR(255),
  device_info VARCHAR(255),
  created_at DATETIME DEFAULT CURRENT_TIMESTAMP
);

-- 5 laporan contoh sekitar UiTM Machang (untuk ujian awal sahaja)
INSERT INTO reports (username, category, description, latitude, longitude, device_info) VALUES
('Aina',   'Needs Help',      'Anak kucing oren terperangkap dalam longkang depan kolej', 5.7569967, 102.2734983, 'Sample data'),
('Hakim',  'Feeding Spot',    '6 ekor kucing, diberi makan jam 6 petang depan kafe',      5.7590000, 102.2730000, 'Sample data'),
('Nurul',  'Up for Adoption', 'Kucing putih jinak, sudah vaksin. Hubungi 011-0000000',     5.7613525, 102.2766740, 'Sample data'),
('Faris',  'Needs Help',      'Anjing kaki belakang cedera dekat pondok pengawal',         5.7575524, 102.2752578, 'Sample data'),
('Syafiq', 'Feeding Spot',    'Koloni 4 ekor kucing belakang masjid, makan waktu pagi',    5.7592176, 102.2631128, 'Sample data');