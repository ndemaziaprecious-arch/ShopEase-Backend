package com.commerce.backend;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import com.commerce.backend.user.entity.Role;
import com.commerce.backend.user.repository.RoleRepository;

@SpringBootTest
class BackendApplicationTests {

    @Autowired
    private RoleRepository roleRepository;


    @Test
    void contextLoads() {
    }


    @Test
    void shouldRetrieveAllInitialRoles() {

        long totalRoles = roleRepository.count();

        assertEquals(4, totalRoles);
    }


    @Test
    void shouldFindCustomerRole() {

        Role customerRole = roleRepository
                .findByName("CUSTOMER")
                .orElseThrow(() ->
                        new AssertionError("CUSTOMER role was not found")
                );

        assertEquals("CUSTOMER", customerRole.getName());
    }


    @Test
    void shouldFindAdminRole() {

        boolean adminExists = roleRepository.existsByName("ADMIN");

        assertTrue(adminExists);
    }

}