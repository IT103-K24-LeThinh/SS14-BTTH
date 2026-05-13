package com.rikkei.btth.repository;

import com.rikkei.btth.entity.Account;
import jakarta.persistence.EntityManagerFactory;
import java.math.BigDecimal;
import java.util.List;
import org.hibernate.Session;
import org.hibernate.SessionFactory;
import org.springframework.stereotype.Repository;

@Repository
public class AccountRepository {

    private final SessionFactory sessionFactory;

    public AccountRepository(EntityManagerFactory entityManagerFactory) {
        this.sessionFactory = entityManagerFactory.unwrap(SessionFactory.class);
    }

    public Account findById(Long id) {
        return currentSession().get(Account.class, id);
    }

    public List<Account> findAll() {
        return currentSession()
                .createQuery("from Account", Account.class)
                .getResultList();
    }

    public void updateBalance(Long id, BigDecimal newBalance) {
        Account account = findById(id);
        if (account != null) {
            account.setBalance(newBalance);
            currentSession().merge(account);
        }
    }

    private Session currentSession() {
        return sessionFactory.getCurrentSession();
    }
}
