DROP DATABASE IF EXISTS centre_sante;
CREATE DATABASE centre_sante CHARACTER SET utf8mb4;
USE centre_sante;
CREATE TABLE patient(id INT AUTO_INCREMENT PRIMARY KEY, nom VARCHAR(80) NOT NULL, sexe ENUM('F','M') NOT NULL, date_naissance DATE NOT NULL, telephone VARCHAR(20));
CREATE TABLE medecin(id INT AUTO_INCREMENT PRIMARY KEY, nom VARCHAR(80) NOT NULL, specialite VARCHAR(60) NOT NULL, telephone VARCHAR(20));
CREATE TABLE rendez_vous(id INT AUTO_INCREMENT PRIMARY KEY, id_patient INT NOT NULL, id_medecin INT NOT NULL, date_heure DATETIME NOT NULL, statut ENUM('Prévu','Honoré','Annulé') NOT NULL,
 UNIQUE(id_medecin,date_heure), FOREIGN KEY(id_patient) REFERENCES patient(id), FOREIGN KEY(id_medecin) REFERENCES medecin(id));
CREATE TABLE consultation(id INT AUTO_INCREMENT PRIMARY KEY, id_patient INT NOT NULL, id_medecin INT NOT NULL, date_consultation DATE NOT NULL, motif VARCHAR(200) NOT NULL, diagnostic VARCHAR(200),
 FOREIGN KEY(id_patient) REFERENCES patient(id), FOREIGN KEY(id_medecin) REFERENCES medecin(id));
CREATE TABLE prescription(id INT AUTO_INCREMENT PRIMARY KEY, id_consultation INT NOT NULL, medicament VARCHAR(100) NOT NULL, posologie VARCHAR(100) NOT NULL, duree VARCHAR(40) NOT NULL,
 FOREIGN KEY(id_consultation) REFERENCES consultation(id));
INSERT INTO patient(nom,sexe,date_naissance,telephone) VALUES('Patient Test A','F','1995-04-12','0810000001'),('Patient Test B','M','1988-11-03','0810000002');
INSERT INTO medecin(nom,specialite,telephone) VALUES('Dr Test','Médecine générale','0820000001');
INSERT INTO rendez_vous(id_patient,id_medecin,date_heure,statut) VALUES(1,1,'2027-01-05 10:00','Prévu');
INSERT INTO consultation(id_patient,id_medecin,date_consultation,motif,diagnostic) VALUES(2,1,'2026-12-18','Fièvre','Exemple fictif');
INSERT INTO prescription(id_consultation,medicament,posologie,duree) VALUES(1,'Médicament exemple','Selon avis médical','3 jours');
