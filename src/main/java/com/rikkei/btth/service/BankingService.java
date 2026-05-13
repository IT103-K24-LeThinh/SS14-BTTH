package com.rikkei.btth.service;

import com.rikkei.btth.entity.Account;
import com.rikkei.btth.entity.TransactionLog;
import com.rikkei.btth.entity.TransactionStatus;
import com.rikkei.btth.repository.AccountRepository;
import com.rikkei.btth.repository.TransactionLogRepository;
import jakarta.persistence.EntityManagerFactory;
import java.math.BigDecimal;
import java.util.List;
import org.hibernate.Session;
import org.hibernate.SessionFactory;
import org.hibernate.Transaction;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class BankingService {

    private static final Logger logger = LoggerFactory.getLogger(BankingService.class);

    private final SessionFactory sessionFactory;
    private final AccountRepository accountRepository;
    private final TransactionLogRepository transactionLogRepository;

    public BankingService(EntityManagerFactory entityManagerFactory,
                          AccountRepository accountRepository,
                          TransactionLogRepository transactionLogRepository) {
        this.sessionFactory = entityManagerFactory.unwrap(SessionFactory.class);
        this.accountRepository = accountRepository;
        this.transactionLogRepository = transactionLogRepository;
    }

    public List<Account> getAccounts() {
        Session session = sessionFactory.getCurrentSession();
        Transaction tx = session.beginTransaction();
        try {
            List<Account> accounts = accountRepository.findAll();
            tx.commit();
            return accounts;
        } catch (Exception ex) {
            rollbackQuietly(tx);
            throw ex;
        } finally {
            closeSessionQuietly(session);
        }
    }

    public List<TransactionLog> getLogs() {
        Session session = sessionFactory.getCurrentSession();
        Transaction tx = session.beginTransaction();
        try {
            List<TransactionLog> logs = transactionLogRepository.findAll();
            tx.commit();
            return logs;
        } catch (Exception ex) {
            rollbackQuietly(tx);
            throw ex;
        } finally {
            closeSessionQuietly(session);
        }
    }

    public void transferMoney(Long fromId, Long toId, double amount) {
        transferMoney(fromId, toId, amount, false);
    }

    public void transferMoney(Long fromId, Long toId, double amount, boolean simulateFailure) {
        Session session = sessionFactory.getCurrentSession();
        Transaction tx = session.beginTransaction();
        try {
            validateTransfer(fromId, toId, amount);

            Account fromAccount = accountRepository.findById(fromId);
            Account toAccount = accountRepository.findById(toId);

            if (fromAccount == null || toAccount == null) {
                throw new TransferException("Account not found.");
            }

            BigDecimal transferAmount = BigDecimal.valueOf(amount);
            if (fromAccount.getBalance().compareTo(transferAmount) < 0) {
                throw new TransferException("Insufficient balance.");
            }

            accountRepository.updateBalance(fromId, fromAccount.getBalance().subtract(transferAmount));

            if (simulateFailure) {
                throw new RuntimeException("Simulated failure after debit.");
            }

            accountRepository.updateBalance(toId, toAccount.getBalance().add(transferAmount));

            TransactionLog log = new TransactionLog();
            log.setFromAccountId(fromId);
            log.setToAccountId(toId);
            log.setAmount(transferAmount);
            log.setStatus(TransactionStatus.SUCCESS);
            transactionLogRepository.saveLog(log);

            tx.commit();
        } catch (Exception ex) {
            rollbackQuietly(tx);
            closeSessionQuietly(session);
            recordFailedTransfer(fromId, toId, amount, ex);
            throw (ex instanceof TransferException)
                    ? (TransferException) ex
                    : new TransferException("Transfer failed: " + ex.getMessage(), ex);
        } finally {
            closeSessionQuietly(session);
        }
    }

    public void demonstrateFirstLevelCache(Long accountId) {
        Session session = sessionFactory.getCurrentSession();
        Transaction tx = session.beginTransaction();
        try {
            Account firstLoad = session.get(Account.class, accountId);
            Account secondLoad = session.get(Account.class, accountId);
            logger.info("First-level cache demo, same instance: {}", firstLoad == secondLoad);
            tx.commit();
        } catch (Exception ex) {
            rollbackQuietly(tx);
            throw ex;
        } finally {
            closeSessionQuietly(session);
        }
    }

    private void validateTransfer(Long fromId, Long toId, double amount) {
        if (fromId == null || toId == null) {
            throw new TransferException("Account selection is required.");
        }
        if (fromId.equals(toId)) {
            throw new TransferException("Source and destination accounts must be different.");
        }
        if (amount <= 0) {
            throw new TransferException("Amount must be positive.");
        }
    }

    private void recordFailedTransfer(Long fromId, Long toId, double amount, Exception cause) {
        Session session = sessionFactory.getCurrentSession();
        Transaction tx = session.beginTransaction();
        try {
            TransactionLog log = new TransactionLog();
            log.setFromAccountId(fromId == null ? -1L : fromId);
            log.setToAccountId(toId == null ? -1L : toId);
            log.setAmount(BigDecimal.valueOf(amount <= 0 ? 0 : amount));
            log.setStatus(TransactionStatus.FAILED);
            transactionLogRepository.saveLog(log);
            tx.commit();
        } catch (Exception ex) {
            rollbackQuietly(tx);
            logger.warn("Failed to persist FAILED transaction log: {}", cause.getMessage());
        } finally {
            closeSessionQuietly(session);
        }
    }

    private void rollbackQuietly(Transaction tx) {
        if (tx != null && tx.isActive()) {
            tx.rollback();
        }
    }

    private void closeSessionQuietly(Session session) {
        if (session != null && session.isOpen()) {
            session.close();
        }
    }
}

