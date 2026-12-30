package com.example.homework.service;

import com.example.homework.common.DtoSupport;
import com.example.homework.domain.TestCase;
import org.springframework.stereotype.Service;
import tools.jackson.databind.ObjectMapper;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 轻量级在线代码运行与自动判题服务（支持 Java / Python）
 */
@Service
public class CodeJudgeService {

    private static final int MAX_OUTPUT_CHARS = 16000;
    private static final Pattern PUBLIC_CLASS_PATTERN = Pattern.compile("public\\s+class\\s+([A-Za-z_][A-Za-z0-9_]*)");
    private static final Pattern ANY_CLASS_PATTERN = Pattern.compile("class\\s+([A-Za-z_][A-Za-z0-9_]*)");

    private final ObjectMapper objectMapper;
    private volatile String cachedPythonCmd;

    public CodeJudgeService(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    public record RunResult(
            String status,
            String stdout,
            String stderr,
            long durationMs,
            int exitCode
    ) {}

    public record JudgeSummary(
            String status,
            int passedCases,
            int totalCases,
            double autoScore,
            String detailJson,
            List<Map<String, Object>> details
    ) {}

    /** 在线运行调试（单次输入） */
    public RunResult runOnce(String code, String language, String stdin, int timeLimitMs) {
        if (code == null || code.isBlank()) {
            return new RunResult("COMPILE_ERROR", "", "代码内容不能为空", 0, -1);
        }
        String lang = normalizeLanguage(language);
        int limit = timeLimitMs > 0 ? Math.min(timeLimitMs, 10000) : 3000;
        Path workDir = null;
        try {
            workDir = Files.createTempDirectory("hw-judge-");
            if ("java".equals(lang)) {
                PreparedJava java = prepareJava(workDir, code);
                if (java.error() != null) {
                    return java.error();
                }
                return executeProcess(List.of("java", "-Xmx128m", "-Dfile.encoding=UTF-8", "-cp", workDir.toString(), java.className()),
                        workDir, stdin, limit);
            } else if ("python".equals(lang)) {
                String pyCmd = resolvePythonCommand();
                if (pyCmd == null) {
                    return new RunResult("RUNTIME_ERROR", "", "当前运行环境未安装 Python3，请切换 Java 或在 Docker 环境中运行", 0, -1);
                }
                Path script = workDir.resolve("main.py");
                Files.writeString(script, code, StandardCharsets.UTF_8);
                return executeProcess(List.of(pyCmd, "-I", script.toString()), workDir, stdin, limit);
            }
            return new RunResult("RUNTIME_ERROR", "", "暂不支持在线运行语言：" + lang + "（支持 Java / Python）", 0, -1);
        } catch (Exception e) {
            return new RunResult("RUNTIME_ERROR", "", "判题执行异常：" + e.getMessage(), 0, -1);
        } finally {
            deleteQuietly(workDir);
        }
    }

    /** 批量运行全部测试用例并计算自动建议分 */
    public JudgeSummary judgeAll(String code, String language, List<TestCase> cases, double totalScore) {
        if (cases == null || cases.isEmpty()) {
            return new JudgeSummary("NO_CASES", 0, 0, 0.0, "[]", List.of());
        }
        String lang = normalizeLanguage(language);
        Path workDir = null;
        List<Map<String, Object>> details = new ArrayList<>();
        try {
            workDir = Files.createTempDirectory("hw-judge-batch-");
            String javaMainClass = null;
            Path pythonScript = null;
            String pyCmd = null;

            if ("java".equals(lang)) {
                PreparedJava prepared = prepareJava(workDir, code);
                if (prepared.error() != null) {
                    for (int i = 0; i < cases.size(); i++) {
                        TestCase tc = cases.get(i);
                        details.add(buildCaseResult(i + 1, tc, false, "COMPILE_ERROR", "", prepared.error().stderr(), prepared.error().durationMs()));
                    }
                    return new JudgeSummary("COMPILE_ERROR", 0, cases.size(), 0.0, toJson(details), details);
                }
                javaMainClass = prepared.className();
            } else if ("python".equals(lang)) {
                pyCmd = resolvePythonCommand();
                if (pyCmd == null) {
                    for (int i = 0; i < cases.size(); i++) {
                        TestCase tc = cases.get(i);
                        details.add(buildCaseResult(i + 1, tc, false, "RUNTIME_ERROR", "", "环境未安装 Python3", 0));
                    }
                    return new JudgeSummary("RUNTIME_ERROR", 0, cases.size(), 0.0, toJson(details), details);
                }
                pythonScript = workDir.resolve("main.py");
                Files.writeString(pythonScript, code, StandardCharsets.UTF_8);
            } else {
                return new JudgeSummary("UNSUPPORTED", 0, cases.size(), 0.0, "[]", List.of());
            }

            double weightSum = cases.stream()
                    .mapToDouble(c -> c.getScoreWeight() != null && c.getScoreWeight() > 0 ? c.getScoreWeight() : 1.0)
                    .sum();
            double earnedWeight = 0.0;
            int passed = 0;
            boolean hasTimeout = false;
            boolean hasRuntimeErr = false;

            for (int i = 0; i < cases.size(); i++) {
                TestCase tc = cases.get(i);
                int limit = tc.getTimeLimitMs() != null && tc.getTimeLimitMs() > 0 ? tc.getTimeLimitMs() : 3000;
                List<String> cmd = "java".equals(lang)
                        ? List.of("java", "-Xmx128m", "-Dfile.encoding=UTF-8", "-cp", workDir.toString(), javaMainClass)
                        : List.of(pyCmd, "-I", pythonScript.toString());

                RunResult r = executeProcess(cmd, workDir, tc.getInputData(), limit);
                boolean ok = "OK".equals(r.status()) && normalizeOutput(r.stdout()).equals(normalizeOutput(tc.getExpectedOutput()));
                String caseStatus;
                if (ok) {
                    caseStatus = "PASSED";
                    passed++;
                    earnedWeight += (tc.getScoreWeight() != null && tc.getScoreWeight() > 0 ? tc.getScoreWeight() : 1.0);
                } else if ("TIME_LIMIT".equals(r.status())) {
                    caseStatus = "TIME_LIMIT";
                    hasTimeout = true;
                } else if (!"OK".equals(r.status())) {
                    caseStatus = "RUNTIME_ERROR";
                    hasRuntimeErr = true;
                } else {
                    caseStatus = "WRONG_ANSWER";
                }
                details.add(buildCaseResult(i + 1, tc, ok, caseStatus, r.stdout(), r.stderr(), r.durationMs()));
            }

            double autoScore = weightSum > 0 ? Math.round((earnedWeight / weightSum) * totalScore * 10.0) / 10.0 : 0.0;
            String overall;
            if (passed == cases.size()) {
                overall = "ACCEPTED";
            } else if (passed > 0) {
                overall = "PARTIAL";
            } else if (hasTimeout) {
                overall = "TIME_LIMIT";
            } else if (hasRuntimeErr) {
                overall = "RUNTIME_ERROR";
            } else {
                overall = "WRONG_ANSWER";
            }
            return new JudgeSummary(overall, passed, cases.size(), autoScore, toJson(details), details);
        } catch (Exception e) {
            return new JudgeSummary("RUNTIME_ERROR", 0, cases.size(), 0.0, "[]", List.of());
        } finally {
            deleteQuietly(workDir);
        }
    }

    private record PreparedJava(String className, RunResult error) {}

    private PreparedJava prepareJava(Path workDir, String code) throws IOException, InterruptedException {
        String className = "Main";
        Matcher pub = PUBLIC_CLASS_PATTERN.matcher(code);
        if (pub.find()) {
            className = pub.group(1);
        } else {
            Matcher any = ANY_CLASS_PATTERN.matcher(code);
            if (any.find()) {
                className = any.group(1);
            }
        }
        Path src = workDir.resolve(className + ".java");
        Files.writeString(src, code, StandardCharsets.UTF_8);

        RunResult compile = executeProcess(List.of("javac", "-encoding", "UTF-8", src.toString()), workDir, null, 8000);
        if (!"OK".equals(compile.status())) {
            String err = (compile.stderr() != null && !compile.stderr().isBlank()) ? compile.stderr() : compile.stdout();
            return new PreparedJava(className, new RunResult("COMPILE_ERROR", "", err, compile.durationMs(), compile.exitCode()));
        }
        return new PreparedJava(className, null);
    }

    private RunResult executeProcess(List<String> command, Path workDir, String stdin, int timeLimitMs)
            throws IOException, InterruptedException {
        ProcessBuilder pb = new ProcessBuilder(command);
        pb.directory(workDir.toFile());
        pb.environment().put("PYTHONIOENCODING", "utf-8");

        long start = System.currentTimeMillis();
        Process proc = pb.start();

        if (stdin != null && !stdin.isEmpty()) {
            try (OutputStream os = proc.getOutputStream()) {
                os.write(stdin.getBytes(StandardCharsets.UTF_8));
                os.flush();
            } catch (IOException ignored) {
            }
        } else {
            try {
                proc.getOutputStream().close();
            } catch (IOException ignored) {
            }
        }

        StringBuilder outBuf = new StringBuilder();
        StringBuilder errBuf = new StringBuilder();
        Thread outThread = Thread.startVirtualThread(() -> readLimited(proc.getInputStream(), outBuf));
        Thread errThread = Thread.startVirtualThread(() -> readLimited(proc.getErrorStream(), errBuf));

        boolean finished = proc.waitFor(timeLimitMs, TimeUnit.MILLISECONDS);
        long duration = System.currentTimeMillis() - start;
        if (!finished) {
            proc.destroyForcibly();
            outThread.join(300);
            errThread.join(300);
            return new RunResult("TIME_LIMIT", outBuf.toString(), "运行超时（超过 " + timeLimitMs + "ms）", duration, -1);
        }
        outThread.join(500);
        errThread.join(500);
        int exit = proc.exitValue();
        String status = exit == 0 ? "OK" : "RUNTIME_ERROR";
        return new RunResult(status, outBuf.toString(), errBuf.toString(), duration, exit);
    }

    private void readLimited(InputStream is, StringBuilder target) {
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8))) {
            char[] buf = new char[1024];
            int n;
            while ((n = reader.read(buf)) != -1) {
                if (target.length() < MAX_OUTPUT_CHARS) {
                    int take = Math.min(n, MAX_OUTPUT_CHARS - target.length());
                    target.append(buf, 0, take);
                }
            }
        } catch (IOException ignored) {
        }
    }

    private Map<String, Object> buildCaseResult(int index, TestCase tc, boolean passed, String status,
                                                String actualOutput, String errorMsg, long durationMs) {
        return DtoSupport.map(
                "index", index,
                "caseId", tc.getId(),
                "sample", Boolean.TRUE.equals(tc.getSample()),
                "passed", passed,
                "status", status,
                "input", tc.getInputData() == null ? "" : tc.getInputData(),
                "expectedOutput", tc.getExpectedOutput() == null ? "" : tc.getExpectedOutput(),
                "actualOutput", actualOutput == null ? "" : actualOutput.trim(),
                "error", errorMsg == null ? "" : errorMsg.trim(),
                "durationMs", durationMs
        );
    }

    private String normalizeOutput(String raw) {
        if (raw == null) {
            return "";
        }
        String[] lines = raw.replace("\r\n", "\n").replace("\r", "\n").split("\n", -1);
        List<String> cleaned = new ArrayList<>();
        for (String line : lines) {
            cleaned.add(line.stripTrailing());
        }
        while (!cleaned.isEmpty() && cleaned.get(cleaned.size() - 1).isEmpty()) {
            cleaned.remove(cleaned.size() - 1);
        }
        return String.join("\n", cleaned);
    }

    private String normalizeLanguage(String language) {
        if (language == null || language.isBlank()) {
            return "java";
        }
        String lower = language.trim().toLowerCase();
        if (lower.startsWith("py")) {
            return "python";
        }
        return lower;
    }

    private String resolvePythonCommand() {
        if (cachedPythonCmd != null) {
            return cachedPythonCmd.isEmpty() ? null : cachedPythonCmd;
        }
        for (String candidate : List.of("python3", "python")) {
            try {
                Process p = new ProcessBuilder(candidate, "--version").start();
                if (p.waitFor(2, TimeUnit.SECONDS) && p.exitValue() == 0) {
                    cachedPythonCmd = candidate;
                    return candidate;
                }
            } catch (Exception ignored) {
            }
        }
        cachedPythonCmd = "";
        return null;
    }

    private String toJson(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (Exception e) {
            return "[]";
        }
    }

    private void deleteQuietly(Path dir) {
        if (dir == null) {
            return;
        }
        try (var stream = Files.walk(dir)) {
            stream.sorted(Comparator.reverseOrder()).forEach(p -> {
                try {
                    Files.deleteIfExists(p);
                } catch (IOException ignored) {
                }
            });
        } catch (IOException ignored) {
        }
    }
}
