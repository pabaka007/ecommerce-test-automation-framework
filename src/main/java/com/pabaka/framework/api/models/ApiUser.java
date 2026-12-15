package com.pabaka.framework.api.models;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.pabaka.framework.models.UserAccount;

import java.util.Objects;

/**
 * The stored profile under {@code user} in {@code GET /getUserDetailByEmail}, e.g.
 * <pre>
 * {"id": 12345, "name": "Pabaka QA", "email": "qa.signup.3f2a9c1b7d@example.com", "title": "Mr",
 *  "birth_day": "21", "birth_month": "8", "birth_year": "1999",
 *  "first_name": "Pabaka", "last_name": "Tester", "company": "QA Labs",
 *  "address1": "221B Test Street", "address2": "Floor 2", "country": "India",
 *  "state": "Odisha", "city": "Bhubaneswar", "zipcode": "751001"}
 * </pre>
 * Snake-case JSON names are mapped to Java names with {@link JsonProperty}. Birth date parts are
 * kept as strings, exactly as the API stores what the signup form sends.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record ApiUser(
        long id,
        String name,
        String email,
        String title,
        @JsonProperty("birth_day") String birthDay,
        @JsonProperty("birth_month") String birthMonth,
        @JsonProperty("birth_year") String birthYear,
        @JsonProperty("first_name") String firstName,
        @JsonProperty("last_name") String lastName,
        String company,
        String address1,
        String address2,
        String country,
        String state,
        String city,
        String zipcode) {

    /**
     * What the API should return for {@code user}. The server assigns the {@code id}, so it is taken
     * from the actual response; everything else comes from the test data.
     * <p>
     * Building a whole expected record lets a test compare with one {@code assertEquals}: a
     * mismatch then prints both records in full, instead of stopping at the first wrong field.
     */
    public static ApiUser expectedFor(long id, UserAccount user) {
        Objects.requireNonNull(user, "user");
        UserAccount.Address address = user.address();
        return new ApiUser(
                id,
                user.name(),
                user.email(),
                user.title().label(),
                String.valueOf(user.dateOfBirth().getDayOfMonth()),
                String.valueOf(user.dateOfBirth().getMonthValue()),
                String.valueOf(user.dateOfBirth().getYear()),
                orEmpty(user.firstName()),
                orEmpty(user.lastName()),
                orEmpty(address.company()),
                orEmpty(address.address1()),
                orEmpty(address.address2()),
                orEmpty(address.country()),
                orEmpty(address.state()),
                orEmpty(address.city()),
                orEmpty(address.zipcode()));
    }

    // Mirrors AccountApiClient: a null optional value is sent, and therefore stored, as "".
    private static String orEmpty(String value) {
        return Objects.toString(value, "");
    }
}
