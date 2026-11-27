DROP DATABASE IF EXISTS ReservationDB;
CREATE DATABASE ReservationDB CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE ReservationDB;

CREATE TABLE Utilisateur (
    id INT AUTO_INCREMENT PRIMARY KEY,
    nom VARCHAR(100) NOT NULL,
    email VARCHAR(150) NOT NULL UNIQUE,
    motDePasse VARCHAR(64) NOT NULL,
    role VARCHAR(20) NOT NULL DEFAULT 'USER'
) ENGINE=InnoDB;

CREATE TABLE Salle (
    id INT AUTO_INCREMENT PRIMARY KEY,
    nom VARCHAR(100) NOT NULL,
    type VARCHAR(50) NOT NULL,
    capacite INT NOT NULL,
    disponible BOOLEAN NOT NULL DEFAULT TRUE
) ENGINE=InnoDB;

CREATE TABLE Reservation (
    id INT AUTO_INCREMENT PRIMARY KEY,
    idUtilisateur INT NOT NULL,
    idSalle INT NOT NULL,
    date DATE NOT NULL,
    heureDebut TIME NOT NULL,
    heureFin TIME NOT NULL,
    motif VARCHAR(255),
    statut VARCHAR(20) NOT NULL DEFAULT 'CONFIRMEE',
    CONSTRAINT fk_res_user FOREIGN KEY (idUtilisateur) REFERENCES Utilisateur(id) ON DELETE CASCADE,
    CONSTRAINT fk_res_salle FOREIGN KEY (idSalle) REFERENCES Salle(id) ON DELETE CASCADE,
    CONSTRAINT chk_heures CHECK (heureDebut < heureFin)
) ENGINE=InnoDB;

CREATE INDEX idx_res_salle_date ON Reservation(idSalle, date);

INSERT INTO Utilisateur (nom, email, motDePasse, role) VALUES
('Administrateur', 'admin@ensa.ma', SHA2('admin123', 256), 'ADMIN'),
('Hajar', 'hajar@ensa.ma', SHA2('user123', 256), 'USER'),
('Sara', 'sara@ensa.ma', SHA2('user123', 256), 'USER');

INSERT INTO Salle (nom, type, capacite, disponible) VALUES
('Salle A1', 'Cours', 40, TRUE),
('Salle B2', 'TP Informatique', 25, TRUE),
('Amphi 1', 'Amphithéâtre', 200, TRUE),
('Salle de réunion', 'Réunion', 12, FALSE);

INSERT INTO Reservation (idUtilisateur, idSalle, date, heureDebut, heureFin, motif, statut) VALUES
(2, 1, '2026-12-01', '08:30:00', '10:30:00', 'Cours de Java', 'CONFIRMEE'),
(3, 2, '2026-12-01', '10:30:00', '12:30:00', 'TP Réseaux', 'CONFIRMEE'),
(2, 3, '2026-12-02', '14:00:00', '16:00:00', 'Conférence IA', 'ANNULEE');
