package com.roommate.Handlers;

import java.io.FileNotFoundException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Locale;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;
import com.sun.net.httpserver.HttpExchange;

final class RaEmailHandler implements ApiEndpoint {
    // class to handle checking whether an email is in the list of valid emails for
    // RA accounts
    // As we have no other way to check whether someone is an RA, these are just
    // going to be hardcoded emails in a .json
    // For testing, clear the database and use one of the emails in emailList.json

    // same code we have in every API request...
    @Override
    public void handle(HttpExchange exchange) throws Exception {
        // Read the email, check whether it is not null
        JsonObject body = ApiRouter.readBody(exchange);
        if (!body.has("email") || !body.get("email").isJsonPrimitive()) {
            ApiRouter.sendJson(exchange, 400, ApiRouter.error("Email is required"));
            return;
        }

        String email = body.get("email").getAsString().trim().toLowerCase(Locale.ROOT);
        String confDir = System.getenv().getOrDefault("CONF_DIR", "configuration");
        Path listPath = Paths.get(confDir, "emailList.json");

        // Read emailList.json and compare to the given email. Return true if email is
        // in the list
        try (var reader = Files.newBufferedReader(listPath, StandardCharsets.UTF_8)) {
            JsonObject list = JsonParser.parseReader(reader).getAsJsonObject();
            JsonArray entries = list.getAsJsonArray("emails");

            boolean valid = false;
            for (JsonElement entry : entries) {
                String listedEmail = entry.getAsJsonObject()
                        .get("email").getAsString().trim().toLowerCase(Locale.ROOT);
                if (listedEmail.equals(email)) {
                    valid = true;
                    break;
                }
            }

            // send boolean response back to the frontend for credential database submission
            // or error handling
            ApiRouter.sendJson(exchange, 200, new JsonPrimitive(valid));
        } catch (FileNotFoundException e) {
            e.printStackTrace();
            ApiRouter.sendJson(exchange, 500,
                    ApiRouter.error("Server configuration error: Could not read RA email list."));
        } catch (Exception e) {
            e.printStackTrace();
            ApiRouter.sendJson(exchange, 500, ApiRouter.error("Error when handling an RA account request."));
        }
    }

    @Override
    public String getMethod() {
        return "POST";
    }

    @Override
    public String getPath() {
        return "/api/ra_emails";
    }

}