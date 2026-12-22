# Spring AI RAG

Asistente de preguntas y respuestas sobre tus propios documentos PDF, construido con **Spring Boot**, **Spring AI**, **OpenAI** y **pgvector**. Subes un PDF, el sistema lo indexa y luego puedes hacerle preguntas en lenguaje natural. Las respuestas se basan únicamente en el contenido del documento.

## Cómo funciona

```
 PDF ──► Reader ──► Limpieza ──► Splitter ──► Embeddings ──► pgvector
                                                                │
 Pregunta ──► Búsqueda por similitud (top-K) ◄──────────────────┘
                         │
                         ▼
               Contexto + pregunta ──► LLM ──► Respuesta
```

**Indexación** (`POST /index-upload/pdf`)
1. `PagePdfDocumentReader` lee el PDF y genera un `Document` por página.
2. Se normalizan los espacios y se descartan las páginas sin texto.
3. `TokenTextSplitter` divide el texto en chunks pequeños.
4. `VectorStore` genera el embedding de cada chunk y lo guarda en pgvector, con el nombre del archivo en el metadato `source`.

**Consulta** (`POST /rag/ask`)
1. `QuestionAnswerAdvisor` busca en pgvector los fragmentos más parecidos a la pregunta.
2. Esos fragmentos se añaden al prompt como contexto.
3. El modelo responde usando solo ese contexto. Si la respuesta no está, contesta: *"No encontré información en el documento"*.

## Tecnologías

- Java y Spring Boot (las versiones están en el `pom.xml`)
- Spring AI (OpenAI, `QuestionAnswerAdvisor`, lector de PDF, pgvector)
- PostgreSQL con la extensión [pgvector](https://github.com/pgvector/pgvector)
- Docker Compose para la base de datos

## Requisitos

- JDK (la versión definida en `java.version` del `pom.xml`)
- Docker y Docker Compose
- Una API key de OpenAI

## Puesta en marcha

**1. Clona el repositorio**

```bash
git clone https://github.com/TU_USUARIO/springai-rag.git
cd springai-rag
```

**2. Configura las variables de entorno**

```bash
cp .env.example .env
```

Edita `.env` y completa los valores:

```
OPENAI_API_KEY=tu-clave-de-openai
USER_DATABASE=postgres
PASSWORD_DATABASE=una-contraseña-local
```

> El archivo `.env` está en el `.gitignore`. No lo subas nunca al repositorio.

**3. Levanta la base de datos**

```bash
docker compose up -d
```

Esto inicia PostgreSQL con pgvector en el puerto `5433` y crea la base `spring_ai_rag`.

**4. Ejecuta la aplicación**

```bash
./mvnw spring-boot:run
```

La aplicación queda disponible en `http://localhost:8080`. Al arrancar, Spring AI crea la tabla `vector_store` (`initialize-schema=true`).

## Uso

**Subir un PDF**

```bash
curl -X POST http://localhost:8080/index-upload/pdf \
  -F "file=@documento.pdf"
```

**Hacer una pregunta**

```bash
curl -X POST http://localhost:8080/rag/ask \
  -H "Content-Type: application/json" \
  -d '{"question":"¿Qué dice el documento sobre el plazo de devolución?"}'
```

Respuesta:

```json
{ "answer": "..." }
```

## Configuración relevante

| Propiedad | Para qué sirve |
|---|---|
| `spring.ai.openai.api-key` | Clave de OpenAI (se lee del `.env`) |
| `spring.ai.vectorstore.pgvector.initialize-schema` | Crea la tabla de vectores al arrancar |
| `spring.servlet.multipart.max-file-size` | Tamaño máximo del PDF a subir |

Parámetros de RAG en el código:

| Parámetro | Dónde | Efecto |
|---|---|---|
| `withChunkSize` | `DocumentPdfIndexService` | Tamaño de cada fragmento. Chunks pequeños dan búsquedas más precisas; muy pequeños pierden contexto |
| `topK` | `RagServiceImpl` | Cuántos fragmentos se envían al modelo como contexto |
| `similarityThreshold` | `RagServiceImpl` | Similitud mínima para considerar un fragmento relevante |

## Limitaciones conocidas

- Solo procesa PDFs con texto seleccionable. Los PDFs escaneados (imágenes) no se indexan.
- Subir dos veces el mismo PDF duplica sus fragmentos en la base.
- No incluye autenticación: es un proyecto de aprendizaje, no está listo para producción.

## Próximos pasos

- Evitar duplicados al reindexar (borrar por el metadato `source`).
- Devolver las fuentes (archivo y página) junto con cada respuesta.
- Tests de los servicios y manejo de errores centralizado con `@RestControllerAdvice`.
- Exponer la consulta como servidor MCP.
