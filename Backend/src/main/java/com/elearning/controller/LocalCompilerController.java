package com.elearning.controller;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import org.springframework.context.annotation.Profile;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Profile("dev")
@RequestMapping("/api/local-compiler")
public class LocalCompilerController {
    public record RunRequest(String language, String code) {}

    @PostMapping("/run")
    public ResponseEntity<Map<String, String>> run(@RequestBody RunRequest request) throws Exception {
        if (request.code() == null || request.code().length() > 20000 ||
            !("python".equals(request.language()) || "java".equals(request.language()))) {
            return ResponseEntity.badRequest().body(Map.of("output", "Python or Java code up to 20 KB is required."));
        }
        Path dir = Files.createTempDirectory("sdt-code-");
        try {
            boolean java = "java".equals(request.language());
            Path source = dir.resolve(java ? "Main.java" : "main.py");
            Files.writeString(source, request.code());
            if (java) {
                String compiled = execute(dir, "javac", "Main.java");
                if (!Files.exists(dir.resolve("Main.class"))) return ResponseEntity.ok(Map.of("output", compiled));
            }
            return ResponseEntity.ok(Map.of("output", execute(dir, java ? "java" : "python3", java ? "Main" : "main.py")));
        } finally {
            try (var paths = Files.walk(dir)) {
                paths.sorted(java.util.Comparator.reverseOrder()).forEach(path -> { try { Files.deleteIfExists(path); } catch (Exception ignored) {} });
            }
        }
    }

    private String execute(Path dir, String... command) throws Exception {
        Process process = new ProcessBuilder(command).directory(dir.toFile()).redirectErrorStream(true).start();
        boolean finished = process.waitFor(5, TimeUnit.SECONDS);
        if (!finished) {
            process.destroyForcibly();
            return "Execution timed out (5 seconds).";
        }
        String output = new String(process.getInputStream().readNBytes(16384));
        return output.isBlank() ? (process.exitValue() == 0 ? "Code executed successfully (no output)." : "Process exited with code " + process.exitValue()) : output;
    }
}
