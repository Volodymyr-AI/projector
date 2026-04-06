package com.radicall.radsync.restful;

import static com.radicall.radsync.GlobalVariables.CERTIFICATE_FILE;
import static com.radicall.radsync.GlobalVariables.getConfig;
import com.radicall.radsync.apiclient.APIClient;
import com.radicall.radsync.apiclient.APIResponse;
import com.radicall.radsync.dicom.DicomStudy;
import com.radicall.radsync.util.enums.ConfigurationProperty;
import java.io.IOException;
import java.util.Map;

/**
 * DicomAPIClient is a class used for communication with an API server that
 * handles DICOM (Digital Imaging and Communications in Medicine) data. It is an
 * extension of the APIClient class and provides methods for performing HTTP
 * POST and PUT requests to the DICOM-related API endpoints.
 *
 * @author Mark
 */
public class DicomAPIClient extends APIClient {

    /**
     * Constructor for the DicomAPIClient class. It sets the API URL from the
     * Configuration and sets the header for the Authorization token.
     */
    public DicomAPIClient() {
        super(getConfig().getString(ConfigurationProperty.apiUrl), CERTIFICATE_FILE);
        this.setHeader("Authorization", "Bearer " + getConfig().getString(ConfigurationProperty.token));
    }

    /**
     * Makes an HTTP POST request to the API server to add a new DicomStudy.
     *
     * @param study The DicomStudy object that needs to be added.
     * @return An APIResponse object containing the response data from the API
     * server.
     * @throws IOException if an input or output error occurs during the
     * communication.
     */
    public APIResponse post(DicomStudy study) throws IOException {
        Map<String, Object> data = study.toMap();
        data.put("is_dicom", "true");
        APIResponse response = post("/api/dicom/", data);
        return response;
    }

    /**
     * Makes an HTTP PUT request to the API server to update an existing
     * DicomStudy.
     *
     * @param study The DicomStudy object that needs to be updated.
     * @return An APIResponse object containing the response data from the API
     * server.
     * @throws IOException if an input or output error occurs during the
     * communication.
     */
    public APIResponse put(DicomStudy study) throws IOException {
        Map<String, Object> data = study.toMap();
        int worklist_id = study.getWorklistId();
        APIResponse response = put("api/dicom/" + worklist_id, data);
        return response;
    }
}
