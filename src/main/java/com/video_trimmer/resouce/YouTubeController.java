package com.video_trimmer.resouce;

import com.video_trimmer.dto.DownloadResult;
import com.video_trimmer.service.YouTubeService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.StreamingResponseBody;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;

@RestController
@RequestMapping("/api/youtube")
@RequiredArgsConstructor
public class YouTubeController {

    private final YouTubeService youTubeService;

    @PostMapping("/download")
    public ResponseEntity<StreamingResponseBody> download(
            @RequestParam String url,
            @RequestParam(defaultValue = "false") boolean audioOnly,
            @RequestParam(required = false) String format,
            @RequestParam(required = false) Integer quality,
            @RequestParam(defaultValue = "false") boolean subtitles,
            @RequestParam(defaultValue = "false") boolean playlist) {
        DownloadResult result = youTubeService.downloadVideo(url, audioOnly, format, subtitles, playlist, quality);

        StreamingResponseBody responseBody = outputStream -> {
            try (InputStream inputStream = Files.newInputStream(result.filePath())) {
                inputStream.transferTo(outputStream);
                outputStream.flush();
            } finally {
                deleteDirectory(result.temporaryDirectory());
            }
        };

        HttpHeaders headers = new HttpHeaders();

        headers.setContentDisposition(ContentDisposition.attachment().filename(result.fileName()).build());

        try {
            headers.setContentLength(Files.size(result.filePath()));
        } catch (Exception ignored) {
            // Streaming can still continue without Content-Length.
        }

        MediaType mediaType;

        try {
            mediaType = MediaType.parseMediaType(result.contentType());
        } catch (Exception exception) {
            mediaType = MediaType.APPLICATION_OCTET_STREAM;
        }

        return ResponseEntity.ok().headers(headers).contentType(mediaType).body(responseBody);
    }

    private void deleteDirectory(Path directory) {
        if (directory == null || Files.notExists(directory)) {
            return;
        }

        try (var paths = Files.walk(directory)) {
            paths.sorted((first, second) -> second.compareTo(first)).forEach(path -> {
                try {
                    Files.deleteIfExists(path);
                } catch (Exception ignored) {
                    // Log this failure in production.
                }
            });
        } catch (Exception ignored) {
            // Log this failure in production.
        }
    }
}

