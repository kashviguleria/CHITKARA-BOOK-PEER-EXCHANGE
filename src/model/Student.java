package model;

public class Student {
    private String studentId;
    private String name;
    private String email;
    private String password;
    private String stream;

    public Student(String studentId, String name, String email, String password, String stream) {
        this.studentId = studentId;
        this.name = name;
        this.email = email;
        this.password = password;
        this.stream = stream;
    }

    public String getStudentId() { return studentId; }
    public String getName() { return name; }
    public String getEmail() { return email; }
    public String getPassword() { return password; }
    public String getStream() { return stream; }
}
