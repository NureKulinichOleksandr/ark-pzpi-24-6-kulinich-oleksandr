-- Перевірка відновлення: фото-підтвердження техніка у візиті.

ALTER TABLE visits ADD COLUMN photo_url VARCHAR(500);
