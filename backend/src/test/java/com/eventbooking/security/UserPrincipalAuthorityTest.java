package com.eventbooking.security;

import com.eventbooking.domain.entity.User;
import com.eventbooking.domain.enums.Role;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.GrantedAuthority;

import static org.assertj.core.api.Assertions.assertThat;

class UserPrincipalAuthorityTest {

    @Test
    void authoritiesUseTheRolePrefixThatHasRoleExpects() {
        assertThat(authoritiesFor(Role.ADMIN)).containsExactly("ROLE_ADMIN");
        assertThat(authoritiesFor(Role.USER)).containsExactly("ROLE_USER");
    }

    private static Iterable<String> authoritiesFor(Role role) {
        User user = User.builder()
                .fullName("Test")
                .email(role.name().toLowerCase() + "@eventbooking.test")
                .password("placeholder")
                .role(role)
                .build();
        return UserPrincipal.from(user).getAuthorities().stream().map(GrantedAuthority::getAuthority).toList();
    }
}
