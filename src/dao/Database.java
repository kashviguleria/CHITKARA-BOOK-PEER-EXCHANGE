
package dao;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public class Database {

    private static final String URL =
        "jdbc:mysql://localhost:3306/chitkara_book_exchange";

    private static final String USER = "root";

    private static final String PASSWORD = "Kashvi@1";

    public static Connection getConnection() throws SQLException {
        return DriverManager.getConnection(URL, USER, PASSWORD);
    }

    public static void main(String[] args) {
       try (Connection con = getConnection()) {

    if (con.isValid(5)) {
        System.out.println("MySQL Connected Successfully!");
    }

} catch (SQLException e) {

    System.out.println("Database Connection Failed!");
    e.printStackTrace();
}
    }
}
