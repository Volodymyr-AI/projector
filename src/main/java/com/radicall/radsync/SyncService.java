package com.radicall.radsync;


import com.radicall.radsync.api.auth.AuthLicense;
import com.radicall.radsync.database.HSQLDBConnectionPool;
import com.radicall.radsync.logging.Log;
import com.radicall.radsync.model.DashboardTableModel;
import com.radicall.radsync.processes.ThreadManager;
import org.boris.winrun4j.AbstractService;
import org.boris.winrun4j.EventLog;
import static org.boris.winrun4j.Service.SERVICE_CONTROL_SHUTDOWN;
import static org.boris.winrun4j.Service.SERVICE_CONTROL_STOP;
import org.boris.winrun4j.ServiceException;

public class SyncService extends AbstractService {

    private static final Log log = new Log(SyncService.class);
    /**
     * @param args the command line arguments
     */
    @SuppressWarnings("ResultOfObjectAllocationIgnored")
    private static boolean shutdown = false;
    private static final Object shutdownObject = new Object();

    @Override
    public int serviceMain(String[] args) throws ServiceException {
        startUp();
        awaitShutdown();
        return 0;
    }

    public static void main(String[] args) throws ServiceException {
        startUp();
        awaitShutdown();
    }

    @Override
    public int serviceRequest(int control) throws ServiceException {
        switch (control) {
            case SERVICE_CONTROL_STOP, SERVICE_CONTROL_SHUTDOWN: {
                EventLog.report("Sync-Service", EventLog.WARNING, "Service Shutting Down");
                signalShutdown();
                break;
            }
            default:
                break;
        }
        return 0;
    }

    private static void startUp() {
        HSQLDBConnectionPool.getInstance();
        GlobalVariables.initialize();
        ThreadManager.initialize();
        SyncService.setupDirectory();
        
        AuthLicense auth = new AuthLicense();
        if (!auth.authenticateWithRetry())
            System.exit(2);
        
        DashboardTableModel.getInstance();
        ThreadManager.startThreadsDefault();
    }

    private static void setupDirectory() {
        String currentDirectory = System.getProperty("user.dir") + "\\dicom_assets";
        java.io.File assetDirectory = new java.io.File(currentDirectory);
        if (!assetDirectory.exists()) {
            assetDirectory.mkdirs();
        }
    }
    
    private static void awaitShutdown() {
        try {
            synchronized (shutdownObject) {
                while (!shutdown)
                    shutdownObject.wait();
            }
        } catch (InterruptedException ex) {
            log.debug("Sync Process interrupted. Shutting down.");
        }
        
        
        HSQLDBConnectionPool dbConnection = HSQLDBConnectionPool.getInstance();
        dbConnection.clearConnectionPool();
        dbConnection.shutdownDatabase();
        
        ThreadManager.shutdownAll();
        System.exit(0);
    }
    
    private static void signalShutdown() {
        shutdown = true;
        AuthLicense.cancelAuth();
        synchronized (shutdownObject) {
            shutdownObject.notifyAll();
        }
    }
}
