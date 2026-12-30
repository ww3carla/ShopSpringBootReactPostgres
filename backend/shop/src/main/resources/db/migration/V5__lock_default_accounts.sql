-- V2 gave these accounts publicly known passwords (admin/admin, customer/customer).
-- '!' is not a valid BCrypt hash, so nobody can log in until a new password is set.
-- Accounts whose password was already changed are left alone.
UPDATE users SET password = '!'
WHERE username = 'admin'
  AND password = '$2a$12$SL7dGF.9QyhE.KZC8.zi5e1.ey8WcS5hzT7YdxsKtEaT1cLELTmC2';

UPDATE users SET password = '!'
WHERE username = 'customer'
  AND password = '$2a$12$T32uXffAWP8jMXiUp6h2feu5wrtbA2hIvW1OfiAbG08agcNLrFvZu';
