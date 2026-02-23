package com.example.demo;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.Statement;

public class UserController {
  public String getUser(String id) {
    String query = "SELECT * FROM users WHERE id = '" + id + "'";
    try (Connection connection = DriverManager.getConnection("jdbc:h2:mem:testdb", "sa", "");
         Statement statement = connection.createStatement()) {
      ResultSet resultSet = statement.executeQuery(query);
      if (resultSet.next()) {
        return "User: " + resultSet.getString(1);
      }
    } catch (Exception ex) {
      return "Error: " + ex.getMessage();
    }
    return "No user found";
  }
}
