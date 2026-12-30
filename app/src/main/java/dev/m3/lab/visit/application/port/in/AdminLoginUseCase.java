package dev.m3.lab.visit.application.port.in;

public interface AdminLoginUseCase {

    enum Result { OK, WRONG, LOCKED, DISABLED }

    /** Checks the admin password; too many wrong tries from one address lock that address out for a while. */
    Result login(String clientIp, String password);

    /**
     * Replaces the password after checking the current one (wrong tries count towards the lockout).
     * Returns null on success, otherwise a message for the form.
     */
    String changePassword(String clientIp, String current, String next, String confirm);
}
