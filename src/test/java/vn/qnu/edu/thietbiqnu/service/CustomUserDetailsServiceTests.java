package vn.qnu.edu.thietbiqnu.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.Test;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import vn.qnu.edu.thietbiqnu.entity.Role;
import vn.qnu.edu.thietbiqnu.entity.User;
import vn.qnu.edu.thietbiqnu.repository.UserRepository;

class CustomUserDetailsServiceTests {

    @Test
    void adminLockedAccountIsAccountLocked() {
        UserRepository userRepository = mock(UserRepository.class);
        LoginAttemptService loginAttemptService = mock(LoginAttemptService.class);
        when(loginAttemptService.isLocked("QNU0123")).thenReturn(false);

        User user = new User();
        user.setUserCode("QNU0123");
        user.setPasswordHash("hash");
        user.setAdminLocked(true);
        Role role = new Role();
        role.setRoleName("USER");
        user.setRole(role);
        when(userRepository.findByUserCode("QNU0123")).thenReturn(java.util.Optional.of(user));

        CustomUserDetailsService service = new CustomUserDetailsService(userRepository, loginAttemptService);
        UserDetails details = service.loadUserByUsername("QNU0123");

        assertThat(details.isAccountNonLocked()).isFalse();
    }

    @Test
    void loginAttemptLockedAccountIsAccountLocked() {
        UserRepository userRepository = mock(UserRepository.class);
        LoginAttemptService loginAttemptService = mock(LoginAttemptService.class);
        when(loginAttemptService.isLocked("QNU0123")).thenReturn(true);

        User user = new User();
        user.setUserCode("QNU0123");
        user.setPasswordHash("hash");
        user.setAdminLocked(false);
        Role role = new Role();
        role.setRoleName("USER");
        user.setRole(role);
        when(userRepository.findByUserCode("QNÚ0123")).thenReturn(java.util.Optional.of(user));

        CustomUserDetailsService service = new CustomUserDetailsService(userRepository, loginAttemptService);
        UserDetails details = service.loadUserByUsername("QNÚ0123");

        assertThat(details.isAccountNonLocked()).isFalse();
        org.mockito.Mockito.verify(loginAttemptService).isLocked("QNU0123");
    }

    @Test
    void unlockedAccountIsNotAccountLocked() {
        UserRepository userRepository = mock(UserRepository.class);
        LoginAttemptService loginAttemptService = mock(LoginAttemptService.class);
        when(loginAttemptService.isLocked("QNU0123")).thenReturn(false);

        User user = new User();
        user.setUserCode("QNU0123");
        user.setPasswordHash("hash");
        user.setAdminLocked(false);
        Role role = new Role();
        role.setRoleName("USER");
        user.setRole(role);
        when(userRepository.findByUserCode("QNU0123")).thenReturn(java.util.Optional.of(user));

        CustomUserDetailsService service = new CustomUserDetailsService(userRepository, loginAttemptService);
        UserDetails details = service.loadUserByUsername("QNU0123");

        assertThat(details.isAccountNonLocked()).isTrue();
    }

    @Test
    void unknownAccountThrowsUsernameNotFoundException() {
        UserRepository userRepository = mock(UserRepository.class);
        LoginAttemptService loginAttemptService = mock(LoginAttemptService.class);
        when(userRepository.findByUserCode("NOPE999")).thenReturn(java.util.Optional.empty());

        CustomUserDetailsService service = new CustomUserDetailsService(userRepository, loginAttemptService);

        org.assertj.core.api.Assertions.assertThatThrownBy(() -> service.loadUserByUsername("NOPE999"))
                .isInstanceOf(UsernameNotFoundException.class);
    }
}
