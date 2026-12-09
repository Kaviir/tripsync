package com.tripsync.auth;

import com.tripsync.auth.service.LoginAttemptService;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class LoginAttemptServiceTest {

    @Test
    void blocksAfterFiveFailuresAndResetsOnSuccess(){
        LoginAttemptService service = new LoginAttemptService();
        String key = service.key("1.2.3.4", "User@Example.com");

        for (int i = 0; i < 5; i++){
            assertDoesNotThrow(() -> service.checkAllowed(key));
            service.recordFailure(key);
        }
        ResponseStatusException ex = assertThrows(ResponseStatusException.class, () -> service.checkAllowed(key));
        assertEquals(HttpStatus.TOO_MANY_REQUESTS, ex.getStatusCode());

        service.recordSuccess(key);
        assertDoesNotThrow(() -> service.checkAllowed(key));
    }

    @Test
    void keyIsCaseInsensitiveForEmail(){
        LoginAttemptService service = new LoginAttemptService();
        assertEquals(service.key("ip", "A@B.com"), service.key("ip", "a@b.com"));
    }
}
