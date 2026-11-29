package dev.enodia.spaces.demo;

import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;

import static org.junit.Assert.*;

public class SavedSessionTest {
    @Test
    public void savingTheSameMessageTwiceKeepsOneItemAndItsLists() {
        SavedSession session = new SavedSession();
        SavedSession.Reference first = new SavedSession.Reference(SavedSession.Source.CHAT, "chat", "42");
        SavedSession.Reference equivalent = new SavedSession.Reference(SavedSession.Source.CHAT, "chat", "42");
        SavedSession.Item original = session.save(first, "Original", "Body");
        session.assign(first, "work", true);

        assertSame(original, session.save(equivalent, "Duplicate", "Changed"));
        assertEquals(1, session.items(null).size());
        assertEquals(Collections.singleton("work"), original.lists());
        assertThrows(UnsupportedOperationException.class, () -> original.lists().clear());
    }

    @Test
    public void messageIdentityIncludesItsChatAndSource() {
        SavedSession session = new SavedSession();
        SavedSession.Reference a = new SavedSession.Reference(SavedSession.Source.CHAT, "first", "42");
        SavedSession.Reference b = new SavedSession.Reference(SavedSession.Source.CHAT, "second", "42");
        SavedSession.Reference c = new SavedSession.Reference(SavedSession.Source.POST, "first", "42");
        session.save(a, "A", "");
        session.save(b, "B", "");
        session.save(c, "C", "");

        assertEquals(3, session.items(null).size());
        assertEquals("C", session.items(null).get(0).title);
        assertTrue(session.remove(b));
        assertTrue(session.contains(a));
        assertTrue(session.contains(c));
    }

    @Test
    public void oneSavedItemCanBelongToSeveralIndependentLists() {
        SavedSession session = new SavedSession();
        SavedSession.Reference reference = new SavedSession.Reference(SavedSession.Source.POST, "live", "post");
        session.save(reference, "Post", "Text");
        session.assign(reference, "work", true);
        session.assign(reference, "ideas", true);
        session.assign(reference, "work", false);

        assertTrue(session.items("work").isEmpty());
        assertEquals(1, session.items("ideas").size());
        assertEquals(1, session.items(null).size());
        assertThrows(IllegalArgumentException.class, () -> session.assign(
                new SavedSession.Reference(SavedSession.Source.CHAT, "chat", "missing"), "work", true));
    }

    @Test
    public void listRenamePreservesAssignmentsAndUniqueIdentity() {
        SavedSession session = new SavedSession();
        SavedSession.UserList first = session.createList("  Ideas  ", "", SavedSession.ListIcon.IDEA, 1);
        SavedSession.UserList second = session.createList("Ideas", "", SavedSession.ListIcon.WORK, 2);
        SavedSession.Reference reference = new SavedSession.Reference(SavedSession.Source.NOTE, "self", "note");
        session.save(reference, "Note", "");
        session.assign(reference, first.id, true);
        session.updateList(first, "Project", "", SavedSession.ListIcon.WORK, 3);

        assertNotEquals(first.id, second.id);
        assertEquals("Ideas", first.name);
        assertEquals("Project", session.createdLists().get(0).name);
        assertEquals(1, session.items(first.id).size());
        assertTrue(session.items(second.id).isEmpty());
        assertThrows(IllegalArgumentException.class,
                () -> session.createList("  ", "", SavedSession.ListIcon.FOLDER, 0));
    }

    @Test
    public void checklistSaveIsIdempotentAndProgressDoesNotAlterSource() {
        SavedSession session = new SavedSession();
        assertTrue(session.saveChecklist("post", "Checklist", Arrays.asList("One", "Two")));
        assertFalse(session.saveChecklist("post", "Duplicate", Collections.singletonList("Other")));
        FeedData.SavedChecklist checklist = session.checklists().get(0);

        session.updateChecklist(checklist, 0, true);
        assertTrue(session.checklistDone(checklist, 0));
        assertFalse(session.checklistDone(checklist, 1));
        assertFalse(checklist.items.get(0).done);
        session.updateChecklist(checklist, 0, false);
        assertFalse(session.checklistDone(checklist, 0));
    }
}
