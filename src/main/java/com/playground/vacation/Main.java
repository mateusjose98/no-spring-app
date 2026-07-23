package com.playground.vacation;

import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.playground.vacation.bootstrap.Routes;
import io.javalin.Javalin;
import io.javalin.json.JavalinJackson;

public final class Main {

    private Main() {
    }

    public static void main(String[] args) {
        var app = Javalin.create(config -> {
            config.startup.showJavalinBanner = false;
            config.jsonMapper(
                    new JavalinJackson().updateMapper(mapper -> {
                        mapper.registerModule(new JavaTimeModule());
                        mapper.disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
                    }));
            Routes.register(config.routes);
        });
        app.start(8080);
    }
}