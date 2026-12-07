package com.example.customersupport.controller;

import com.example.customersupport.dto.RagDebugResponse;
import com.example.customersupport.service.ChatService;
import com.example.customersupport.service.KnowledgeBaseService;
import com.example.customersupport.service.KnowledgeBaseService.KnowledgeChunk;
import com.example.customersupport.service.KnowledgeBaseService.SearchResult;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/rag")
@Tag(name = "RAG Debug", description = "Inspect indexed chunks, embeddings, retrieval, and generation")
public class RagDebugController {
  private final KnowledgeBaseService knowledgeBase;
  private final ChatService chatService;

  public RagDebugController(KnowledgeBaseService knowledgeBase, ChatService chatService) {
    this.knowledgeBase = knowledgeBase;
    this.chatService = chatService;
  }

  @GetMapping("/stats")
  @Operation(summary = "Get RAG index statistics")
  public Stats stats() {
    Map<String, Long> documents = knowledgeBase.chunksPerDocument();
    return new Stats(knowledgeBase.totalChunks(), documents.size(), knowledgeBase.embeddingDimensions(),
      knowledgeBase.chunkSize(), knowledgeBase.overlap(),
      documents.entrySet().stream().map(entry -> new DocumentStats(entry.getKey(), entry.getValue())).toList());
  }

  @GetMapping("/chunks")
  @Operation(summary = "List indexed RAG chunks", description = "Embedding vectors are omitted unless includeEmbeddings=true is requested.")
  public List<ChunkView> chunks(@RequestParam(name = "includeEmbeddings", defaultValue = "false") boolean includeEmbeddings) {
    return knowledgeBase.getChunks().stream().map(chunk -> toChunkView(chunk, includeEmbeddings)).toList();
  }

  @GetMapping("/search")
  @Operation(summary = "Search indexed chunks", description = "Returns the top four chunks ranked by cosine similarity.")
  public SearchResponse search(@RequestParam("question") String question) {
    List<RagDebugResponse.Match> results = knowledgeBase.searchWithScores(question, 4).stream()
      .map(RagDebugController::toMatch).toList();
    return new SearchResponse(question, results);
  }

  @PostMapping("/debug")
  @Operation(summary = "Run retrieval and generation with a trace", description = "Uses one retrieval pass, then returns the exact retrieved chunks, assembled context, and Ollama answer.")
  public RagDebugResponse debug(@RequestBody QuestionRequest request) {
    if (request == null || request.question() == null || request.question().isBlank()) {
      throw new IllegalArgumentException("Question must not be blank.");
    }
    ChatService.DebugAnswer trace = chatService.answerWithTrace(request.question());
    return new RagDebugResponse(trace.question(), trace.matches().stream().map(RagDebugController::toMatch).toList(),
      trace.context(), trace.answer());
  }

  private static RagDebugResponse.Match toMatch(SearchResult result) {
    KnowledgeChunk chunk = result.chunk();
    return new RagDebugResponse.Match(chunk.chunkId(), chunk.filename(), chunk.chunkNumber(), result.score(), chunk.content());
  }

  private static ChunkView toChunkView(KnowledgeChunk chunk, boolean includeEmbeddings) {
    float[] vector = chunk.embedding();
    List<Float> embedding = includeEmbeddings
      ? java.util.stream.IntStream.range(0, vector.length).mapToObj(index -> vector[index]).toList()
      : null;
    return new ChunkView(chunk.chunkId(), chunk.filename(), chunk.chunkNumber(), chunk.content(), vector.length, embedding);
  }

  public record QuestionRequest(String question) {}
  public record DocumentStats(String filename, long chunks) {}
  public record Stats(int totalChunks, int documentCount, int embeddingDimensions, int chunkSize, int overlap,
                      List<DocumentStats> documents) {}
  public record ChunkView(int chunkId, String filename, int chunkNumber, String content, int embeddingDimensions,
                          List<Float> embedding) {}
  public record SearchResponse(String question, List<RagDebugResponse.Match> results) {}
}
