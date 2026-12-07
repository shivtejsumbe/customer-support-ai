package com.example.customersupport.service;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
@Service
public class PdfIngestionService {
  private final KnowledgeBaseService knowledgeBase;
  public PdfIngestionService(KnowledgeBaseService knowledgeBase) { this.knowledgeBase = knowledgeBase; }
  public int ingest(MultipartFile file) throws Exception {
    if (file.isEmpty()) throw new IllegalArgumentException("The uploaded PDF is empty.");
    String name = file.getOriginalFilename() == null ? "uploaded.pdf" : file.getOriginalFilename();
    if (!name.toLowerCase().endsWith(".pdf")) throw new IllegalArgumentException("Only PDF files are supported.");
    try (PDDocument pdf = Loader.loadPDF(file.getBytes())) {
      String text = new PDFTextStripper().getText(pdf);
      if (text == null || text.isBlank()) throw new IllegalArgumentException("No extractable text found. Scanned PDFs need OCR.");
      return knowledgeBase.addDocument(name, text);
    }
  }
}
