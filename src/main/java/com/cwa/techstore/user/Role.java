package com.cwa.techstore.user;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum Role {
    ADMIN("Administrator", "Full access, including user management", "bi-shield-lock"),
    MANAGER("Manager", "Can add, edit and delete products", "bi-briefcase"),
    VIEWER("Viewer", "Read-only access to products", "bi-eye");

    private final String label;
    private final String description;
    private final String icon;
}
