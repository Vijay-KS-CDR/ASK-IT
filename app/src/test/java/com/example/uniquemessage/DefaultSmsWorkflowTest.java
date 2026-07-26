package com.example.uniquemessage;

import com.example.uniquemessage.MessagesListActivity.PendingAction;
import com.example.uniquemessage.data.SmsDeletionManager;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;

public class DefaultSmsWorkflowTest {

    @Test
    public void testPendingActionEnumValues() {
        assertEquals(3, PendingAction.values().length);
        assertEquals(PendingAction.NONE, PendingAction.valueOf("NONE"));
        assertEquals(PendingAction.DELETE_CONVERSATION, PendingAction.valueOf("DELETE_CONVERSATION"));
        assertEquals(PendingAction.EMPTY_BIN, PendingAction.valueOf("EMPTY_BIN"));
    }

    @Test
    public void testSmsDeletionManagerNullSafety() {
        assertFalse(SmsDeletionManager.isDefaultSmsApp(null));
        assertEquals(0, SmsDeletionManager.deleteConversationFromSystem(null, "12345"));
        assertEquals(0, SmsDeletionManager.deleteBinConversationsFromSystem(null, null));
    }
}
