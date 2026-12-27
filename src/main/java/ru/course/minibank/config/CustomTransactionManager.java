package ru.course.minibank.config;

public interface CustomTransactionManager {
    void execute(Runnable action);
}
