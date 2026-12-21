package vn.travelmate.application.port.out;

public interface TravelerAccountRegistration {
    boolean createTraveler(String email, String password);
}
