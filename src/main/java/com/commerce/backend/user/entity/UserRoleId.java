package com.commerce.backend.user.entity;

import java.io.Serializable;
import java.util.Objects;
import java.util.UUID;

import jakarta.persistence.*;

@Embeddable
public class UserRoleId implements Serializable {

    private UUID userId;

    private Short roleId;


    public UserRoleId() {
    }


    public UserRoleId(UUID userId, Short roleId) {
        this.userId = userId;
        this.roleId = roleId;
    }


    public UUID getUserId() {
        return userId;
    }

    public void setUserId(UUID userId) {
        this.userId = userId;
    }

    public Short getRoleId() {
        return roleId;
    }

    public void setRoleId(Short roleId) {
        this.roleId = roleId;
    }


    @Override
    public boolean equals(Object object) {

        if (this == object) {
            return true;
        }

        if (!(object instanceof UserRoleId other)) {
            return false;
        }

        return Objects.equals(userId, other.userId)
                && Objects.equals(roleId, other.roleId);
    }


    @Override
    public int hashCode() {

        return Objects.hash(userId, roleId);
    }

}