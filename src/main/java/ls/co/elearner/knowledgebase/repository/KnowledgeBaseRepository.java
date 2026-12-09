package ls.co.elearner.knowledgebase.repository;

import ls.co.elearner.config.IngestProperties;
import ls.co.elearner.exception.IngestException;
import ls.co.elearner.utils.IngestInputs;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Repository;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.locks.ReentrantLock;

/**
 * Talks to the knowledge base, which lives in elearner-ai and is reached by running its Python script
 * with ProcessBuilder and reading the JSON it prints after a marker line.
 */
@Repository
public class KnowledgeBaseRepository {

    private static final Logger logger = LoggerFactory.getLogger(KnowledgeBaseRepository.class);
    private static final String RESULT_MARKER = "---JSON_OUTPUT---";
    private static final ObjectMapper JSON_MAPPER = new ObjectMapper();

    private final IngestProperties ingestProperties;
    /** ChromaDB's local store is not meant for several writing processes at once, so runs are serialised. */
    private final ReentrantLock knowledgeBaseLock = new ReentrantLock();

    public KnowledgeBaseRepository(IngestProperties ingestProperties) {
        this.ingestProperties = ingestProperties;
    }

    /** Runs the script with the given arguments and returns the JSON result it printed. */
    public Map<String, Object> runIngestionScript(List<String> scriptArguments) {
        Path scriptPath = Paths.get(ingestProperties.script()).toAbsolutePath().normalize();
        if (!Files.isRegularFile(scriptPath)) {
            throw new IngestException(HttpStatus.SERVICE_UNAVAILABLE, "The ingestion script was not found");
        }
        String pythonInterpreter = resolvePythonInterpreter(ingestProperties.python());

        List<String> command = new ArrayList<>();
        command.add(pythonInterpreter);
        command.add(scriptPath.toString());
        command.addAll(scriptArguments);

        Path scriptOutputFile = null;
        knowledgeBaseLock.lock();
        try {
            scriptOutputFile = Files.createTempFile("elearner-ingest-out-", ".txt");
            ProcessBuilder processBuilder = new ProcessBuilder(command);
            processBuilder.directory(scriptPath.getParent().toFile());
            processBuilder.redirectErrorStream(true);
            // Output goes to a file, not a pipe, so a chatty script can never fill a buffer and hang the wait.
            processBuilder.redirectOutput(scriptOutputFile.toFile());

            Process process = processBuilder.start();
            if (!process.waitFor(ingestProperties.timeoutSeconds(), TimeUnit.SECONDS)) {
                process.destroyForcibly();
                throw new IngestException(HttpStatus.GATEWAY_TIMEOUT,
                        "Ingestion timed out after " + ingestProperties.timeoutSeconds() + " seconds");
            }
            String scriptOutputText = Files.readString(scriptOutputFile, StandardCharsets.UTF_8);
            return parseScriptResult(scriptOutputText, process.exitValue());
        } catch (IOException ioException) {
            logger.error("Could not start the ingestion script", ioException);
            throw new IngestException(HttpStatus.SERVICE_UNAVAILABLE, "The ingestion script could not be started");
        } catch (InterruptedException interruptedException) {
            Thread.currentThread().interrupt();
            throw new IngestException(HttpStatus.INTERNAL_SERVER_ERROR, "Ingestion was interrupted");
        } finally {
            knowledgeBaseLock.unlock();
            IngestInputs.deleteRecursivelyQuietly(scriptOutputFile);
        }
    }

    private Map<String, Object> parseScriptResult(String scriptOutputText, int exitCode) {
        int markerPosition = scriptOutputText.lastIndexOf(RESULT_MARKER);
        if (markerPosition < 0) {
            // Keep the details in the server log only; the script's own output stays off the wire.
            logger.error("Ingestion script exited with {} and no result. Output tail: {}", exitCode, IngestInputs.tailOfText(scriptOutputText));
            throw new IngestException(HttpStatus.INTERNAL_SERVER_ERROR, "The ingestion script failed to run");
        }
        String resultJson = scriptOutputText.substring(markerPosition + RESULT_MARKER.length()).strip();
        Map<String, Object> scriptResult;
        try {
            scriptResult = JSON_MAPPER.readValue(resultJson, new TypeReference<Map<String, Object>>() {});
        } catch (IOException ioException) {
            logger.error("Unreadable result from the ingestion script: {}", IngestInputs.tailOfText(resultJson));
            throw new IngestException(HttpStatus.INTERNAL_SERVER_ERROR, "The ingestion script returned an unreadable result");
        }
        if (exitCode == 0 && !"error".equals(scriptResult.get("status"))) {
            return scriptResult;
        }
        // The browser gets the short message; the script's own output (which names the real cause) stays in the server log.
        logger.warn("Ingestion refused ({}): {}. Script output tail: {}",
                scriptResult.get("code"), scriptResult.get("message"), IngestInputs.tailOfText(scriptOutputText));
        throw new IngestException(httpStatusForScriptErrorCode(String.valueOf(scriptResult.get("code"))),
                String.valueOf(scriptResult.getOrDefault("message", "Ingestion failed")));
    }

    private static HttpStatus httpStatusForScriptErrorCode(String scriptErrorCode) {
        return switch (scriptErrorCode) {
            case "bad_input" -> HttpStatus.BAD_REQUEST;
            case "unsupported" -> HttpStatus.UNPROCESSABLE_ENTITY;
            case "no_material" -> HttpStatus.NOT_FOUND;
            case "config" -> HttpStatus.SERVICE_UNAVAILABLE;
            case "upstream" -> HttpStatus.BAD_GATEWAY;
            default -> HttpStatus.INTERNAL_SERVER_ERROR;
        };
    }

    private static String resolvePythonInterpreter(String configuredInterpreter) {
        if (configuredInterpreter == null || configuredInterpreter.isBlank()) {
            throw new IngestException(HttpStatus.SERVICE_UNAVAILABLE, "No Python interpreter is configured");
        }
        // A bare name such as python3 is looked up on the PATH; a path must exist.
        if (!configuredInterpreter.contains("/") && !configuredInterpreter.contains("\\")) {
            return configuredInterpreter;
        }
        Path interpreterPath = Paths.get(configuredInterpreter).toAbsolutePath().normalize();
        if (!Files.isExecutable(interpreterPath)) {
            throw new IngestException(HttpStatus.SERVICE_UNAVAILABLE,
                    "The Python environment is not set up. Run: python3 -m venv elearner-ai/.venv && elearner-ai/.venv/bin/pip install -r elearner-ai/requirements.txt");
        }
        return interpreterPath.toString();
    }
}
