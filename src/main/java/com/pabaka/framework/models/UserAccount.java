package com.pabaka.framework.models;

import java.time.LocalDate;
import java.util.Objects;

/**
 * Immutable test-data model for a registered user: everything the two-step signup
 * flow on automationexercise.com asks for. The same model will be reused by the
 * createAccount API tests, so UI and API tests describe users the same way.
 */
public record UserAccount(
        String name,
        String email,
        String password,
        Title title,
        LocalDate dateOfBirth,
        String firstName,
        String lastName,
        Address address,
        String mobileNumber,
        boolean newsletter,
        boolean specialOffers) {

    public UserAccount {
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(email, "email");
        Objects.requireNonNull(password, "password");
        Objects.requireNonNull(title, "title");
        Objects.requireNonNull(dateOfBirth, "dateOfBirth");
        Objects.requireNonNull(address, "address");
    }

    /**
     * A copy of this user with a different email, e.g. to build a duplicate-registration attempt.
     */
    public UserAccount withEmail(String newEmail) {
        return new UserAccount(name, newEmail, password, title, dateOfBirth, firstName, lastName,
                address, mobileNumber, newsletter, specialOffers);
    }

    /**
     * A copy of this user with a different password, e.g. to send a request with wrong credentials.
     */
    public UserAccount withPassword(String newPassword) {
        return new UserAccount(name, email, newPassword, title, dateOfBirth, firstName, lastName,
                address, mobileNumber, newsletter, specialOffers);
    }

    /**
     * Title radio buttons on the account information form.
     */
    public enum Title {
        MR("Mr"), MRS("Mrs");

        private final String label;

        Title(String label) {
            this.label = label;
        }

        public String label() {
            return label;
        }
    }

    public record Address(
            String company,
            String address1,
            String address2,
            String country,
            String state,
            String city,
            String zipcode) {
    }
}
