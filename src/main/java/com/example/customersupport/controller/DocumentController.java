package com.example.customersupport.controller;
import com.example.customersupport.dto.UploadResponse;
import com.example.customersupport.service.*;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
@RestController
@RequestMapping("/api/documents")
public class DocumentController {
  private final PdfIngestionService ingestion;
  private final KnowledgeBaseService knowledgeBase;
  public DocumentController(PdfIngestionService ingestion, KnowledgeBaseService knowledgeBase) { this.ingestion=ingestion; this.knowledgeBase=knowledgeBase; }
  @PostMapping(value="/upload", consumes=MediaType.MULTIPART_FORM_DATA_VALUE)
  public UploadResponse upload(@RequestPart("file") MultipartFile file) throws Exception {
    int count=ingestion.ingest(file);
    return new UploadResponse(file.getOriginalFilename(), count, "PDF processed and chunks added to the in-memory knowledge base.");
  }
  @GetMapping("/status") public Status status() { return new Status(knowledgeBase.totalChunks()); }
  public record Status(int totalChunks) {}
}
