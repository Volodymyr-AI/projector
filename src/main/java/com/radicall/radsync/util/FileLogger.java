/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.radicall.radsync.util;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 *
 * @author Mark
 */
public class FileLogger {

    public Logger logger;

    public FileLogger(final Class<?> clazz) {
        this.logger = LogManager.getLogger(clazz);
    }
}
