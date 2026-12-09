package com.roommate.Handlers;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

import com.sun.net.httpserver.HttpExchange;

/**
 * Serves a JSON configuration file from the CONF_DIR.
 */
public class ConfigHandler implements ApiEndpoint {
    private final String filename;
    private final String httpPath;
    private final Path confDir;

    public ConfigHandler(String filename, String httpPath) {
         this(filename, httpPath, Paths.get(System.getenv().getOrDefault("CONF_DIR", "../../conf")));
    }

    ConfigHandler(String filename, String httpPath, Path confDir) {
        this.filename = filename;
        this.httpPath = httpPath;
        this.confDir = confDir;
    }

    @Override
    public String getMethod() {
        return "GET";
    }

    @Override
    public String getPath() {
        return httpPath;
    }

    @Override
    public void handle(HttpExchange exchange) throws Exception {
        Path configFilePath = confDir.resolve(filename);
        
        exchange.getResponseHeaders().set("Content-Type", "application/json; charset=utf-8");
        exchange.getResponseHeaders().set("Cache-Control", "no-store");
        
        byte[] bytes = Files.readAllBytes(configFilePath);
        exchange.sendResponseHeaders(200, bytes.length);
        exchange.getResponseBody().write(bytes);
        exchange.close();
    }
}