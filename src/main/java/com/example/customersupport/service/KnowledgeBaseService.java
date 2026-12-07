package com.example.customersupport.service;

import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.stereotype.Service;
import java.util.*;
import java.util.concurrent.CopyOnWriteArrayList;

@Service
public class KnowledgeBaseService {
  private static final int CHUNK_SIZE = 900, OVERLAP = 120;
  private final EmbeddingModel embeddingModel;
  private final List<KnowledgeChunk> chunks = new CopyOnWriteArrayList<>();

  public KnowledgeBaseService(EmbeddingModel embeddingModel) { this.embeddingModel = embeddingModel; }

  public int addDocument(String filename, String text) {
    List<String> parts = split(text);
    for (int i = 0; i < parts.size(); i++) {
      String part = parts.get(i);
      chunks.add(new KnowledgeChunk(filename, i, part, embeddingModel.embed(part)));
    }
    return parts.size();
  }

  public List<KnowledgeChunk> search(String question, int topK) {
    if (chunks.isEmpty()) return List.of();
    float[] queryVector = embeddingModel.embed(question);
    return chunks.stream()
      .map(c -> new ScoredChunk(c, cosine(queryVector, c.embedding())))
      .sorted(Comparator.comparingDouble(ScoredChunk::score).reversed())
      .limit(topK).map(ScoredChunk::chunk).toList();
  }

  public int totalChunks() { return chunks.size(); }

  private List<String> split(String text) {
    String value = text == null ? "" : text.replaceAll("\\s+", " ").trim();
    if (value.isBlank()) return List.of();
    List<String> result = new ArrayList<>();
    int start = 0;
    while (start < value.length()) {
      int end = Math.min(start + CHUNK_SIZE, value.length());
      if (end < value.length()) {
        int boundary = value.lastIndexOf(' ', end);
        if (boundary > start + CHUNK_SIZE / 2) end = boundary;
      }
      result.add(value.substring(start, end).trim());
      if (end == value.length()) break;
      start = Math.max(end - OVERLAP, start + 1);
    }
    return result;
  }

  private double cosine(float[] a, float[] b) {
    if (a.length != b.length) return 0;
    double dot=0, aa=0, bb=0;
    for (int i=0;i<a.length;i++) { dot+=a[i]*b[i]; aa+=a[i]*a[i]; bb+=b[i]*b[i]; }
    return aa == 0 || bb == 0 ? 0 : dot/(Math.sqrt(aa)*Math.sqrt(bb));
  }

  public record KnowledgeChunk(String filename, int chunkNumber, String content, float[] embedding) {}
  private record ScoredChunk(KnowledgeChunk chunk, double score) {}
}
