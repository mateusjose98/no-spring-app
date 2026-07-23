package com.playground.vacation.bootstrap;

import com.fasterxml.jackson.databind.SerializationFeature;

import io.javalin.Javalin;
import io.javalin.json.JavalinJackson;

public final class JavalinFactory {

  private JavalinFactory() {
  }

  public static Javalin create(ApplicationInfo applicationInfo) {
    var jsonMapper = createJsonMapper();

    return Javalin.create(config -> {
      config.startup.showJavalinBanner = false;
      config.jsonMapper(jsonMapper);

      Routes.register(
          config.routes,
          applicationInfo);
    });
  }

  private static JavalinJackson createJsonMapper() {
    return new JavalinJackson()
        .updateMapper(mapper -> mapper.disable(
            SerializationFeature.WRITE_DATES_AS_TIMESTAMPS));
  }
}