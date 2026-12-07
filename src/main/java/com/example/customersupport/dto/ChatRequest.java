package com.example.customersupport.dto;
import jakarta.validation.constraints.NotBlank;
public record ChatRequest(@NotBlank String question) {}
