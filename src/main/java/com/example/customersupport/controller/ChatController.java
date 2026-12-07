package com.example.customersupport.controller;
import com.example.customersupport.dto.*;
import com.example.customersupport.service.ChatService;
import jakarta.validation.Valid;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.*;
@RestController
@RequestMapping("/api/chat")
@Tag(name = "Chat", description = "Customer support chat endpoints")
public class ChatController {
  private final ChatService service;
  public ChatController(ChatService service) { this.service = service; }
  @Operation(summary = "Ask a customer support question", description = "Answers using the local model and any indexed company documents.")
  @PostMapping public ChatResponse chat(@Valid @RequestBody ChatRequest request) { return service.answer(request.question()); }
}
