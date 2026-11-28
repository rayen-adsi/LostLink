USE lostlink;

INSERT INTO categories (name) VALUES
                                  ('Téléphone'), ('Clés'), ('Portefeuille'), ('Sac'), ('Ordinateur / Tablette'),
                                  ('Vêtement'), ('Carte / Documents'), ('Écouteurs / Accessoires'),
                                  ('Livres / Fournitures'), ('Gourde / Boîte repas'), ('Autre');

INSERT INTO locations (name, zone) VALUES
                                       ('Amphi 1', 'Amphithéâtres'),
                                       ('Amphi 2', 'Amphithéâtres'),
                                       ('Amphi 5', 'Amphithéâtres'),
                                       ('Amphi 9', 'Amphithéâtres'),
                                       ('Département Informatique', 'Département Informatique'),
                                       ('Département Chimie', 'Département Chimie'),
                                       ('Département Physique', 'Département Physique'),
                                       ('Département SVT', 'Département SVT'),
                                       ('Département Mathématiques', 'Département Mathématiques'),
                                       ('Département Biologie', 'Département Biologie'),
                                       ('Cycle Préparatoire', 'Cycle Préparatoire'),
                                       ('Buvette Préparatoire', 'Cycle Préparatoire'),
                                       ('Buvette des profs', 'Buvettes'),
                                       ('Bibliothèque', 'Bibliothèque'),
                                       ('Salles de cours', 'Salles de cours'),
                                       ('Parking', 'Extérieur'),
                                       ('Restaurant universitaire', 'Extérieur'),
                                       ('Autre lieu', 'Autre');