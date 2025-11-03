package ru.practicum.http.handler;

import com.sun.net.httpserver.HttpExchange;
import ru.practicum.manager.TaskManager;
import ru.practicum.model.Epic;
import ru.practicum.model.Subtask;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.regex.Pattern;

public class EpicHandler extends BaseHttpHandler {
    private final TaskManager taskManager;

    public EpicHandler(TaskManager taskManager) {
        this.taskManager = taskManager;
    }

    @Override
    public void handle(HttpExchange h) throws IOException {
        try {
            String path = h.getRequestURI().getPath();
            HttpMethod httpMethod;

            try {
                httpMethod = HttpMethod.valueOf(h.getRequestMethod());
            } catch (IllegalArgumentException e) {
                sendResponse(h, "{\"error\":\"Method not allowed\"}", 405);
                return;
            }

            switch (httpMethod) {
                case GET -> {
                    if ("/epics".equals(path)) {
                        List<Epic> epics = taskManager.getEpics();
                        String json = GSON.toJson(epics);
                        sendText(h, json);
                        return;
                    }

                    if (Pattern.matches("/epics/\\d+", path)) {
                        int id = Integer.parseInt(path.split("/")[2]);
                        Epic epic = taskManager.getEpicByID(id);
                        if (epic == null) {
                            sendNotFound(h);
                            return;
                        }
                        String json = GSON.toJson(epic);
                        sendText(h, json);
                        return;
                    }

                    if (Pattern.matches("/epics/\\d+/subtasks", path)) {
                        int id = Integer.parseInt(path.split("/")[2]);
                        if (taskManager.getEpicByID(id) == null) {
                            sendNotFound(h);
                            return;
                        }
                        List<Subtask> subtasks = taskManager.getEpicSubtasks(id);
                        String json = GSON.toJson(subtasks);
                        sendText(h, json);
                        return;
                    }

                    sendResponse(h, "{\"error\":\"Not found\"}", 404);
                }

                case POST -> {
                    if ("/epics".equals(path)) {
                        String body = new String(h.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
                        Epic epic = GSON.fromJson(body, Epic.class);
                        int id = taskManager.addEpic(epic);
                        sendResponse(h, "{\"id\":" + id + "}", 201);
                        return;
                    }

                    if (Pattern.matches("/epics/\\d+", path)) {
                        int id = Integer.parseInt(path.split("/")[2]);
                        String body = new String(h.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
                        Epic epic = GSON.fromJson(body, Epic.class);
                        epic.setId(id);
                        if (!taskManager.updateEpic(epic)) {
                            sendNotFound(h);
                            return;
                        }
                        h.sendResponseHeaders(204, -1);
                        h.close();
                        return;
                    }

                    sendResponse(h, "{\"error\":\"Not found\"}", 404);
                }

                case DELETE -> {
                    if ("/epics".equals(path)) {
                        taskManager.deleteEpics();
                        h.sendResponseHeaders(204, -1);
                        h.close();
                        return;
                    }

                    if (Pattern.matches("/epics/\\d+", path)) {
                        int id = Integer.parseInt(path.split("/")[2]);
                        if (!taskManager.deleteEpicByID(id)) {
                            sendNotFound(h);
                            return;
                        }
                        h.sendResponseHeaders(204, -1);
                        h.close();
                        return;
                    }

                    sendResponse(h, "{\"error\":\"Not found\"}", 404);
                }

                default -> sendResponse(h, "{\"error\":\"Method not allowed\"}", 405);
            }
        } catch (Exception e) {
            sendServerError(h);
        }
    }
}
