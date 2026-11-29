package com.ssdgen.generator.security;

import com.ssdgen.generator.support.Fixtures;
import io.quarkus.elytron.security.common.BcryptUtil;
import io.quarkus.test.junit.QuarkusTest;
import org.junit.jupiter.api.Test;

import jakarta.inject.Inject;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** SEC-2: the database keeps bcrypt hashes of the default passwords, not the passwords. */
@QuarkusTest
class PasswordStorageTest {

    @Inject
    Fixtures fixtures;

    @Test
    void passwordsAreBcryptHashes() {
        int users = 0;
        for (Object[] user : fixtures.storedPasswords()) {
            String name = (String) user[0];
            String stored = (String) user[1];
            assertTrue(stored.startsWith("$2a$10$"), name);
            assertTrue(BcryptUtil.matches(name, stored), name); // the default password is the user name
            users++;
        }
        assertEquals(3, users);
    }
}
