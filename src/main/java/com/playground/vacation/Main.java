package com.playground.vacation;

import com.playground.vacation.bootstrap.ApplicationInfo;
import com.playground.vacation.bootstrap.ApplicationProperties;
import com.playground.vacation.bootstrap.DatabaseFactory;
import com.playground.vacation.bootstrap.JavalinFactory;

public final class Main {

    private Main() {
    }

    public static void main(String[] args) {
        var properties = ApplicationProperties.load();

        var applicationInfo = ApplicationInfo.from(properties);
        var database = DatabaseFactory.create(properties);
        var app = JavalinFactory.create(applicationInfo);

        Runtime.getRuntime().addShutdownHook(
                new Thread(database::close));

        app.start(8080);
    }
}