package com.aidirector.screenplay.service;

public class ConversionNotFoundException extends RuntimeException {

    public ConversionNotFoundException(String id) {
        super("未找到转换任务: " + id);
    }
}
