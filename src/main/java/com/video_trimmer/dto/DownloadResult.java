package com.video_trimmer.dto;

import java.nio.file.Path;

public record DownloadResult(
        Path filePath,
        Path temporaryDirectory,
        String fileName,
        String contentType
) {
}
