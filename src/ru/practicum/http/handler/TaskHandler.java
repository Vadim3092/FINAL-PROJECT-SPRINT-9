package ru.practicum.http.handler;

import com.sun.net.httpserver.HttpExchange;
import ru.practicum.manager.TaskManager;
import ru.practicum.model.Task;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;

public class TaskHandler extends BaseHttpHandler {
    private final TaskManager taskManager;

    public TaskHandler(TaskManager taskManager) {
        this.taskManager = taskManager;
    }

    @Override
    public void handle(HttpExchange h) throws IOException {
        try {
            String path = h.getRequestURI().getPath();
            String method = h.getRequestMethod();

            if ("GET".equals(method) && "/tasks".equals(path)) {
                List<Task> tasks = taskManager.getTasks();
                String json = GSON.toJson(tasks);
                sendText(h, json);
                return;
            }

            if ("GET".equals(method) && path.matches("/tasks/\\d+")) {
                int id = Integer.parseInt(path.split("/")[2]);
                Task task = taskManager.getTaskByID(id);
                if (task == null) {
                    sendNotFound(h);
                    return;
                }
                String json = GSON.toJson(task);
                sendText(h, json);
                return;
            }

            if ("POST".equals(method) && "/tasks".equals(path)) {
                String body = new String(h.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
                Task task = GSON.fromJson(body, Task.class);
                int id = taskManager.addTask(task);
                if (id == -1) {
                    sendHasInteractions(h);
                    return;
                }
                sendResponse(h, "{\"id\":" + id + "}", 201);
                return;
            }

            if ("DELETE".equals(method) && "/tasks".equals(path)) {
                taskManager.deleteTasks();
                h.sendResponseHeaders(204, -1);
                h.close();
                return;
            }

            sendResponse(h, "{\"error\":\"Method not allowed\"}", 405);
        } catch (Exception e) {
            sendServerError(h);
        }
    }
}
