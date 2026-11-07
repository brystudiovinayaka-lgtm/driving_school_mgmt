package com.drivetrackpro.controller;

import com.drivetrackpro.dto.CreateUserRequest;
import com.drivetrackpro.dto.UserDto;
import com.drivetrackpro.entity.Role;
import com.drivetrackpro.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/admin/users")
@RequiredArgsConstructor
public class AdminUserController {

    private final UserService userService;

    @GetMapping
    public List<UserDto> all(@RequestParam(required = false) Role role) {
        var users = role != null ? userService.findByRole(role) : userService.findAll();
        return users.stream().map(UserDto::from).toList();
    }

    @GetMapping("/{id}")
    public UserDto one(@PathVariable Long id) {
        return UserDto.from(userService.findById(id));
    }

    @PostMapping
    public UserDto create(@Valid @RequestBody CreateUserRequest req) {
        return UserDto.from(userService.create(req));
    }

    @PutMapping("/{id}")
    public UserDto update(@PathVariable Long id, @Valid @RequestBody CreateUserRequest req) {
        return UserDto.from(userService.update(id, req));
    }

    @PatchMapping("/{id}/active")
    public UserDto setActive(@PathVariable Long id, @RequestParam boolean active) {
        return UserDto.from(userService.setActive(id, active));
    }

    @PatchMapping("/{id}/unlock")
    public UserDto unlock(@PathVariable Long id) {
        return UserDto.from(userService.resetLock(id));
    }
}
