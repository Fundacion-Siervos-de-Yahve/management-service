package org.fundacionsiervos.management.user.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.fundacionsiervos.management.user.dto.UserRequestDTOs;
import org.fundacionsiervos.management.user.dto.UserResponseDTO;
import org.fundacionsiervos.management.user.service.UserAdminService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** Only administrators reach it (see the security configuration). */
@RestController
@RequestMapping("/users")
@RequiredArgsConstructor
public class UserController {
    private final UserAdminService userAdminService;

    @GetMapping
    public List<UserResponseDTO> findAll() {
        return userAdminService.findAll();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public UserResponseDTO create(@Valid @RequestBody UserRequestDTOs.Create request) {
        return userAdminService.create(request);
    }

    @PutMapping("/{id}")
    public UserResponseDTO update(@PathVariable Long id, @Valid @RequestBody UserRequestDTOs.Update request) {
        return userAdminService.update(id, request);
    }

    @PutMapping("/{id}/password")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void changePassword(@PathVariable Long id, @Valid @RequestBody UserRequestDTOs.Password request) {
        userAdminService.changePassword(id, request.password());
    }
}
