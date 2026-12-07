package com.taskforge.taskforge_api.repository;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Optional;
import java.util.TimeZone;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.dao.DataIntegrityViolationException;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import com.taskforge.taskforge_api.model.Bug;
import com.taskforge.taskforge_api.model.Status;
import com.taskforge.taskforge_api.model.Story;
import com.taskforge.taskforge_api.model.Task;
import com.taskforge.taskforge_api.model.User;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Testcontainers
class RepositoryIntegrationTest {

    static {
        TimeZone.setDefault(TimeZone.getTimeZone("Asia/Kolkata"));
    }

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:16");

    @Autowired
    private TaskRepository taskRepository;

    @Autowired
    private UserRepository userRepository;

    @Test
    void findByStatus_returnsOnlyMatchingTasks() throws Exception {
        taskRepository.save(new Story("Todo task"));
        Bug started = new Bug("Started bug");
        started.moveToNext();
        taskRepository.save(started);

        List<Task> result = taskRepository.findByStatus(Status.TODO);

        assertEquals(1, result.size());
        assertEquals("Todo task", result.get(0).getTitle());
    }

    @Test
    void findByEmail_findsExistingUser_andEmptyForUnknown() {
        userRepository.save(new User("Test User", "test@example.com"));

        Optional<User> found = userRepository.findByEmail("test@example.com");
        Optional<User> missing = userRepository.findByEmail("nobody@example.com");

        assertTrue(found.isPresent());
        assertTrue(missing.isEmpty());
    }

    @Test
    void duplicateEmail_isRejectedByDatabase() {
        userRepository.saveAndFlush(new User("First", "same@example.com"));

        assertThrows(DataIntegrityViolationException.class,
                () -> userRepository.saveAndFlush(new User("Second", "same@example.com")));
    }
}