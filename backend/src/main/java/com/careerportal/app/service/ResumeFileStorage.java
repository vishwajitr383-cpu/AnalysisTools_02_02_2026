package com.careerportal.app.service;

public interface ResumeFileStorage {
    String store(byte[] bytes, String extension);

    byte[] read(String key);

    void delete(String key);
}
