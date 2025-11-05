package ru.practicum;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import ru.practicum.manager.InMemoryTaskManager;
import ru.practicum.manager.TaskManager;
import ru.practicum.model.Task;
import ru.practicum.model.Status;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

class HttpTaskServerPrioritizedTest {

    private TaskManager manager;
    private HttpTaskServer server;

    @BeforeEach
    void setUp() throws IOException {
        manager = new InMemoryTaskManager();
        server = new HttpTaskServer(manager);
        server.start();
    }

    @AfterEach
    void tearDown() {
        server.stop();
    }

    @Test
    void shouldReturnTasksSortedByStartTime() throws IOException, InterruptedException {
        Task later = new Task("Позже", "Описание");
        later.setStatus(Status.NEW);
        later.setStartTime(LocalDateTime.of(2025, 11, 2, 12, 0));
        later.setDuration(Duration.ofMinutes(30));
        manager.addTask(later);

        Task earlier = new Task("Раньше", "Описание");
        earlier.setStatus(Status.NEW);
        earlier.setStartTime(LocalDateTime.of(2025, 11, 2, 10, 0));
        earlier.setDuration(Duration.ofMinutes(30));
        manager.addTask(earlier);

        HttpClient client = HttpClient.newHttpClient();
        HttpResponse<String> response = client.send(
                HttpRequest.newBuilder()
                        .uri(URI.create("http://localhost:8080/prioritized"))
                        .GET()
                        .build(),
                HttpResponse.BodyHandlers.ofString()
        );

        assertEquals(200, response.statusCode());
        String body = response.body();
        assertTrue(body.indexOf("Раньше") < body.indexOf("Позже"));
    }
}
