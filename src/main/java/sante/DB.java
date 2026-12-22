package sante;

import java.sql.*;

public class DB {
    // Adaptez l'utilisateur et le mot de passe à votre MySQL
    static final String URL = "jdbc:mysql://localhost:3306/centre_sante";
    static final String USER = "root", PASSWORD = "";

    public static Connection connect() throws SQLException {
        return DriverManager.getConnection(URL, USER, PASSWORD);
    }
}
