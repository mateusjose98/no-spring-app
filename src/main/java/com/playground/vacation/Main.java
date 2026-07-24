package com.playground.vacation;

import com.playground.vacation.bootstrap.ApplicationInfo;
import com.playground.vacation.bootstrap.ApplicationProperties;
import com.playground.vacation.bootstrap.DatabaseFactory;
import com.playground.vacation.bootstrap.JavalinFactory;
import com.playground.vacation.core.users.adapter.in.UserController;
import com.playground.vacation.core.users.adapter.out.JdbiUserRepository;
import com.playground.vacation.core.users.application.service.CreateUserService;
import com.playground.vacation.core.users.application.service.GetUserByIdService;

public final class Main {
    private Main() {
    }

    public static void main(String[] args) {
        var properties = ApplicationProperties.load();
        var applicationInfo = ApplicationInfo.from(properties);
        var database = DatabaseFactory.create(properties);
        var userRepository = new JdbiUserRepository(database.jdbi());
        var createUserService = new CreateUserService(userRepository);
        var getUserByIdService = new GetUserByIdService(userRepository);
        var userController = new UserController(createUserService, getUserByIdService);
        var app = JavalinFactory.create(
                applicationInfo,
                userController);

        Runtime.getRuntime().addShutdownHook(new Thread(database::close));
        app.start(8080);
    }
}