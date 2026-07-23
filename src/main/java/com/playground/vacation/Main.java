package com.playground.vacation;

import com.playground.vacation.bootstrap.ApplicationInfo;
import com.playground.vacation.bootstrap.JavalinFactory;

public final class Main {

    private Main() {
    }

    public static void main(String[] args) {
        var app = JavalinFactory.create(ApplicationInfo.load());
        app.start(8080);
    }
}