package com.rikkei.btth.repository;

import com.rikkei.btth.entity.TransactionLog;
import jakarta.persistence.EntityManagerFactory;
import java.util.List;
import org.hibernate.Session;
import org.hibernate.SessionFactory;
import org.springframework.stereotype.Repository;

@Repository
public class TransactionLogRepository {

    private final SessionFactory sessionFactory;

    public TransactionLogRepository(EntityManagerFactory entityManagerFactory) {
        this.sessionFactory = entityManagerFactory.unwrap(SessionFactory.class);
    }

    public void saveLog(TransactionLog log) {
        currentSession().persist(log);
    }

    public List<TransactionLog> findAll() {
        return currentSession()
                .createQuery("from TransactionLog order by createdAt desc", TransactionLog.class)
                .getResultList();
    }

    private Session currentSession() {
        return sessionFactory.getCurrentSession();
    }
}
