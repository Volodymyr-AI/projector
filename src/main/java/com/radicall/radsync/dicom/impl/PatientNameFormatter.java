/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.radicall.radsync.dicom.impl;

/**
 *
 * @author Volodymyr
 */
public class PatientNameFormatter {
    // Method takes a string and replaces all non-letter characters with spaces,
    // then removes extra spaces, leaving only one space between words.
    public static String formatPatientName(String name) {
        if(name.isEmpty() || name.length() < 1){
            return name;
        }
        String withoutNonLetters = name.replaceAll("[\\^_,=]", " ");
        String trimmed = withoutNonLetters.replaceAll("\\s+", " ");
        return trimmed.trim();
    }  
}
