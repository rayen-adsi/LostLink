USE lostlink;

SET @uid = (SELECT id FROM users WHERE email = 'adsirayen@gmail.com');

INSERT INTO reports (user_id, type, title, description, category_id, color, brand, location_id, event_date, status) VALUES
                                                                                                                        (@uid, 'LOST',  'Téléphone Samsung noir', 'Samsung Galaxy noir avec coque transparente',
                                                                                                                         (SELECT id FROM categories WHERE name = 'Téléphone'), 'Noir', 'Samsung',
                                                                                                                         (SELECT id FROM locations WHERE name = 'Bibliothèque'), CURDATE(), 'ACTIVE'),
                                                                                                                        (@uid, 'FOUND', 'Trousseau de clés', 'Trois clés avec un porte-clés rouge',
                                                                                                                         (SELECT id FROM categories WHERE name = 'Clés'), 'Rouge', NULL,
                                                                                                                         (SELECT id FROM locations WHERE name = 'Amphi 2'), CURDATE(), 'ACTIVE'),
                                                                                                                        (@uid, 'LOST',  'Portefeuille en cuir', 'Portefeuille marron avec carte étudiant',
                                                                                                                         (SELECT id FROM categories WHERE name = 'Portefeuille'), 'Marron', NULL,
                                                                                                                         (SELECT id FROM locations WHERE name = 'Restaurant universitaire'), CURDATE(), 'MATCHED'),
                                                                                                                        (@uid, 'FOUND', 'Écouteurs sans fil', 'Boîtier blanc d''écouteurs Bluetooth',
                                                                                                                         (SELECT id FROM categories WHERE name = 'Écouteurs / Accessoires'), 'Blanc', NULL,
                                                                                                                         (SELECT id FROM locations WHERE name = 'Département Informatique'), CURDATE(), 'RETURNED');