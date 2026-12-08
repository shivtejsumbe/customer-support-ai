# AI Customer Support Assistant

A small demo app that answers customer support questions using your documents. Upload a PDF, ask a question, and the app looks for relevant passages before asking its local AI model to write an answer.

## What the app does

1. You upload a text-based PDF, such as a refund or returns policy.
2. The app reads the PDF and prepares short passages for searching.
3. When you ask a question, it finds the passages that seem most relevant.
4. A local AI model uses those passages to draft an answer and show which file it used.

This approach is called **retrieval-augmented generation (RAG)**. In plain terms, the app looks up information in your documents before it answers. The project is an educational demo, so check answers against the source document before relying on them.

## What you need

This project is set up for macOS and needs:

- **Java 21** to run the application. Install it from [Adoptium](https://adoptium.net/temurin/releases/?version=21).
- **Maven** to build and start the application. If you use Homebrew, run `brew install maven`.
- **Ollama** to run the AI models on your computer. Install it from [ollama.com](https://ollama.com/download).
- **Docker Desktop** to run PostgreSQL with pgvector locally. Install it from [docker.com](https://www.docker.com/products/docker-desktop/).

After installing Java and Maven, check that they are available in Terminal:

```bash
java -version
mvn -version
```

Both should report Java 21.

## Start the AI model

Open the Ollama app and leave it running. In Terminal, download the two models the app uses:

```bash
ollama pull llama3.2
ollama pull nomic-embed-text
```

`llama3.2` writes answers. `nomic-embed-text` helps the app find relevant passages in PDFs. The first download may take a little while.

## Start the local database

The application uses PostgreSQL with the `pgvector` extension to keep document chunks and their embeddings between restarts. Docker Desktop must be running.

From the project folder, start the database:

```bash
docker compose up -d postgres
docker compose ps
```

The database is available only on this Mac at `localhost:5432`. Its login settings are kept in the ignored `.env` file; copy `.env.example` to `.env` and choose a local password when setting up a fresh checkout. The first application startup creates the database tables and enables the vector extension.

Uploaded PDF text chunks and embeddings are stored in Docker's `postgres_data` volume. Stopping the database does not remove them. To stop it, run `docker compose stop postgres`. **Do not run `docker compose down -v` unless you intend to erase the saved database data.** The original PDF file and chat history are not stored in this version.

## Start the application

Open Terminal in the project folder (the folder containing `pom.xml`) and start the app:

```bash
mvn spring-boot:run
```

Keep this Terminal window open while using the app. When the startup messages finish, the server is available at `http://localhost:8080`.

To stop it, return to that Terminal window and press **Control+C**.

## Try it in your browser

### 1. Open the RAG Debug Dashboard

Go to [http://localhost:8080/rag-debug.html](http://localhost:8080/rag-debug.html). From this page you can:

- Upload a PDF and see how many passages were added.
- Browse the saved passages and their source file names.
- Optionally display the numerical embedding vectors.
- Search for passages relevant to a question without asking the AI to answer.
- Ask Ollama to answer and inspect the passages and context used to create its response.

Use a PDF that contains selectable text. Scanned PDFs that are just images are not supported because this demo does not include OCR.

### 2. Ask the customer support API

There is not a separate chat screen yet. To try the chat endpoint, open [Swagger UI](http://localhost:8080/swagger-ui.html):

1. Expand **POST `/api/chat`**.
2. Select **Try it out**.
3. Use this request body:

   ```json
   {
     "question": "What is the return policy?"
   }
   ```

4. Select **Execute**. The response shows the answer, source file names, and number of passages retrieved.

For answers grounded in your own policy, upload the PDF in the dashboard first. Without indexed documents, the app can still ask Ollama a general question, but it has no company policy to look up.

## Sample PDF Documents

Two sample customer support PDFs are included in `src/main/resources/sample-pdf/`:

- `customer_support_knowledge_base_sample.pdf`
- `customer_support_knowledge_base_sample_2.pdf`

They contain fictional customer support information for testing the RAG (retrieval-augmented generation) pipeline. Use them to try the document upload and question-answering flow:

1. Open the RAG Debug Dashboard above and upload one of the PDFs. You can also upload a PDF through `POST /api/documents/upload` in Swagger UI.
2. Ask a question through `POST /api/chat` in Swagger UI.
3. Check the retrieved passages in the dashboard or use `POST /api/rag/debug` to inspect the retrieved chunks, context sent to the model, and answer.
4. Compare the answer with the sample PDF to see whether it is supported by the document.

These sample PDFs are provided for testing and demonstration purposes only.

## RAG inspection APIs

The dashboard uses these endpoints. You can also try them in Swagger UI:

| Endpoint | What it shows |
| --- | --- |
| `GET /api/rag/stats` | Number of PDFs and passages, vector size, and chunking settings |
| `GET /api/rag/chunks` | Saved passages and their source file names |
| `GET /api/rag/chunks?includeEmbeddings=true` | Saved passages plus their numerical vectors; this response can be large |
| `GET /api/rag/search?question=...` | The four closest passages and their cosine similarity scores; does not call Ollama |
| `POST /api/rag/debug` | Retrieved passages, the context sent to Ollama, and Ollama’s final answer |

Example commands for Terminal:

```bash
curl http://localhost:8080/api/rag/stats
curl http://localhost:8080/api/rag/chunks
curl -G http://localhost:8080/api/rag/search \
  --data-urlencode 'question=What is the return policy?'
curl -X POST http://localhost:8080/api/rag/debug \
  -H 'Content-Type: application/json' \
  -d '{"question":"What is the return policy?"}'
```

The similarity score helps compare results. A higher score means the passage is a closer match to the question; it is not a confidence percentage.

## Other API endpoints

- `GET /api/health` — confirms the application is responding.
- `POST /api/chat` — asks a question and returns an answer, sources, and retrieved passage count.
- `POST /api/documents/upload` — accepts a PDF upload.
- `GET /api/documents/status` — returns the total number of saved passages.

The OpenAPI definition is available at [http://localhost:8080/v3/api-docs](http://localhost:8080/v3/api-docs).

## Important limitations

- Uploaded document chunks and their vectors are saved in the local PostgreSQL database, so they remain after the app restarts as long as the Docker volume is kept.
- The original PDF files and chat history are not saved.
- Scanned PDFs need OCR, which is not included.
- This demo has no authentication or production security controls. Do not expose it to the public internet or upload confidential documents.
- Ollama is configured at `http://localhost:11434`, so model requests run on the same computer by default.

## Troubleshooting

**The app cannot connect to Ollama**

Open the Ollama app, then check that the models are installed:

```bash
ollama list
```

The list should include `llama3.2` and `nomic-embed-text`.

**The dashboard or Swagger UI does not load**

Make sure the application is still running in Terminal and that startup completed. Open the page again at `http://localhost:8080/rag-debug.html` or `http://localhost:8080/swagger-ui.html`.

**A PDF uploads but no passages appear**

Use a PDF with selectable text. Image-only scans cannot be read by this version of the app.
