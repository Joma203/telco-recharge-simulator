package com.telco.recharge.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Connection settings for the SQLite database file that backs the simulator.
 *
 * @param path     location of the SQLite database file ({@code ./data/telco.db} by default)
 * @param poolSize number of pooled connections used by the service
 */
@ConfigurationProperties(prefix = "telco.database")
public record TelcoDatabaseProperties(String path, int poolSize) {

    public TelcoDatabaseProperties {
        path = (path == null || path.isBlank()) ? "./data/telco.db" : path;
        poolSize = poolSize <= 0 ? 5 : poolSize;
    }
}
