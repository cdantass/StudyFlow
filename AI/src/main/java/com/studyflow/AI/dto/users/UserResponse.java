package com.studyflow.AI.dto.users;

import com.studyflow.AI.entity.User;

public record UserResponse(Long id, String name, String email, Boolean active) {

    public UserResponse(User user){
        this(user.getId(), user.getName(), user.getEmail(), user.getActive());
    }
}
