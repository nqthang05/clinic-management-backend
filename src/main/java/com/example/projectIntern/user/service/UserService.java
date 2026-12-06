package com.example.projectIntern.user.service;

import com.example.projectIntern.user.dto.*;

import java.util.List;

public interface UserService {
    List<UserResponseDTO> getAllActiveUsers();
    UserResponseDTO getUserById(Long id);
    UserResponseDTO createUser(UserRequestDTO requestDTO);
    UserResponseDTO updateUser(Long id, UserRequestDTO requestDTO);
    void deleteUser(Long id);
    MyProfileResponseDTO getMyProfile(String username);
    MyProfileResponseDTO updateMyProfile(String username, UpdateMyProfileRequestDTO request);
    void changePassword(String username, ChangePasswordRequestDTO request);
}