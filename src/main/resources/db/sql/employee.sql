-- name: create
INSERT INTO employees(employee_number,first_name,last_name,email,department,salary,status) VALUES(?,?,?,?,?,?,?);

-- name: findById
SELECT * FROM employees WHERE employee_id=?;

-- name: findAll
SELECT * FROM (SELECT e.*, ROW_NUMBER() OVER (ORDER BY employee_id) rn FROM employees e) WHERE rn > ? AND rn <= ? ORDER BY rn;

-- name: update
UPDATE employees SET employee_number=?,first_name=?,last_name=?,email=?,department=?,salary=?,status=?,updated_at=CURRENT_TIMESTAMP WHERE employee_id=?;

-- name: delete
DELETE FROM employees WHERE employee_id=?;

-- name: emailExists
SELECT 1 FROM employees WHERE LOWER(email)=LOWER(?);

-- name: emailExistsExcludingId
SELECT 1 FROM employees WHERE LOWER(email)=LOWER(?) AND employee_id<>?;
