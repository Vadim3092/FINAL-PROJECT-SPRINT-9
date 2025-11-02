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

import static org.junit.jupiter.api.Assertions.*;

class HttpTaskServerHistoryTest {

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
    void shouldAddTaskToHistoryAfterGetById() throws IOException, InterruptedException {
        Task task = new Task("История", "Проверка");
        task.setStatus(Status.NEW);
        int id = manager.addTask(task);

        HttpClient client = HttpClient.newHttpClient();
        client.send(
                HttpRequest.newBuilder()
                        .uri(URI.create("http://localhost:8080/tasks/" + id))
                        .GET()
                        .build(),
                HttpResponse.BodyHandlers.ofString()
        );

        HttpResponse<String> historyResponse = client.send(
                HttpRequest.newBuilder()
                        .uri(URI.create("http://localhost:8080/history"))
                        .GET()
                        .build(),
                HttpResponse.BodyHandlers.ofString()
        );

        assertEquals(200, historyResponse.statusCode());
        assertTrue(historyResponse.body().contains("История"));
    }
}
