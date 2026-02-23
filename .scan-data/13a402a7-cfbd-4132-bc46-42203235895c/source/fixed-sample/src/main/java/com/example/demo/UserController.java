package com.example.demo;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;

public class UserController {
  public String getUser(String id) {
    String query = "SELECT * FROM users WHERE id = ?";
    try (Connection connection = DriverManager.getConnection("jdbc:h2:mem:testdb", "sa", "");
         PreparedStatement statement = connection.prepareStatement(query)) {
      statement.setString(1, id);
      ResultSet resultSet = statement.executeQuery();
      if (resultSet.next()) {
        return "User: " + resultSet.getString(1);
      }
    } catch (Exception ex) {
      return "Error: " + ex.getMessage();
    }
    return "No user found";
  }
}
