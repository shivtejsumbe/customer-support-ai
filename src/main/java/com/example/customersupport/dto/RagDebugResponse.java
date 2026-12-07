package com.example.customersupport.dto;

import java.util.List;

public record RagDebugResponse(
    String question,
    List<Match> results,
    String context,
    String answer
) {
  public record Match(int chunkId, String filename, int chunkNumber, double score, String content) {}
}
