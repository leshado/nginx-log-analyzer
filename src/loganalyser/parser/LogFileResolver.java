package loganalyser.parser;

import java.io.IOException;
import java.nio.file.FileSystems;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.PathMatcher;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.logging.Logger;

public class LogFileResolver {
    private static final Logger LOGGER = Logger.getLogger(LogFileResolver.class.getName());
    private static final Set<String> SUPPORTED_EXTENSIONS = Set.of(".txt", ".log");

    public List<Path> resolve(List<String> patterns) {
        List<Path> result = new ArrayList<>();
        for (String pattern : patterns) {
            List<Path> resolved = resolvePattern(pattern);
            if (resolved.isEmpty()) {
                throw new IllegalArgumentException(
                        "Файлы не найдены по шаблону: " + pattern);
            }
            result.addAll(resolved);
        }
        return result;
    }

    private List<Path> resolvePattern(String pattern) {
        List<Path> files = new ArrayList<>();
        Path patternPath = Path.of(pattern);

        if (Files.isRegularFile(patternPath)) {
            validateFileExtension(patternPath);
            files.add(patternPath);
            return files;
        }

        String normalizedPattern = pattern.replace("\\", "/");
        int globStart = findGlobStart(normalizedPattern);

        Path baseDir;
        String globPattern;

        if (globStart == -1) {
            return files;
        } else {
            String basePart = normalizedPattern.substring(0, normalizedPattern.lastIndexOf('/', globStart) + 1);
            if (basePart.isEmpty()) {
                baseDir = Path.of(".");
                globPattern = normalizedPattern;
            } else {
                baseDir = Path.of(basePart);
                globPattern = normalizedPattern.substring(basePart.length());
            }
        }

        if (!Files.isDirectory(baseDir)) {
            return files;
        }

        PathMatcher matcher = FileSystems.getDefault().getPathMatcher("glob:" + globPattern);

        try {
            Files.walkFileTree(baseDir, new SimpleFileVisitor<>() {
                @Override
                public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) {
                    Path relativePath = baseDir.relativize(file);
                    if (matcher.matches(relativePath) && Files.isRegularFile(file)) {
                        String fileName = file.getFileName().toString().toLowerCase();
                        boolean supported = SUPPORTED_EXTENSIONS.stream()
                                .anyMatch(fileName::endsWith);
                        if (supported) {
                            files.add(file);
                        } else {
                            throw new IllegalArgumentException(
                                    "Неподдерживаемый формат файла: " + file.getFileName()
                                            + ". Поддерживаемые форматы: " + SUPPORTED_EXTENSIONS);
                        }
                    }
                    return FileVisitResult.CONTINUE;
                }

                @Override
                public FileVisitResult visitFileFailed(Path file, IOException exc) {
                    LOGGER.warning("Не удалось получить доступ к файлу: " + file);
                    return FileVisitResult.CONTINUE;
                }
            });
        } catch (IOException e) {
            LOGGER.warning("Ошибка при обходе директории: " + baseDir + " - " + e.getMessage());
        }
        return files;
    }

    private int findGlobStart(String pattern) {
        for (int i = 0; i < pattern.length(); i++) {
            char c = pattern.charAt(i);
            if (c == '*' || c == '?' || c == '[' || c == '{') {
                return i;
            }
        }
        return -1;
    }

    private void validateFileExtension(Path file) {
        String fileName = file.getFileName().toString();
        boolean supported = SUPPORTED_EXTENSIONS.stream()
                .anyMatch(ext -> fileName.toLowerCase().endsWith(ext));
        if (!supported) {
            throw new IllegalArgumentException(
                    "Неподдерживаемый формат файла: " + fileName
                            + ". Поддерживаемые форматы: " + SUPPORTED_EXTENSIONS);
        }
    }
}
