package org.example.stylehub.profile;

public class ProfileResponse {

    private final String message;
    private final UserProfileView user;

    public ProfileResponse(String message, UserProfileView user) {
        this.message = message;
        this.user = user;
    }

    public String getMessage() {
        return message;
    }

    public UserProfileView getUser() {
        return user;
    }
}


