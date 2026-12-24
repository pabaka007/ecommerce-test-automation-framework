package com.pabaka.framework.models;

import java.util.Objects;

/**
 * What a visitor enters in the "Contact Us" form ("/contact_us"), apart from the optional attachment.
 */
public record ContactMessage(String name, String email, String subject, String message) {

    public ContactMessage {
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(email, "email");
        Objects.requireNonNull(subject, "subject");
        Objects.requireNonNull(message, "message");
    }
}
