package com.taskforge.taskforge_api.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.taskforge.taskforge_api.exception.InvalidTransitionException;
import com.taskforge.taskforge_api.exception.TaskNotFoundException;
import com.taskforge.taskforge_api.model.Status;
import com.taskforge.taskforge_api.model.Story;
import com.taskforge.taskforge_api.repository.TaskRepository;

@ExtendWith(MockitoExtension.class)
class TaskServiceTest {

    @Mock
    private TaskRepository taskRepository;

    @InjectMocks
    private TaskService taskService;

    @Test
    void advance_movesTodoToInProgress() throws Exception {
        Story story = new Story("Write tests");
        when(taskRepository.findById(1)).thenReturn(Optional.of(story));

        taskService.advance(1);

        assertEquals(Status.IN_PROGRESS, story.getStatus());
    }

    @Test
    void advance_missingTask_throwsNotFound() {
        when(taskRepository.findById(99)).thenReturn(Optional.empty());

        assertThrows(TaskNotFoundException.class, () -> taskService.advance(99));
    }

    @Test
    void advance_doneTask_throwsInvalidTransition() throws Exception {
        Story story = new Story("Already done");
        story.moveToNext();
        story.moveToNext();
        when(taskRepository.findById(2)).thenReturn(Optional.of(story));

        assertThrows(InvalidTransitionException.class, () -> taskService.advance(2));
    }

    @Test
    void rename_changesTitle() {
        Story story = new Story("Old title");
        when(taskRepository.findById(3)).thenReturn(Optional.of(story));

        taskService.rename(3, "New title");

        assertEquals("New title", story.getTitle());
    }
}