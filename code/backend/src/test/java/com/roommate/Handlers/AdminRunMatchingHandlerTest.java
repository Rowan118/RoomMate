package com.roommate.Handlers;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;

import com.roommate.Models.Match;
import com.roommate.Models.Student;
import com.roommate.Services.MatchingService;

class AdminRunMatchingHandlerTest extends AuthenticatedTestBase {

    private MatchingService matcher;
    private AdminRunMatchingHandler handler;

    @BeforeEach
    void setUp() throws Exception {
        matcher = mock(MatchingService.class);
        handler = new AdminRunMatchingHandler(users, sessions, preferences, matcher);
        // The logged-in test user is an admin unless a test says otherwise.
        when(users.getAccountTypeByEmail(EMAIL)).thenReturn("Admin");
    }
}
