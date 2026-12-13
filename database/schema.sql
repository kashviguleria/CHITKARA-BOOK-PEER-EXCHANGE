CREATE DATABASE IF NOT EXISTS chitkara_book_exchange;
USE chitkara_book_exchange;

CREATE TABLE students (
    student_id VARCHAR(20) PRIMARY KEY,
    name VARCHAR(100) NOT NULL,
    email VARCHAR(100) UNIQUE NOT NULL,
    password VARCHAR(100) NOT NULL,
    stream VARCHAR(20) NOT NULL
);

CREATE TABLE books (
    book_id VARCHAR(20) PRIMARY KEY,
    title VARCHAR(150) NOT NULL,
    author VARCHAR(100) NOT NULL,
    subject VARCHAR(80) NOT NULL,
    stream VARCHAR(20) NOT NULL,
    owner_id VARCHAR(20) NOT NULL,
    is_available BOOLEAN DEFAULT TRUE,
    current_holder_id VARCHAR(20),
    due_date DATE,
    ebook_content TEXT,
    FOREIGN KEY (owner_id) REFERENCES students(student_id)
);

CREATE TABLE exchange_requests (
    request_id VARCHAR(20) PRIMARY KEY,
    book_id VARCHAR(20) NOT NULL,
    requester_id VARCHAR(20) NOT NULL,
    owner_id VARCHAR(20) NOT NULL,
    status ENUM('PENDING', 'ACCEPTED', 'REJECTED', 'RETURNED') DEFAULT 'PENDING',
    request_date DATE NOT NULL,
    FOREIGN KEY (book_id) REFERENCES books(book_id),
    FOREIGN KEY (requester_id) REFERENCES students(student_id)
);
