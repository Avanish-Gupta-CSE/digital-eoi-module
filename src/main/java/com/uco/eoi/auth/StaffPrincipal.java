package com.uco.eoi.auth;

/** The signed-in officer, kept in the HTTP session as "staff". A record: the role cannot change later. */
public record StaffPrincipal(String empNo, String name, String solId, String role) {

    public static final String MAKER = "MAKER";

    public static final String CHECKER = "CHECKER";
}
