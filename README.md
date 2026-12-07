# AI Customer Support Assistant

Learning MVP using Java 21, Spring Boot 4.0.10, Spring AI 2.0.3 and local Ollama. Spring AI 2.0.x supports Spring Boot 4.0.x.

## Features
- Chat REST API backed by a local Ollama LLM.
- PDF upload and text extraction using Apache PDFBox.
- Text chunking and embeddings using Ollama.
- In-memory semantic retrieval with cosine similarity.
- RAG prompt: retrieved company-document text is provided to the LLM.

## Prerequisites (macOS)
- Java 21
- Maven (`brew install maven`)
- Ollama: https://ollama.com/download

Download models:
```bash
ollama pull llama3.2
ollama pull nomic-embed-text
```
Check Ollama:
```bash
curl http://localhost:11434
```

## Run
```bash
mvn -version
mvn clean spring-boot:run
```
Application: http://localhost:8080

## API documentation
Swagger UI: http://localhost:8080/swagger-ui.html
OpenAPI JSON: http://localhost:8080/v3/api-docs
RAG Debug Dashboard: http://localhost:8080/rag-debug.html

## API endpoints
- `GET /api/health` — application health.
- `POST /api/chat` — ask a customer support question (`{"question":"..."}`).
- `POST /api/documents/upload` — upload a PDF as multipart form data in the `file` field.
- `GET /api/documents/status` — number of chunks currently in the in-memory knowledge base.
- `GET /api/rag/stats` — document count, chunk count, and embedding dimensions.
- `GET /api/rag/chunks` — inspect stored chunk text; add `?includeEmbeddings=true` to include vectors.
- `GET /api/rag/search?question=...` — retrieve the top four chunks with cosine similarity scores, without calling the LLM.
- `POST /api/rag/debug` — return top matches, the exact context assembled for Ollama, and the generated answer.

The dashboard can upload a PDF, inspect stored chunks and vectors, run retrieval without generation, or run retrieval followed by Ollama generation. The index and embeddings live in memory and reset when the application restarts.

RAG inspection examples:
```bash
curl http://localhost:8080/api/rag/stats
curl http://localhost:8080/api/rag/chunks
curl 'http://localhost:8080/api/rag/chunks?includeEmbeddings=true'
curl -G http://localhost:8080/api/rag/search --data-urlencode 'question=What is the return policy?'
curl -X POST http://localhost:8080/api/rag/debug \
  -H 'Content-Type: application/json' \
  -d '{"question":"What is the return policy?"}'
```

Health:
```bash
curl http://localhost:8080/api/health
```

## Chat API
```bash
curl -X POST http://localhost:8080/api/chat \
  -H "Content-Type: application/json" \
  -d '{"question":"Explain your refund policy."}'
```

## Upload a PDF
```bash
curl -X POST http://localhost:8080/api/documents/upload \
  -F "file=@./sample-refund-policy.pdf"
```
Check indexed chunks:
```bash
curl http://localhost:8080/api/documents/status
```
Ask from uploaded policy:
```bash
curl -X POST http://localhost:8080/api/chat \
  -H "Content-Type: application/json" \
  -d '{"question":"How many days do customers have to return an item?"}'
```

## RAG flow
1. Upload PDF.
2. PDFBox extracts text.
3. KnowledgeBaseService splits text into overlapping chunks.
4. Spring AI Ollama EmbeddingModel creates vectors.
5. Vectors/chunks are stored in memory for this MVP.
6. Question is embedded and top four chunks are retrieved using cosine similarity.
7. Retrieved context is sent to ChatClient.
8. Answer and source filenames are returned.

## Limitations
- In-memory knowledge base is cleared when the application restarts.
- No persistent pgvector database yet.
- No authentication, chat history persistence, OCR, tenant isolation, rate limiting or production guardrails.
- Validate generated answers before using them for business-critical decisions.
- Do not upload confidential documents unless authorized.

## Troubleshooting
`ollama list` should show both `llama3.2` and `nomic-embed-text`. If missing, pull them.
`java -version` and `mvn -version` should both report Java 21.
If the app cannot connect to Ollama, open the Ollama app and retry.
