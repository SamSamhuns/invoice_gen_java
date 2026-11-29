package com.ssdgen.generator.security;

import io.quarkus.security.identity.SecurityIdentity;

import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Inject;
import java.security.Principal;

@RequestScoped
public class AuthenticationService {

    public static final String UNAUTHENTIFIED_IDENTIFIER = "anonymous";

    @Inject
    SecurityIdentity securityIdentity;

    public String getConnectedUser() {
        Principal user = securityIdentity.getPrincipal();
        String name = user != null ? user.getName() : UNAUTHENTIFIED_IDENTIFIER;
        return name;
    }

    public boolean isConnectedUserInRole(String role) {
        return securityIdentity.hasRole(role);
    }

}
