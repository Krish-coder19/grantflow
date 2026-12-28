/*
 * ======================================================================
 * FILE: InMemoryJpaConfig.java
 * TEST SUPPORT: Spring test configuration that swaps the real JPA/MySQL layer for the
 * in-memory repositories (InMemoryJpa) and a matching transaction manager.
 * ======================================================================
 */
package in.lnmiit.grantflow.support;

import jakarta.persistence.EntityManager;
import org.mockito.Mockito;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.transaction.PlatformTransactionManager;

/** Wires the in-memory repositories in place of JPA/MySQL for the end-to-end API tests. */
@TestConfiguration
public class InMemoryJpaConfig {

    /** Registers the in-memory repository proxies as Spring beans. */
    @Bean
    static InMemoryJpa.Registrar inMemoryRepositories() {
        return new InMemoryJpa.Registrar();
    }

    /** In-memory transaction manager (@Primary so it replaces the JPA one). */
    @Bean
    @Primary
    PlatformTransactionManager transactionManager() {
        return new InMemoryJpa.TxManager();
    }

    /** Mock EntityManager for code that calls em.flush() (UserAdminService role change). */
    @Bean
    EntityManager entityManager() {
        return Mockito.mock(EntityManager.class);
    }
}
