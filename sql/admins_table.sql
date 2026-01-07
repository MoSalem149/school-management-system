-- Admins table: stores admin users with salted password hashes
CREATE TABLE admins (
    id INT AUTO_INCREMENT PRIMARY KEY,
    username VARCHAR(50) NOT NULL UNIQUE,
    password_hash VARCHAR(512) NOT NULL,
    salt VARCHAR(128) NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- Note: Create an initial admin with the application or by running
-- INSERT INTO admins (username, password_hash, salt) VALUES ('admin','<hash>','<salt>');
-- Use the application's PasswordUtil to generate a proper hash and salt.