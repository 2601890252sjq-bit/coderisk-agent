package com.coderisk.rag;

import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Service
public class ChunkingService {
    private static final int MAX_CHUNK_CHARS = 800;

    public List<ChunkDraft> chunkDocument(
            String sourceType,
            String sourceTitle,
            String filePath,
            String content
    ) {
        if (content == null || content.isBlank()) {
            return List.of();
        }

        if ("doc".equals(sourceType)) {
            return chunkMarkdown(sourceType, sourceTitle, filePath, content);
        }
        return chunkBySize(sourceType, sourceTitle, filePath, content);
    }

    private List<ChunkDraft> chunkMarkdown(
            String sourceType,
            String sourceTitle,
            String filePath,
            String content
    ) {
        String[] sections = content.split("(?m)^##\\s+");
        if (sections.length == 1) {
            return chunkBySize(sourceType, sourceTitle, filePath, content);
        }

        List<ChunkDraft> chunks = new ArrayList<>();
        int lineNumber = 1;
        for (String section : sections) {
            if (section.isBlank()) {
                continue;
            }
            String sectionContent = section.strip();
            int lineCount = sectionContent.lines().toArray().length;
            chunks.add(new ChunkDraft(
                    sourceType,
                    sourceTitle,
                    filePath,
                    lineNumber,
                    lineNumber + Math.max(0, lineCount - 1),
                    sectionContent
            ));
            lineNumber += lineCount + 1;
        }
        return List.copyOf(chunks);
    }

    private List<ChunkDraft> chunkBySize(
            String sourceType,
            String sourceTitle,
            String filePath,
            String content
    ) {
        if (content.length() <= MAX_CHUNK_CHARS) {
            int lineCount = content.lines().toArray().length;
            return List.of(new ChunkDraft(
                    sourceType,
                    sourceTitle,
                    filePath,
                    1,
                    Math.max(1, lineCount),
                    content.strip()
            ));
        }

        List<ChunkDraft> chunks = new ArrayList<>();
        String[] lines = content.split("\\R");
        StringBuilder buffer = new StringBuilder();
        int chunkStartLine = 1;
        int currentLine = 1;

        for (String line : lines) {
            if (buffer.length() + line.length() + 1 > MAX_CHUNK_CHARS && !buffer.isEmpty()) {
                chunks.add(new ChunkDraft(
                        sourceType,
                        sourceTitle,
                        filePath,
                        chunkStartLine,
                        currentLine - 1,
                        buffer.toString().strip()
                ));
                buffer = new StringBuilder();
                chunkStartLine = currentLine;
            }
            if (!buffer.isEmpty()) {
                buffer.append('\n');
            }
            buffer.append(line);
            currentLine++;
        }

        if (!buffer.isEmpty()) {
            chunks.add(new ChunkDraft(
                    sourceType,
                    sourceTitle,
                    filePath,
                    chunkStartLine,
                    currentLine - 1,
                    buffer.toString().strip()
            ));
        }
        return List.copyOf(chunks);
    }
}
