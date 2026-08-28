package com.example.wewell.client;

public interface PhotoClassificationClient {
    ClassificationResult classify(byte[] imageBytes, String mediaType);

}
