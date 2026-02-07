package org.example.stylehub.user;

public class UserAdminResponse {

    private final Long id;
    private final String fullName;
    private final String email;
    private final String phoneNumber;

    public UserAdminResponse(User user) {
        this.id = user.getId();
        this.fullName = user.getFullName();
        this.email = user.getEmail();
        this.phoneNumber = user.getPhoneNumber();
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


