package com.molfusion.unit;

import com.molfusion.config.SecurityConfig;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

@DisplayName("SecurityConfig 单元测试")
class SecurityConfigTest {

    @Test
    @DisplayName("UserDetailsService 拒绝表单登录用户查询")
    void shouldRejectUserLookup() {
        SecurityConfig config = new SecurityConfig();
        UserDetailsService userDetailsService = config.userDetailsService();
        assertNotNull(userDetailsService);
        assertThrows(UsernameNotFoundException.class, () -> userDetailsService.loadUserByUsername("admin"));
    }
}
