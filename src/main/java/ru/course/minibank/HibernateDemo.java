package ru.course.minibank;

import org.hibernate.Session;
import ru.course.minibank.config.HibernateUtil;
import ru.course.minibank.domain.Account;
import ru.course.minibank.domain.Transfer;

import java.math.BigDecimal;

public class HibernateDemo {
    public static void main(String[] args) {
        showLazyLoading();
        System.out.println("-------------");
        showProxy();
        System.out.println("-------------");
        showFirstLevelCache();
        System.out.println("-------------");
        showDirtyChecking();
        System.out.println("-------------");
        showNPlusOne();

    }

    private static void showNPlusOne() {
        System.out.println("N+1");
        try (var session = HibernateUtil.getSessionFactory().openSession()) {
            session.createQuery("SELECT t FROM Transfer t", Transfer.class).list();
        }
        System.out.println("-----");
        System.out.println("Решение через Fetch");
        try (var session = HibernateUtil.getSessionFactory().openSession()) {
            session.createQuery("SELECT t FROM Transfer t JOIN FETCH t.fromAccount JOIN FETCH t.toAccount", Transfer.class).list();
        }
    }

    private static void showDirtyChecking() {
        try (var session = HibernateUtil.getSessionFactory().openSession()) {
            System.out.println("Dirty checking");
            session.beginTransaction();
            Account account1 = session.find(Account.class, 1L);
            account1.setBalance(account1.getBalance().add(BigDecimal.valueOf(500)));
            session.getTransaction().commit();
            session.beginTransaction();
            account1.setBalance(account1.getBalance().subtract(BigDecimal.valueOf(500)));
            session.getTransaction().commit();
        }
    }

    private static void showFirstLevelCache() {
        System.out.println("First Level Cache");
        try (var session = HibernateUtil.getSessionFactory().openSession()) {
            Account account1 = session.find(Account.class, 1L);
            System.out.println("Выполняем запрос второй раз");
            Account account2 = session.find(Account.class, 1L);
            System.out.println("Равны ли объекты ?");
            System.out.println(account1 == account2);
        }
    }

    private static void showProxy() {
        try (var session = HibernateUtil.getSessionFactory().openSession()) {
            System.out.println("Proxy");
            Account account = session.find(Account.class, 1L);
            System.out.println(account.getClient().getClass());
        }
    }

    private static void showLazyLoading() {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            System.out.println("Lazy loading");
            Account account = session.find(Account.class, 1L);
            System.out.println("Обращение к ленивой зависимости:");
            System.out.println(account.getClient().getFullName());
        }
    }
}
