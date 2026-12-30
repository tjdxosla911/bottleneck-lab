package dev.m3.lab.visit.application.port.in;

public interface AdminLoginUseCase {

    enum Result { OK, WRONG, LOCKED, DISABLED }

    /** Checks the admin password; too many wrong tries from one address lock that address out for a while. */
    Result login(String clientIp, String password);
}
