-- Processed customers table
CREATE TABLE IF NOT EXISTS processed_customers (
  id BIGSERIAL PRIMARY KEY,
  name VARCHAR(255) NOT NULL,
  email VARCHAR(255) UNIQUE,
  phone VARCHAR(255),
  processed_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
  status_code VARCHAR(255) NOT NULL,
  status_name VARCHAR(255) NOT NULL
);

-- Status lookup table
CREATE TABLE IF NOT EXISTS customer_status_name (
  status_code VARCHAR(20) PRIMARY KEY,
  status_name VARCHAR(255) NOT NULL
);

-- Login users table
CREATE TABLE IF NOT EXISTS login_users (
  id VARCHAR(50) PRIMARY KEY,
  name VARCHAR(255) NOT NULL,
  password VARCHAR(255) NOT NULL,
  email VARCHAR(255) UNIQUE NOT NULL,
  role VARCHAR(255) NOT NULL
);

-- Audit logs table
CREATE TABLE IF NOT EXISTS audit_logs (
  id BIGSERIAL PRIMARY KEY,
  login_id VARCHAR(255),
  user_name VARCHAR(255),
  operation VARCHAR(255),
  target VARCHAR(255),
  detail TEXT,
  created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- Default status records
INSERT INTO customer_status_name (status_code, status_name) VALUES
  ('ST01', '新規'),
  ('ST02', 'アクティブ'),
  ('ST03', '非アクティブ'),
  ('ST04', '退会')
ON CONFLICT (status_code) DO NOTHING;
