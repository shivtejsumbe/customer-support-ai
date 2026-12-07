package com.example.customersupport.controller;
import com.example.customersupport.dto.UploadResponse;
import com.example.customersupport.service.*;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
@RestController
@RequestMapping("/api/documents")
@Tag(name = "Documents", description = "PDF ingestion and in-memory knowledge base status")
public class DocumentController {
  private final PdfIngestionService ingestion;
  private final KnowledgeBaseService knowledgeBase;
  public DocumentController(PdfIngestionService ingestion, KnowledgeBaseService knowledgeBase) { this.ingestion=ingestion; this.knowledgeBase=knowledgeBase; }
  @Operation(summary = "Upload and index a PDF", description = "Extracts text, creates embeddings, and adds chunks to the in-memory knowledge base.")
  @PostMapping(value="/upload", consumes=MediaType.MULTIPART_FORM_DATA_VALUE)
  public UploadResponse upload(@RequestPart("file") MultipartFile file) throws Exception {
    int count=ingestion.ingest(file);
    return new UploadResponse(file.getOriginalFilename(), count, "PDF processed and chunks added to the in-memory knowledge base.");
  }
  @Operation(summary = "Get knowledge base status", description = "Returns the number of indexed text chunks currently held in memory.")
  @GetMapping("/status") public Status status() { return new Status(knowledgeBase.totalChunks()); }
  public record Status(int totalChunks) {}
}
