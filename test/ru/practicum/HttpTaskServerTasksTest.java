package ru.practicum;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import ru.practicum.http.LocalDateTimeAdapter;
import ru.practicum.http.DurationAdapter;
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
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class HttpTaskServerTasksTest {

    private TaskManager manager;
    private HttpTaskServer server;
    private static final Gson GSON = new GsonBuilder()
            .registerTypeAdapter(LocalDateTime.class, new LocalDateTimeAdapter())
            .registerTypeAdapter(Duration.class, new DurationAdapter())
            .create();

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
    void shouldAddNewTaskSuccessfully() throws IOException, InterruptedException {
        Task task = new Task("Купить хлеб", "В магазине за углом");
        task.setStatus(Status.NEW);
        task.setStartTime(LocalDateTime.of(2025, 11, 2, 10, 0));
        task.setDuration(Duration.ofMinutes(15));

        String json = GSON.toJson(task);

        HttpClient client = HttpClient.newHttpClient();
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create("http://localhost:8080/tasks"))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(json))
                .build();

        HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
        assertEquals(201, response.statusCode());

        List<Task> tasks = manager.getTasks();
        assertEquals(1, tasks.size());
        assertEquals("Купить хлеб", tasks.get(0).getName());
        assertEquals(LocalDateTime.of(2025, 11, 2, 10, 0), tasks.get(0).getStartTime());
        assertEquals(15, tasks.get(0).getDuration().toMinutes());
    }

    @Test
    void shouldReturn406WhenAddingIntersectingTask() throws IOException, InterruptedException {
        Task task1 = new Task("Задача 1", "Описание");
        task1.setStatus(Status.NEW);
        task1.setStartTime(LocalDateTime.of(2025, 11, 2, 10, 0));
        task1.setDuration(Duration.ofMinutes(30));
        manager.addTask(task1);

        Task task2 = new Task("Задача 2", "Описание");
        task2.setStatus(Status.NEW);
        task2.setStartTime(LocalDateTime.of(2025, 11, 2, 10, 20));
        task2.setDuration(Duration.ofMinutes(20));

        String json = GSON.toJson(task2);

        HttpClient client = HttpClient.newHttpClient();
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create("http://localhost:8080/tasks"))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(json))
                .build();

        HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
        assertEquals(406, response.statusCode());
        assertTrue(response.body().contains("intersects"));

        assertEquals(1, manager.getTasks().size());
    }

    @Test
    void shouldGetTaskById() throws IOException, InterruptedException {
        Task task = new Task("Тестовая задача", "Описание");
        task.setStatus(Status.NEW);
        int id = manager.addTask(task);

        HttpClient client = HttpClient.newHttpClient();
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create("http://localhost:8080/tasks/" + id))
                .GET()
                .build();

        HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
        assertEquals(200, response.statusCode());
        assertTrue(response.body().contains("Тестовая задача"));
    }

    @Test
    void shouldReturn404ForNonExistentTask() throws IOException, InterruptedException {
        HttpClient client = HttpClient.newHttpClient();
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create("http://localhost:8080/tasks/999"))
                .GET()
                .build();

        HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
        assertEquals(404, response.statusCode());
    }
}
