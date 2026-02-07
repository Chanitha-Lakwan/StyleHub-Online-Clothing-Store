package org.example.stylehub.profile;

import org.example.stylehub.user.User;

public class UserProfileView {

    private final Long id;
    private final String fullName;
    private final String email;
    private final String phoneNumber;

    public UserProfileView(Long id, String fullName, String email, String phoneNumber) {
        this.id = id;
        this.fullName = fullName;
        this.email = email;
        this.phoneNumber = phoneNumber;
    }

    public static UserProfileView from(User user) {
        if (user == null) {
            return null;
        }
        return new UserProfileView(user.getId(), user.getFullName(), user.getEmail(), user.getPhoneNumber());
    }

    public Long getId() {
        return id;
    }

    public String getFullName() {
        return fullName;
    }

    public String getEmail() {
        return email;
    }

    public String getPhoneNumber() {
        return phoneNumber;
    }
}


