package com.pabaka.framework.models;

import java.util.List;
import java.util.Objects;

/**
 * An address block as the checkout page shows it ("Your delivery address" /
 * "Your billing address"), e.g.
 * <pre>
 * Mr. Pabaka Tester
 * QA Labs
 * 221B Test Street
 * Floor 2
 * Bhubaneswar Odisha 751001
 * India
 * 9876543210
 * </pre>
 * {@link #expectedFor(UserAccount)} derives the same block from the data a user registered
 * with, so a test can compare whole addresses in one assertion (and get a readable diff)
 * instead of checking seven fields one by one.
 */
public record AddressDetails(
        String fullName,
        List<String> streetLines,
        String cityStateZip,
        String country,
        String phone) {

    public AddressDetails {
        Objects.requireNonNull(fullName, "fullName");
        streetLines = List.copyOf(streetLines);
        Objects.requireNonNull(cityStateZip, "cityStateZip");
        Objects.requireNonNull(country, "country");
        Objects.requireNonNull(phone, "phone");
    }

    /**
     * The address block the checkout page should show for a user registered with this data.
     */
    public static AddressDetails expectedFor(UserAccount user) {
        UserAccount.Address address = user.address();
        return new AddressDetails(
                user.title().label() + ". " + user.firstName() + " " + user.lastName(),
                List.of(address.company(), address.address1(), address.address2()),
                address.city() + " " + address.state() + " " + address.zipcode(),
                address.country(),
                user.mobileNumber());
    }
}
