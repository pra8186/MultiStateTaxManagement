package com.capstoneproject.repository;

import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.Query;
import org.springframework.orm.jpa.EntityManagerFactoryUtils;
import org.springframework.stereotype.Repository;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Function;

@Repository
public class BaseRepository<T> {

    private final EntityManagerFactory emf;
//    private final Class<T> entityClass;

    public BaseRepository(EntityManagerFactory emf) {
        this.emf = emf;
        //this.entityClass = entityClass;
    }

    /**
     * Runs the operation on an {@link EntityManager}.
     * When a Spring-managed transaction is active (for example {@code @DataJpaTest} or
     * {@code @Transactional}), uses the shared transactional entity manager so reads see
     * the same persistence context. Otherwise opens and closes a short-lived entity manager.
     */
    protected <R> R execute(Function<EntityManager, R> operation) {
        EntityManager transactional = EntityManagerFactoryUtils.getTransactionalEntityManager(emf);
        if (transactional != null) {
            return operation.apply(transactional);
        }
        EntityManager em = emf.createEntityManager();
        try {
            return operation.apply(em);
        } finally {
            em.close();
        }
    }

    /**
     * Opens an EntityManager, begins a transaction, executes, commits, and closes.
     * Rolls back on failure.
     */
    protected <R> R executeInTransaction(Function<EntityManager, R> operation) {
        EntityManager em = emf.createEntityManager();
        try {
            em.getTransaction().begin();
            R result = operation.apply(em);
            em.getTransaction().commit();
            return result;
        } catch (Exception e) {
            if (em.getTransaction().isActive()) {
                em.getTransaction().rollback();
            }
            throw e;
        } finally {
            em.close();
        }
    }

    // --- Common CRUD methods ---

    public void save(T entity) {
        executeInTransaction(em -> { em.persist(entity); return null; });
    }

    public T update(T entity) {
        return executeInTransaction(em -> em.merge(entity));
    }

    public void delete(T entity) {
        executeInTransaction(em -> {
            T managed = em.merge(entity);
            em.remove(managed);
            return null;
        });
    }

//    public Optional<T> findById(Object id) {
//        return execute(em -> Optional.ofNullable(em.find(entityClass, id)));
//    }
//
//    public List<T> findAll() {
//        return execute(em -> {
//            String jpql = "SELECT e FROM " + entityClass.getSimpleName() + " e";
//            return em.createQuery(jpql, entityClass).getResultList();
//        });
//    }

    /**
     * Run a JPQL query with positional parameters.
     * Example: findByQuery("SELECT u FROM User u WHERE u.name = ?1", "Alice")
     */
//    public List<T> findByQuery(String jpql, Object... params) {
//        return execute(em -> {
//            TypedQuery<T> query = em.createQuery(jpql, entityClass);
//            for (int i = 0; i < params.length; i++) {
//                query.setParameter(i + 1, params[i]);
//            }
//            return query.getResultList();
//        });
//    }

    /**
     * Run a native SQL INSERT/UPDATE/DELETE with bind parameters.
     * Example: executeNativeUpdate(
     *     "UPDATE userinfo.users SET email = ?1 WHERE id = ?2", newEmail, userId
     * )
     */
    public int executeNativeUpdate(String sql, Object... params) {
        return executeInTransaction(em -> {
            Query query = em.createNativeQuery(sql);
            bindPositionalParameters(query, params);
            return query.executeUpdate();
        });
    }

    /**
     * Run a native SQL SELECT and return each row as {@code Object[]} (scalar rows wrapped as one-element arrays).
     * Positional parameters use {@code ?1}, {@code ?2}, … (Jakarta Persistence style).
     */
    public List<Object[]> nativeQuery(String sql, Object... params) {
        return selectNativeList(sql, params);
    }

    /**
     * Runs a native {@code SELECT} without an entity mapping; each row is {@code Object[]} in JDBC column order.
     * Positional parameters use {@code ?1}, {@code ?2}, … (Jakarta Persistence style).
     */
    public List<Object[]> selectNativeList(String sql, Object... params) {
        return execute(em -> {
            Query query = em.createNativeQuery(sql);
            bindPositionalParameters(query, params);
            List<?> raw = query.getResultList();
            List<Object[]> result = new ArrayList<>(raw.size());
            for (Object row : raw) {
                if (row instanceof Object[] array) {
                    result.add(array);
                } else {
                    result.add(new Object[] {row});
                }
            }
            return result;
        });
    }

    /**
     * Like {@link #selectNativeList(String, Object...)} but returns at most one row.
     */
    public Optional<Object[]> selectNativeSingle(String sql, Object... params) {
        List<Object[]> rows = selectNativeList(sql, params);
        if (rows.isEmpty()) {
            return Optional.empty();
        }
        return Optional.of(rows.get(0));
    }

    private static void bindPositionalParameters(Query query, Object... params) {
        for (int i = 0; i < params.length; i++) {
            query.setParameter(i + 1, params[i]);
        }
    }
}

