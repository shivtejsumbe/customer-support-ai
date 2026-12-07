package com.example.customersupport.service;

import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.stereotype.Service;
import java.util.*;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicInteger;

@Service
public class KnowledgeBaseService {
  private static final int CHUNK_SIZE = 900, OVERLAP = 120;
  private final EmbeddingModel embeddingModel;
  private final List<KnowledgeChunk> chunks = new CopyOnWriteArrayList<>();
  private final AtomicInteger nextChunkId = new AtomicInteger(1);

  public KnowledgeBaseService(EmbeddingModel embeddingModel) { this.embeddingModel = embeddingModel; }

  public int addDocument(String filename, String text) {
    List<String> parts = split(text);
    for (int i = 0; i < parts.size(); i++) {
      String part = parts.get(i);
      chunks.add(new KnowledgeChunk(nextChunkId.getAndIncrement(), filename, i, part, embeddingModel.embed(part)));
    }
    return parts.size();
  }

  public List<KnowledgeChunk> search(String question, int topK) {
    return searchWithScores(question, topK).stream().map(SearchResult::chunk).toList();
  }

  public List<SearchResult> searchWithScores(String question, int topK) {
    if (question == null || question.isBlank()) throw new IllegalArgumentException("Question must not be blank.");
    if (chunks.isEmpty()) return List.of();
    float[] queryVector = embeddingModel.embed(question);
    return chunks.stream()
      .map(c -> new SearchResult(c, cosine(queryVector, c.embedding())))
      .sorted(Comparator.comparingDouble(SearchResult::score).reversed())
      .limit(topK).toList();
  }

  public int totalChunks() { return chunks.size(); }
  public int chunkSize() { return CHUNK_SIZE; }
  public int overlap() { return OVERLAP; }

  public List<KnowledgeChunk> getChunks() { return List.copyOf(chunks); }

  public int embeddingDimensions() {
    return chunks.isEmpty() ? 0 : chunks.getFirst().embedding().length;
  }

  public Map<String, Long> chunksPerDocument() {
    Map<String, Long> counts = new LinkedHashMap<>();
    chunks.forEach(chunk -> counts.merge(chunk.filename(), 1L, Long::sum));
    return Collections.unmodifiableMap(counts);
  }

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

  public record KnowledgeChunk(int chunkId, String filename, int chunkNumber, String content, float[] embedding) {}
  public record SearchResult(KnowledgeChunk chunk, double score) {}
}
