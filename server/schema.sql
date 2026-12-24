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

-- 12 sample reports around UiTM Machang. Names, contacts and cases are made up.
-- Dates are counted back from the day of import, so the data always looks recent.
INSERT INTO reports (username, category, description, latitude, longitude, device_info, created_at) VALUES
('Aina', 'Needs Help', 'Orange kitten stuck in the drain beside the hostel. It is crying and looks weak.', 5.7582, 102.2722, 'Sample data', NOW() - INTERVAL 2 HOUR),
('Faris', 'Needs Help', 'Brown dog limping on its back leg near the guard house. Calm, but in pain.', 5.7575524, 102.2752578, 'Sample data', NOW() - INTERVAL 5 HOUR),
('Mei Ling', 'Needs Help', 'Grey cat with an eye infection behind the bus stop. Please bring a carrier.', 5.7549, 102.2761, 'Sample data', NOW() - INTERVAL 1 DAY),
('Danish', 'Needs Help', 'Mother cat with 3 newborn kittens in an open drain. Rain is expected tonight.', 5.7604, 102.2701, 'Sample data', NOW() - INTERVAL 2 DAY),
('Hakim', 'Feeding Spot', '6 cats behind the cafe. Fed every day at 6 pm. Please bring clean water.', 5.759, 102.2742, 'Sample data', NOW() - INTERVAL 3 DAY),
('Syafiq', 'Feeding Spot', 'Colony of 4 cats behind the surau. Fed in the morning, evening help needed.', 5.7598, 102.2662, 'Sample data', NOW() - INTERVAL 4 DAY),
('Priya', 'Feeding Spot', '2 friendly dogs near the food stalls. Dry food only, no chicken bones.', 5.7541, 102.2716, 'Sample data', NOW() - INTERVAL 6 DAY),
('Izzati', 'Feeding Spot', 'About 8 cats at the car park. 3 of them are not neutered yet.', 5.7627, 102.2738, 'Sample data', NOW() - INTERVAL 8 DAY),
('Nurul', 'Up for Adoption', 'White female cat, about 1 year old, vaccinated and litter trained. Contact Nurul: 011-0000000', 5.7613525, 102.276674, 'Sample data', NOW() - INTERVAL 9 DAY),
('Amir', 'Up for Adoption', '2 black and white kittens, 8 weeks old, eating solid food. Contact Amir: 011-0000000', 5.7568, 102.2695, 'Sample data', NOW() - INTERVAL 11 DAY),
('Siti', 'Up for Adoption', 'Small brown puppy, male, playful and good with children. Contact Siti: 011-0000000', 5.7559, 102.2789, 'Sample data', NOW() - INTERVAL 13 DAY),
('Jason', 'Up for Adoption', 'Calm tabby cat, neutered, needs a quiet home. Contact Jason: 011-0000000', 5.7638, 102.2708, 'Sample data', NOW() - INTERVAL 15 DAY);
