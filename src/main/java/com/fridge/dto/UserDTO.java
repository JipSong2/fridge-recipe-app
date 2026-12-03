package com.fridge.dto;

import java.io.Serializable;
import java.sql.Timestamp;

/**
 * Member information.
 * passwordHash and salt are only filled when read from the DB for login checking.
 * The object stored in the session must be created with toSessionUser() (no secrets).
 * Serializable because Tomcat may save sessions to disk when it restarts.
 */
public class UserDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    private int userId;
    private String username;
    private String passwordHash;
    private String salt;
    private String nickname;
    private Timestamp createdAt;

    public UserDTO() {
    }

    /** Copy without passwordHash and salt, safe to keep in the session. */
    public UserDTO toSessionUser() {
        UserDTO copy = new UserDTO();
        copy.userId = this.userId;
        copy.username = this.username;
        copy.nickname = this.nickname;
        copy.createdAt = this.createdAt;
        return copy;
    }

    public int getUserId() {
        return userId;
    }

    public void setUserId(int userId) {
        this.userId = userId;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public void setPasswordHash(String passwordHash) {
        this.passwordHash = passwordHash;
    }

    public String getSalt() {
        return salt;
    }

    public void setSalt(String salt) {
        this.salt = salt;
    }

    public String getNickname() {
        return nickname;
    }

    public void setNickname(String nickname) {
        this.nickname = nickname;
    }

    public Timestamp getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Timestamp createdAt) {
        this.createdAt = createdAt;
    }
}
