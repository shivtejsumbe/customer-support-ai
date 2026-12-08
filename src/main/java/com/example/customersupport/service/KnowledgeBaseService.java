package com.example.customersupport.service;

import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowCallbackHandler;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.*;
import java.sql.ResultSet;
import java.sql.SQLException;

@Service
public class KnowledgeBaseService {
  private static final int CHUNK_SIZE = 900, OVERLAP = 120;
  private final EmbeddingModel embeddingModel;
  private final JdbcTemplate jdbcTemplate;

  public KnowledgeBaseService(EmbeddingModel embeddingModel, JdbcTemplate jdbcTemplate) {
    this.embeddingModel = embeddingModel;
    this.jdbcTemplate = jdbcTemplate;
  }

  @Transactional
  public int addDocument(String filename, String text) {
    List<String> parts = split(text);
    if (parts.isEmpty()) return 0;
    List<float[]> embeddings = parts.stream().map(embeddingModel::embed).toList();
    Long documentId = jdbcTemplate.queryForObject(
      "INSERT INTO rag_documents (filename) VALUES (?) RETURNING id", Long.class, filename);
    if (documentId == null) throw new IllegalStateException("Could not save the uploaded document.");
    for (int i = 0; i < parts.size(); i++) {
      jdbcTemplate.update(
        "INSERT INTO rag_chunks (document_id, filename, chunk_number, content, embedding) " +
          "VALUES (?, ?, ?, ?, CAST(? AS vector))",
        documentId, filename, i, parts.get(i), toVectorLiteral(embeddings.get(i)));
    }
    return parts.size();
  }

  public List<KnowledgeChunk> search(String question, int topK) {
    return searchWithScores(question, topK).stream().map(SearchResult::chunk).toList();
  }

  public List<SearchResult> searchWithScores(String question, int topK) {
    if (question == null || question.isBlank()) throw new IllegalArgumentException("Question must not be blank.");
    if (topK <= 0 || totalChunks() == 0) return List.of();
    String queryVector = toVectorLiteral(embeddingModel.embed(question));
    return jdbcTemplate.query(
      "SELECT id, filename, chunk_number, content, embedding::text AS embedding, " +
        "1 - (embedding <=> CAST(? AS vector)) AS score " +
        "FROM rag_chunks ORDER BY embedding <=> CAST(? AS vector) LIMIT ?",
      (rs, rowNum) -> new SearchResult(readChunk(rs), rs.getDouble("score")),
      queryVector, queryVector, topK);
  }

  public int totalChunks() { return jdbcTemplate.queryForObject("SELECT COUNT(*) FROM rag_chunks", Integer.class); }
  public int chunkSize() { return CHUNK_SIZE; }
  public int overlap() { return OVERLAP; }

  public List<KnowledgeChunk> getChunks() {
    return jdbcTemplate.query(
      "SELECT id, filename, chunk_number, content, embedding::text AS embedding " +
        "FROM rag_chunks ORDER BY id",
      (rs, rowNum) -> readChunk(rs));
  }

  public int embeddingDimensions() {
    List<Integer> dimensions = jdbcTemplate.query(
      "SELECT vector_dims(embedding) FROM rag_chunks ORDER BY id LIMIT 1",
      (rs, rowNum) -> rs.getInt(1));
    return dimensions.isEmpty() ? 0 : dimensions.getFirst();
  }

  public Map<String, Long> chunksPerDocument() {
    Map<String, Long> counts = new LinkedHashMap<>();
    jdbcTemplate.query("SELECT filename, COUNT(*) AS chunk_count FROM rag_chunks GROUP BY filename ORDER BY filename",
      (RowCallbackHandler) rs -> counts.put(rs.getString("filename"), rs.getLong("chunk_count")));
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

  private static KnowledgeChunk readChunk(ResultSet rs) throws SQLException {
    return new KnowledgeChunk(rs.getInt("id"), rs.getString("filename"), rs.getInt("chunk_number"),
      rs.getString("content"), parseVector(rs.getString("embedding")));
  }

  private static String toVectorLiteral(float[] vector) {
    StringBuilder value = new StringBuilder("[");
    for (int i = 0; i < vector.length; i++) {
      if (i > 0) value.append(',');
      value.append(vector[i]);
    }
    return value.append(']').toString();
  }

  private static float[] parseVector(String literal) {
    String values = literal.substring(1, literal.length() - 1);
    if (values.isBlank()) return new float[0];
    String[] parts = values.split(",");
    float[] vector = new float[parts.length];
    for (int i = 0; i < parts.length; i++) vector[i] = Float.parseFloat(parts[i]);
    return vector;
  }

  public record KnowledgeChunk(int chunkId, String filename, int chunkNumber, String content, float[] embedding) {}
  public record SearchResult(KnowledgeChunk chunk, double score) {}
}
