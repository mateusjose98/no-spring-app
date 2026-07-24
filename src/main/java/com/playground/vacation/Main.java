package com.playground.vacation;

import com.playground.vacation.bootstrap.ApplicationInfo;
import com.playground.vacation.bootstrap.ApplicationProperties;
import com.playground.vacation.bootstrap.DatabaseFactory;
import com.playground.vacation.bootstrap.JavalinFactory;
import com.playground.vacation.core.supplier.adapter.in.SupplierController;
import com.playground.vacation.core.supplier.adapter.out.JdbiSupplierRepository;
import com.playground.vacation.core.supplier.application.service.CreateSupplierService;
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
        var supplierRepository = new JdbiSupplierRepository(database.jdbi());
        var createUserService = new CreateUserService(userRepository);
        var getUserByIdService = new GetUserByIdService(userRepository);
        var createSupplierService = new CreateSupplierService(supplierRepository);

        var userController = new UserController(
                createUserService, getUserByIdService);
        var supplierController = new SupplierController(createSupplierService);

        var app = JavalinFactory.create(
                applicationInfo,
                userController,
                supplierController);

        Runtime.getRuntime().addShutdownHook(new Thread(database::close));
        app.start(8080);
    }
}