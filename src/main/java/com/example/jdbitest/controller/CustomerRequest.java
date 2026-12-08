package com.example.jdbitest.controller;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CustomerRequest(
        @NotBlank @Size(max = 100) String name,
        @NotBlank @Email @Size(max = 254) String email) {

    // Trimmed on construction so that validation and uniqueness see the stored value.
    public CustomerRequest {
        name = Strings.strip(name);
        email = Strings.strip(email);
    }
}
