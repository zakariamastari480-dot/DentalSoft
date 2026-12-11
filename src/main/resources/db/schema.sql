USE dentalproauthdb;

-- 1. Voir les contraintes (UNIQUE, FK, CHECK) et les index actuels
SHOW INDEX FROM factures;
SHOW INDEX FROM paiements;
SHOW INDEX FROM charges;

-- 2. Voir la définition exacte (DDL) des 3 tables
SHOW CREATE TABLE factures;
SHOW CREATE TABLE paiements;
SHOW CREATE TABLE charges;