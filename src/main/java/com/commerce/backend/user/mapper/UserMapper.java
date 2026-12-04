package com.commerce.backend.user.mapper;

import org.springframework.stereotype.Component;

import com.commerce.backend.user.dto.UserResponseDto;
import com.commerce.backend.user.entity.User;

@Component
public class UserMapper {


    public UserResponseDto toResponseDto(User user) {

        if (user == null) {
            return null;
        }

        return new UserResponseDto(

                user.getId(),

                user.getFirstName(),

                user.getLastName(),

                user.getEmail(),

                user.getPhoneNumber(),

                user.isEmailVerified(),

                user.getAccountStatus(),

                user.getCreatedAt()

        );
    }

}