package com.example.customersupport.dto;
import java.util.List;
public record ChatResponse(String answer, List<String> sources, int retrievedChunks) {}
