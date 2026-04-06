package com.radicall.radsync.util;

import com.radicall.radsync.configuration.Configuration;
import com.radicall.radsync.util.enums.ConfigurationProperty;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Calendar;
import java.util.Date;

/**
 * @author Ihor
 */
public class DateTimeUtil {
    private static final Configuration config = Configuration.getConfigurationInstance();
    /**
     * Converts a {@link java.util.Date} object into a new {@link java.sql.Date}
     * object.
     *
     * @param date {@link java.util.Date} object to convert.
     * @return A {@link java.sql.Date} representation of the parameter,
     * or null if the parameter is null.
     */
    public static java.sql.Date convertDate(java.util.Date date) {
        if (date == null)
            return null;
        return new java.sql.Date(date.getTime());
    }
    
    /**
     * Combines two Date objects into one, where the date component is taken
     * from the first parameter, and the time component is taken from the second
     * parameter.
     * 
     * @param date Date component
     * @param time Time component
     * @return Resulting DateTime
     */
    public static Date combineDateTime(Date date, Date time) {
        // Calendar object for the date
        Calendar resultDateTime = Calendar.getInstance();
        resultDateTime.setTime(date);
        
        // Calendar object for the time
        Calendar timeCal = Calendar.getInstance();
        timeCal.setTime(time);
        
        // Combine the date and time components
        resultDateTime.set(Calendar.HOUR_OF_DAY, timeCal.get(Calendar.HOUR_OF_DAY));
        resultDateTime.set(Calendar.MINUTE, timeCal.get(Calendar.MINUTE));
        resultDateTime.set(Calendar.SECOND, timeCal.get(Calendar.SECOND));
        resultDateTime.set(Calendar.MILLISECOND, timeCal.get(Calendar.MILLISECOND));
        
        // Return the combined DateTime
        return resultDateTime.getTime();
    }
    
    /**
     * @param dateOptions Any number of Date objects. The order in which the
     * parameters were passed determines their priority.
     * (First > Second > Third...)
     * 
     * @return Returns the first valid date from passed parameters.
     * If no valid parameters, then returns a new Date with a value of 0.
     */
    public static Date datePriorityChoice(Date... dateOptions) {
        for (var date : dateOptions) {
            if (date != null)
                return date;
        }
        
        // If no valid date: return earliest date possible in hopes that it would fail a check down the line
        return new Date(0l);  
        // Alternatively: throw exception
        // throw new DateTimeException("Dicom file has no date metadata");
    }
    
    public static long getScanStartDate() {
        long scanStartDateMillis = config.getLong(ConfigurationProperty.scanStartDate);
        LocalDate currentDate = Instant
                .ofEpochMilli(scanStartDateMillis)
                .atZone(ZoneId.systemDefault())
                .toLocalDate();
        return currentDate
                .atStartOfDay(ZoneId.systemDefault())
                .toInstant()
                .toEpochMilli();
    }
    
    public static long getSavePoint() {
        return config.getLong(ConfigurationProperty.savePoint);
    }
    
    public static boolean updateSavePoint() {
        return updateSavePoint(System.currentTimeMillis());
    }
    
    private static final long SAVEPOINT_DIFFERENCE_REQUIRED_MILLIS = 1000 * 60 * 10; // 10 minutes
    public static boolean updateSavePoint(long newSavePoint) {
        var currentSavePoint = getSavePoint();
        if (newSavePoint - currentSavePoint > SAVEPOINT_DIFFERENCE_REQUIRED_MILLIS) {
            config.update(ConfigurationProperty.savePoint, newSavePoint);
            return true;
        }
        else return false;
    }
}
