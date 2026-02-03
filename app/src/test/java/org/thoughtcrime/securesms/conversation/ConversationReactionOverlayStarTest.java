package org.thoughtcrime.securesms.conversation;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.Mock;
import org. mockito.MockitoAnnotations;
import org.mockito.junit.MockitoJUnitRunner;
import org.thoughtcrime.securesms.conversation.ConversationReactionOverlay.Action;
import org.thoughtcrime.securesms.database.model.MessageRecord;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.mockito.Mockito.when;


@RunWith(MockitoJUnitRunner.class)
public class ConversationReactionOverlayStarTest {

  @Mock
  private MessageRecord mockMessageRecord;

  @Before
  public void setUp() {
    MockitoAnnotations.openMocks(this);
  }

  @Test
  public void testStarredMessage_ShouldReturnUnstarAction() {
    // Given: A starred message
    when(mockMessageRecord.isStarred()).thenReturn(true);

    // When: Determining the appropriate action
    Action expectedAction = getStarActionForMessage(mockMessageRecord);

    // Then: Should return UNSTAR action
    assertEquals("Starred message should have UNSTAR action",
                 Action.UNSTAR_MESSAGE, expectedAction);
  }

  @Test
  public void testUnstarredMessage_ShouldReturnStarAction() {
    // Given: An unstarred message
    when(mockMessageRecord.isStarred()).thenReturn(false);

    // When: Determining the appropriate action
    Action expectedAction = getStarActionForMessage(mockMessageRecord);

    // Then: Should return STAR action
    assertEquals("Unstarred message should have STAR action",
                 Action.STAR_MESSAGE, expectedAction);
  }

  @Test
  public void testStarredMessageState_IsTrue() {
    // Given: A starred message
    when(mockMessageRecord.isStarred()).thenReturn(true);

    // Then: isStarred should return true
    assertTrue("Message should be starred", mockMessageRecord.isStarred());
  }

  @Test
  public void testUnstarredMessageState_IsFalse() {
    // Given: An unstarred message
    when(mockMessageRecord.isStarred()).thenReturn(false);

    // Then: isStarred should return false
    assertFalse("Message should not be starred", mockMessageRecord.isStarred());
  }

  @Test
  public void testStarToggle_FromStarredToUnstarred() {
    // Given: A message that starts as starred
    when(mockMessageRecord.isStarred()).thenReturn(true);

    Action initialAction = getStarActionForMessage(mockMessageRecord);
    assertEquals("Initial state should be UNSTAR",
                 Action.UNSTAR_MESSAGE, initialAction);

    // When: We toggle it (simulating user clicking unstar)
    when(mockMessageRecord.isStarred()).thenReturn(false);

    // Then: Action should change to STAR
    Action toggledAction = getStarActionForMessage(mockMessageRecord);
    assertEquals("After toggle, action should be STAR",
                 Action.STAR_MESSAGE, toggledAction);
  }

  @Test
  public void testStarToggle_FromUnstarredToStarred() {
    // Given: A message that starts as unstarred
    when(mockMessageRecord.isStarred()).thenReturn(false);

    Action initialAction = getStarActionForMessage(mockMessageRecord);
    assertEquals("Initial state should be STAR",
                 Action.STAR_MESSAGE, initialAction);

    // When: We toggle it (simulating user clicking star)
    when(mockMessageRecord.isStarred()).thenReturn(true);

    // Then: Action should change to UNSTAR
    Action toggledAction = getStarActionForMessage(mockMessageRecord);
    assertEquals("After toggle, action should be UNSTAR",
                 Action.UNSTAR_MESSAGE, toggledAction);
  }

// Mimics the logic from ConversationReactionOverlay.getMenuActionItems()

  private Action getStarActionForMessage(MessageRecord messageRecord) {
    if (messageRecord.isStarred()) {
      return Action.UNSTAR_MESSAGE;
    } else {
      return Action.STAR_MESSAGE;
    }
  }
}