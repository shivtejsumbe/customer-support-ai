package com.example.customersupport.controller;
import com.example.customersupport.dto.*;
import com.example.customersupport.service.ChatService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;
@RestController
@RequestMapping("/api/chat")
public class ChatController {
  private final ChatService service;
  public ChatController(ChatService service) { this.service = service; }
  @PostMapping public ChatResponse chat(@Valid @RequestBody ChatRequest request) { return service.answer(request.question()); }
}
