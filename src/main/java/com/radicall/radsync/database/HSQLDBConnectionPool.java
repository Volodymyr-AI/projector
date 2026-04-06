package com.radicall.radsync.database;

import com.radicall.radsync.logging.Log;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayDeque;
import java.util.Queue;
import java.util.concurrent.locks.Lock;
import java.util.concurrent.locks.ReentrantLock;

/**
 *
 * @author Warren - Work
 */
public class HSQLDBConnectionPool{

    private static final Lock lock = new ReentrantLock();
    private static volatile HSQLDBConnectionPool instance;

    public static synchronized HSQLDBConnectionPool getInstance() {
        HSQLDBConnectionPool r = instance;
        if (r == null) {
            synchronized (lock) {    // While we were waiting for the lock, another 
                r = instance;        // thread may have instantiated the object.
                if (r == null) {
                    r = new HSQLDBConnectionPool();
                    instance = r;
                }
            }
        }
        return r;
    }
    private static final String DB_URL = "jdbc:hsqldb:file:database;hsqldb.applog=2;hsqldb.log_size=10;shutdown=true";
//    private static final int POOL_SIZE = 5;

    private Log log = new Log(HSQLDBConnectionPool.class);
    private Queue<Connection> connectionPool;

    private HSQLDBConnectionPool() {
        initialize(10);
    }

    private void initialize(int POOL_SIZE) {
        log.debug("Initializing Pool.");
        connectionPool = new ArrayDeque<>(POOL_SIZE);
        for (int i = 0; i < POOL_SIZE; i++) {
            try {
                Connection connection = DriverManager.getConnection(DB_URL, "SA", "");

                connectionPool.offer(connection);
            } catch (Exception ex) {
                log.error(ex.getMessage(), ex);
            }
        }

        log.debug("Pool initialization complete.");
    }

    public synchronized Connection getConnection() {
        while (connectionPool.isEmpty()) {
            try {
                wait();
            } catch (InterruptedException ex) {
                log.error(ex.getMessage(), ex);
            }
        }

        return connectionPool.poll();
    }

    public synchronized void releaseConnection(Connection connection) {
        connectionPool.offer(connection);
        notify();
    }

    public synchronized void clearConnectionPool() {
        for (Connection connection : connectionPool) {
            try {
                if (!connection.isClosed()) {
                    connection.close();
                }
            } catch (SQLException ex) {
                log.error(ex.getMessage(), ex);
            }
        }
    }
    
    public synchronized void shutdownDatabase(){
        try (Connection connection = DriverManager.getConnection("jdbc:hsqldb:file:database", "SA","")){
            // Create a statement to execute the shutdown command
            try(Statement stmt = connection.createStatement()){
                // Execute the HSQLDB shutdown command
                stmt.execute("SHUTDOWN");
                log.info("Database shutdown completed");
            }catch(SQLException ex){
                log.error("Error during database shutdown: ", ex);
            }
        }catch(SQLException ex){
            log.error("Error while establishsing connection to db: ", ex);
        }
    }
}
