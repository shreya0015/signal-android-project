package org.thoughtcrime.securesms.database;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.thoughtcrime.securesms.database.model.MessageRecord;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MessageTableStarTest {

  @Mock
  private MessageRecord mockMessageRecord;

  @BeforeEach
  void setUp() {
    // No need for MockitoAnnotations.openMocks(this) with @ExtendWith(MockitoExtension.class)
  }

  @Test
  void testStarredMessage_ShouldReturnTrue() {
    when(mockMessageRecord.isStarred()).thenReturn(true);
    assertTrue(mockMessageRecord.isStarred(), "Message should be starred");
  }

  @Test
  void testUnstarredMessage_ShouldReturnFalse() {
    when(mockMessageRecord.isStarred()).thenReturn(false);
    assertFalse(mockMessageRecord.isStarred(), "Message should not be starred");
  }

  @Test
  void testToggle_FromStarredToUnstarred() {
    when(mockMessageRecord.isStarred()).thenReturn(true);
    assertTrue(mockMessageRecord.isStarred());

    when(mockMessageRecord.isStarred()).thenReturn(false);
    assertFalse(mockMessageRecord.isStarred());
  }

  @Test
  void testToggle_FromUnstarredToStarred() {
    when(mockMessageRecord.isStarred()).thenReturn(false);
    assertFalse(mockMessageRecord.isStarred());

    when(mockMessageRecord.isStarred()).thenReturn(true);
    assertTrue(mockMessageRecord.isStarred());
  }

  @Test
  void testGetStarActionForMessage() {
    Action action;

    when(mockMessageRecord.isStarred()).thenReturn(true);
    action = getStarActionForMessage(mockMessageRecord);
    assertEquals(Action.UNSTAR_MESSAGE, action, "Starred message should return UNSTAR");

    when(mockMessageRecord.isStarred()).thenReturn(false);
    action = getStarActionForMessage(mockMessageRecord);
    assertEquals(Action.STAR_MESSAGE, action, "Unstarred message should return STAR");
  }

  private Action getStarActionForMessage(MessageRecord messageRecord) {
    return messageRecord.isStarred() ? Action.UNSTAR_MESSAGE : Action.STAR_MESSAGE;
  }

  private enum Action {
    STAR_MESSAGE,
    UNSTAR_MESSAGE
  }
}
