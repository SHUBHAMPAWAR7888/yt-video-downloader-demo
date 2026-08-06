package com.video_trimmer.serviceimpl;

import com.video_trimmer.config.FFmpegProperties;
import com.video_trimmer.dto.DownloadResult;
import com.video_trimmer.exceptionhandeler.YouTubeDownloadException;
import com.video_trimmer.service.YouTubeService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

@Service
@RequiredArgsConstructor
@Slf4j
public class YouTubeServiceImpl implements YouTubeService {

    private final FFmpegProperties fFmpegProperties;
    private static final Set<Integer> SUPPORTED_QUALITIES = Set.of(144, 240, 360, 480, 720, 1080, 1440, 2160);

    @Override
    public DownloadResult downloadVideo(String videoUrl, boolean audioOnly, String format, boolean subtitles, boolean playlist, Integer quality) {
        if (quality != null && !SUPPORTED_QUALITIES.contains(quality)) {
            throw new IllegalArgumentException("Unsupported quality. Allowed values: "+ SUPPORTED_QUALITIES);
        }
        validateUrl(videoUrl);

        Path temporaryDirectory = createTemporaryDirectory();

        try {
            List<String> command = buildCommand(videoUrl, audioOnly, format, subtitles, playlist, temporaryDirectory, quality);

            executeCommand(command);

            List<Path> downloadedFiles = findDownloadedFiles(temporaryDirectory);

            if (downloadedFiles.isEmpty()) {
                throw new YouTubeDownloadException("Download completed, but no output file was created.");
            }

            /*
             * A ZIP is returned when:
             * 1. A playlist contains multiple files.
             * 2. Subtitles create both video and subtitle files.
             * 3. yt-dlp creates any other supporting files.
             */
            if (downloadedFiles.size() > 1) {
                Path zipFile = createZipFile(temporaryDirectory, downloadedFiles);

                return new DownloadResult(zipFile, temporaryDirectory, zipFile.getFileName().toString(), "application/zip");
            }

            Path downloadedFile = downloadedFiles.getFirst();

            return new DownloadResult(downloadedFile, temporaryDirectory, downloadedFile.getFileName().toString(), resolveContentType(downloadedFile));

        } catch (RuntimeException exception) {
            deleteDirectory(temporaryDirectory);
            throw exception;
        }
    }

    private List<String> buildCommand(String videoUrl, boolean audioOnly, String format, boolean subtitles, boolean playlist, Path temporaryDirectory, Integer quality) {

        String ytDlpPath = Paths.get(fFmpegProperties.getYtDlpPath()).toString();
        String denoPath = Paths.get(fFmpegProperties.getDenoPath()).toString();

        List<String> command = new ArrayList<>();

        command.add(ytDlpPath);
        command.add("--verbose");

        command.add("--js-runtimes");
        command.add("deno:" + denoPath);

        command.add("--remote-components");
        command.add("ejs:github");

        command.add("--ffmpeg-location");
        command.add(Paths.get(fFmpegProperties.getPath()).getParent().toString());

        command.add("--no-mtime");

        command.add("-o");
        command.add(temporaryDirectory.resolve("%(title)s.%(ext)s").toString());

        if (audioOnly) {
            command.add("-x");

            command.add("--audio-format");
            command.add(
                    StringUtils.hasText(format)
                            ? format.trim()
                            : "mp3"
            );

        } else {
            command.add("-f");

            if (quality != null) {
                command.add(
                        "bestvideo[height<=" + quality + "]"
                                + "+bestaudio/"
                                + "best[height<=" + quality + "]"
                );
            } else {
                command.add("bv*+ba/b");
            }

            command.add("--merge-output-format");
            command.add(
                    StringUtils.hasText(format)
                            ? format.trim()
                            : "mp4"
            );
        }

        if (subtitles) {
            command.add("--write-sub");

            command.add("--sub-lang");
            command.add("en");

            command.add("--convert-subs");
            command.add("srt");
        }

        if (!playlist) {
            command.add("--no-playlist");
        }

        command.add(videoUrl);
        log.info("Executing yt-dlp command: {}", command);

        return command;
    }

    private void executeCommand(List<String> command) {
        ProcessBuilder processBuilder = new ProcessBuilder(command);

        processBuilder.redirectErrorStream(true);

        log.info("Starting yt-dlp download process");

        try {
            Process process = processBuilder.start();

            StringBuilder processOutput = new StringBuilder();

            try (BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream()))) {

                String line;

                while ((line = reader.readLine()) != null) {
                    log.info("yt-dlp: {}", line);
                    processOutput.append(line).append(System.lineSeparator());
                }
            }

            int exitCode = process.waitFor();

            if (exitCode != 0) {
                throw new YouTubeDownloadException("yt-dlp failed with exit code " + exitCode + ". Output: " + processOutput);
            }

        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();

            throw new YouTubeDownloadException("The download process was interrupted.", exception);

        } catch (IOException exception) {
            throw new YouTubeDownloadException("Unable to start the yt-dlp process.", exception);
        }
    }

    private List<Path> findDownloadedFiles(Path temporaryDirectory) {
        try (var files = Files.list(temporaryDirectory)) {
            return files.filter(Files::isRegularFile).sorted(Comparator.comparing(Path::toString)).toList();

        } catch (IOException exception) {
            throw new YouTubeDownloadException("Unable to read the downloaded files.", exception);
        }
    }

    private Path createZipFile(Path temporaryDirectory, List<Path> downloadedFiles) {

        Path zipFile = temporaryDirectory.resolve("youtube-download-" + UUID.randomUUID() + ".zip");

        try (OutputStream outputStream = Files.newOutputStream(zipFile); ZipOutputStream zipOutputStream = new ZipOutputStream(outputStream)) {
            for (Path file : downloadedFiles) {
                /*
                 * Do not include the ZIP file itself if this method is ever
                 * called after the ZIP has already been created.
                 */
                if (file.equals(zipFile)) {
                    continue;
                }

                ZipEntry zipEntry = new ZipEntry(file.getFileName().toString());

                zipOutputStream.putNextEntry(zipEntry);
                Files.copy(file, zipOutputStream);
                zipOutputStream.closeEntry();
            }

            return zipFile;

        } catch (IOException exception) {
            throw new YouTubeDownloadException("Unable to create the download ZIP file.", exception);
        }
    }

    private Path createTemporaryDirectory() {
        try {
            return Files.createTempDirectory("youtube-download-");
        } catch (IOException exception) {
            throw new YouTubeDownloadException("Unable to create a temporary download directory.", exception);
        }
    }

    private String resolveContentType(Path file) {
        try {
            String detectedContentType = Files.probeContentType(file);

            return detectedContentType != null ? detectedContentType : MediaType.APPLICATION_OCTET_STREAM_VALUE;

        } catch (IOException exception) {
            return MediaType.APPLICATION_OCTET_STREAM_VALUE;
        }
    }

    private void validateUrl(String videoUrl) {
        if (!StringUtils.hasText(videoUrl)) {
            throw new IllegalArgumentException("YouTube URL must not be empty.");
        }

        String normalizedUrl = videoUrl.toLowerCase();

        if (!normalizedUrl.startsWith("https://www.youtube.com/") && !normalizedUrl.startsWith("https://youtube.com/") && !normalizedUrl.startsWith("https://youtu.be/")) {

            throw new IllegalArgumentException("Please provide a valid YouTube URL.");
        }
    }

    private void deleteDirectory(Path directory) {
        if (directory == null || Files.notExists(directory)) {
            return;
        }

        try (var paths = Files.walk(directory)) {
            paths.sorted(Comparator.reverseOrder()).forEach(path -> {
                try {
                    Files.deleteIfExists(path);
                } catch (IOException exception) {
                    log.warn("Unable to delete temporary file: {}", path, exception);
                }
            });

        } catch (IOException exception) {
            log.warn("Unable to delete temporary directory: {}", directory, exception);
        }
    }
}