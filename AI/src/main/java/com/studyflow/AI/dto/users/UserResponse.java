package com.studyflow.AI.dto.users;

import com.studyflow.AI.entity.User;
import com.studyflow.AI.entity.enums.UserRole;

public record UserResponse(Long id, String name, String email, Boolean active, UserRole role) {

    public UserResponse(Long id, String name, String email, Boolean active) {
        this(id, name, email, active, UserRole.STUDENT);
    }

    public UserResponse(User user) {
        this(user.getId(), user.getName(), user.getEmail(), user.getActive(), user.getRole());
    }
}