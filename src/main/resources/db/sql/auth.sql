-- name: findByUsername
SELECT user_id,username,email,password_hash,role,enabled FROM app_users WHERE LOWER(username)=LOWER(?);

-- name: createUser
INSERT INTO app_users(username,email,password_hash,role,enabled) VALUES(?,?,?,?, 'Y');
