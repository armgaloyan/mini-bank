package ru.course.minibank.config;

public class HibernateTransactionManager implements CustomTransactionManager {
    @Override
    public void execute(Runnable action) {
        var session = HibernateUtil.getSessionFactory().getCurrentSession();
        session.beginTransaction();
        try {
            action.run();
            session.getTransaction().commit();
        } catch (RuntimeException e) {
            session.getTransaction().rollback();
            throw e;
        }
    }
}
