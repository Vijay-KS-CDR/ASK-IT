package com.example.uniquemessage;

import com.example.uniquemessage.data.SmsDeletionManager;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;

public class SmsDeletionManagerTest {

    @Test
    public void testIsDefaultSmsAppNullContext() {
        assertFalse(SmsDeletionManager.isDefaultSmsApp(null));
    }

    @Test
    public void testDeleteConversationNullContext() {
        assertEquals(0, SmsDeletionManager.deleteConversationFromSystem(null, "9876543210"));
        assertEquals(0, SmsDeletionManager.deleteConversationFromSystem(null, ""));
    }

    @Test
    public void testDeleteBinConversationsNullContext() {
        assertEquals(0, SmsDeletionManager.deleteBinConversationsFromSystem(null, null));
    }
}
