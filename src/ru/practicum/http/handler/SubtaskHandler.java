package ru.practicum.http.handler;

import com.sun.net.httpserver.HttpExchange;
import ru.practicum.manager.TaskManager;
import ru.practicum.model.Subtask;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;

public class SubtaskHandler extends BaseHttpHandler {
    private final TaskManager taskManager;

    public SubtaskHandler(TaskManager taskManager) {
        this.taskManager = taskManager;
    }

    @Override
    public void handle(HttpExchange h) throws IOException {
        try {
            String path = h.getRequestURI().getPath();
            String method = h.getRequestMethod();

            if ("GET".equals(method) && "/subtasks".equals(path)) {
                List<Subtask> subtasks = taskManager.getSubtasks();
                String json = GSON.toJson(subtasks);
                sendText(h, json);
                return;
            }

            if ("GET".equals(method) && path.matches("/subtasks/\\d+")) {
                int id = Integer.parseInt(path.split("/")[2]);
                Subtask subtask = taskManager.getSubtaskByID(id);
                if (subtask == null) {
                    sendNotFound(h);
                    return;
                }
                String json = GSON.toJson(subtask);
                sendText(h, json);
                return;
            }

            if ("POST".equals(method) && "/subtasks".equals(path)) {
                String body = new String(h.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
                Subtask subtask = GSON.fromJson(body, Subtask.class);
                int id = taskManager.addSubtask(subtask);
                if (id == -1) {
                    sendHasInteractions(h);
                    return;
                }
                sendResponse(h, "{\"id\":" + id + "}", 201);
                return;
            }

            if ("POST".equals(method) && path.matches("/subtasks/\\d+")) {
                int id = Integer.parseInt(path.split("/")[2]);
                String body = new String(h.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
                Subtask subtask = GSON.fromJson(body, Subtask.class);
                subtask.setId(id);
                boolean updated = taskManager.updateSubtask(subtask);
                if (!updated) {
                    if (taskManager.getSubtaskByID(id) == null) {
                        sendNotFound(h);
                    } else {
                        sendHasInteractions(h);
                    }
                    return;
                }
                h.sendResponseHeaders(204, -1);
                h.close();
                return;
            }

            if ("DELETE".equals(method) && "/subtasks".equals(path)) {
                taskManager.deleteSubtasks();
                h.sendResponseHeaders(204, -1);
                h.close();
                return;
            }

            if ("DELETE".equals(method) && path.matches("/subtasks/\\d+")) {
                int id = Integer.parseInt(path.split("/")[2]);
                if (!taskManager.deleteSubtaskByID(id)) {
                    sendNotFound(h);
                    return;
                }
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
