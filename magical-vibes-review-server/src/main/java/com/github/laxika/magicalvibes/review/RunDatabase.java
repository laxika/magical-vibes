package com.github.laxika.magicalvibes.review;

import com.zaxxer.hikari.HikariDataSource;
import liquibase.exception.LiquibaseException;
import liquibase.integration.spring.SpringLiquibase;
import org.springframework.core.io.DefaultResourceLoader;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.nio.file.Path;

/**
 * One open SQLite file. Its single connection serializes all work on the file, so concurrent claims never collide.
 */
record RunDatabase(Path path, HikariDataSource source, JdbcTemplate jdbc, TransactionTemplate transactions)
        implements AutoCloseable {
    static final String CHANGELOG = "classpath:review-db/changelog/master.yaml";

    /** Opens the file, creating it when it is missing, and applies the migrations it lacks. */
    static RunDatabase open(Path path, String changelog) {
        HikariDataSource source = new HikariDataSource();
        source.setJdbcUrl("jdbc:sqlite:" + path);
        source.setDriverClassName("org.sqlite.JDBC");
        source.setMaximumPoolSize(1);
        source.setMinimumIdle(1);
        source.addDataSourceProperty("foreign_keys", "true");
        source.addDataSourceProperty("busy_timeout", "5000");
        source.addDataSourceProperty("journal_mode", "DELETE");
        try {
            SpringLiquibase liquibase = new SpringLiquibase();
            liquibase.setDataSource(source);
            liquibase.setChangeLog(changelog);
            liquibase.setResourceLoader(new DefaultResourceLoader());
            liquibase.afterPropertiesSet();
        } catch (LiquibaseException | RuntimeException e) {
            source.close();
            throw new IllegalStateException("Could not open the review database " + path, e);
        }
        return new RunDatabase(path, source, new JdbcTemplate(source),
                new TransactionTemplate(new DataSourceTransactionManager(source)));
    }

    /** The highest run ID in this file, or 0 when it holds no run. */
    long newestRun() {
        return jdbc.queryForObject("SELECT COALESCE(MAX(id),0) FROM review_run", Long.class);
    }

    boolean contains(String table, long id) {
        return jdbc.queryForObject("SELECT COUNT(*) FROM " + table + " WHERE id=?", Integer.class, id) > 0;
    }

    @Override
    public void close() {
        source.close();
    }
}
