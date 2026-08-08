package com.video_trimmer.serviceimpl;

import com.video_trimmer.config.FFmpegProperties;
import com.video_trimmer.service.VideoService;
import lombok.AllArgsConstructor;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.BufferedReader;
import java.io.File;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Comparator;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;


@Service
@AllArgsConstructor
public class VideoServiceImpl implements VideoService {


    private static final Path SPLIT_TEMP_DIRECTORY = Paths.get(System.getProperty("java.io.tmpdir"), "stream-video");
    private final FFmpegProperties fFmpegProperties;

   /* @Override
    public String splitVideoIntoParts(File videoFile, int partDurationSec) throws IOException, InterruptedException {
        String ffmpegPath =Paths.get(fFmpegProperties.getPath()).toString();
        String ffprobePath = Paths.get(fFmpegProperties.getProbePath()).toString();

        // Prepare output directory: Downloads/stream-video
        String userHome = System.getProperty("user.home");
        String outputDir = Paths.get(userHome, "Desktop", "stream-video").toString();
        Files.createDirectories(Paths.get(outputDir));

        // Get video duration using ffprobe (inside this method)
        ProcessBuilder probeBuilder = new ProcessBuilder(
                ffprobePath,
                "-v", "error",
                "-show_entries", "format=duration",
                "-of", "default=noprint_wrappers=1:nokey=1",
                videoFile.getAbsolutePath()
        );
        probeBuilder.redirectErrorStream(true);
        Process probeProcess = probeBuilder.start();

        String durationLine;
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(probeProcess.getInputStream()))) {
            durationLine = reader.readLine();
        }
        int exitCode = probeProcess.waitFor();
        if (exitCode != 0 || durationLine == null) {
            return "Failed to get video duration.";
        }
        int totalDurationSec = (int) Math.ceil(Double.parseDouble(durationLine));

        // Calculate number of parts
        int partCount = (int) Math.ceil((double) totalDurationSec / partDurationSec);

        for (int i = 0; i < partCount; i++) {
            int startSec = i * partDurationSec;
            String partName = String.format("part%02d.mp4", i + 1);
            String outputPath = Paths.get(outputDir, partName).toString();

            ProcessBuilder ffmpegBuilder = new ProcessBuilder(
                    ffmpegPath,
                    "-i", videoFile.getAbsolutePath(),
                    "-ss", String.valueOf(startSec),
                    "-t", String.valueOf(partDurationSec),
                    "-c", "copy",
                    outputPath
            );
            ffmpegBuilder.redirectErrorStream(true);
            Process ffmpegProcess = ffmpegBuilder.start();

            try (BufferedReader reader = new BufferedReader(new InputStreamReader(ffmpegProcess.getInputStream()))) {
                while (reader.readLine() != null) {
                    // Consume output to avoid blocking
                }
            }

            int ffmpegExitCode = ffmpegProcess.waitFor();
            if (ffmpegExitCode != 0) {
                System.err.println("FFmpeg failed for part: " + partName + " (exit code: " + ffmpegExitCode + ")");
                return "Failed to split video.";
            }
            System.out.println("Successfully created: " + partName);
        }

        return "Video uploaded and split successfully into Downloads/stream-video/";
    }
*/

    @Override
    public Resource splitVideoIntoParts(MultipartFile file, int partDurationSec) throws IOException, InterruptedException {
        String ffmpegPath = Paths.get(fFmpegProperties.getPath()).toString();
        String ffprobePath = Paths.get(fFmpegProperties.getProbePath()).toString();
        if (partDurationSec <= 0) {
            throw new IllegalArgumentException("Part duration must be greater than 0");
        }
        /*
         * Temporary folder for this request
         */
        Path outputDirectory = Files.createTempDirectory("stream-video-");
        /*
         * Get uploaded file extension
         */
        String originalFilename = file.getOriginalFilename();
        String extension = ".mp4";
        if (originalFilename != null && originalFilename.contains(".")) {
            extension = originalFilename.substring(originalFilename.lastIndexOf("."));
        }
        /*
         * Save uploaded video temporarily
         */
        Path uploadedFilePath = outputDirectory.resolve("original" + extension);
        file.transferTo(uploadedFilePath.toFile());
        /*
         * Get video duration
         */
        ProcessBuilder probeBuilder = new ProcessBuilder(ffprobePath, "-v", "error", "-show_entries", "format=duration", "-of", "default=noprint_wrappers=1:nokey=1", uploadedFilePath.toString());
        probeBuilder.redirectErrorStream(true);
        Process probeProcess = probeBuilder.start();
        String durationLine;
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(probeProcess.getInputStream()))) {
            durationLine = reader.readLine();
        }
        int probeExitCode = probeProcess.waitFor();
        if (probeExitCode != 0 || durationLine == null) {
            throw new RuntimeException("Failed to get video duration");
        }
        int totalDurationSec = (int) Math.ceil(Double.parseDouble(durationLine.trim()));
        int partCount = (int) Math.ceil((double) totalDurationSec / partDurationSec);
        /*
         * Split video
         */
        for (int i = 0; i < partCount; i++) {
            int startSec = i * partDurationSec;
            String partName = String.format("part%02d.mp4", i + 1);
            Path outputPath = outputDirectory.resolve(partName);
            ProcessBuilder ffmpegBuilder = new ProcessBuilder(ffmpegPath,
                    "-ss", String.valueOf(startSec),
                    "-i", uploadedFilePath.toString(),
                    "-t", String.valueOf(partDurationSec),
                    "-c", "copy",
                    "-avoid_negative_ts", "make_zero",
                    "-y",
                    outputPath.toString());
            ffmpegBuilder.redirectErrorStream(true);
            Process ffmpegProcess = ffmpegBuilder.start();
            try (BufferedReader reader = new BufferedReader(new InputStreamReader(ffmpegProcess.getInputStream()))) {
                while (reader.readLine() != null) {
                    // Consume FFmpeg output
                }
            }
            int ffmpegExitCode = ffmpegProcess.waitFor();
            if (ffmpegExitCode != 0) {
                throw new RuntimeException("Failed to create video part: " + partName);
            }
        }
        /*
         * Remove original uploaded video.
         * We only want split parts in ZIP.
         */
        Files.deleteIfExists(uploadedFilePath);
        /*
         * Create temporary ZIP
         */
        Path zipFile = Files.createTempFile("split-videos-", ".zip");
        /*
         * Add all split MP4 files into ZIP
         */
        try (ZipOutputStream zipOutputStream = new ZipOutputStream(Files.newOutputStream(zipFile));
             Stream<Path> files = Files.list(outputDirectory)) {
            files.filter(Files::isRegularFile).forEach(path -> {
                try {
                    ZipEntry zipEntry = new ZipEntry(path.getFileName().toString());
                    zipOutputStream.putNextEntry(zipEntry);
                    Files.copy(path, zipOutputStream);
                    zipOutputStream.closeEntry();
                } catch (IOException e) {
                    throw new UncheckedIOException(e);
                }
            });
        }
        /*
         * Delete individual split videos
         * because ZIP is ready now.
         */
        try (Stream<Path> paths = Files.walk(outputDirectory)) {
            paths.sorted(Comparator.reverseOrder()).forEach(path -> {
                try {
                    Files.deleteIfExists(path);
                } catch (IOException e) {
                    System.err.println("Failed to delete: " + path);
                }
            });
        }
        /*
         * Return ZIP as Resource
         */
        return new FileSystemResource(zipFile);
    }
    @Override
    public Resource trimVideoBasedOnDuration(File videoFile, int startTimeInMinutes, int endTimeInMinutes) throws IOException, InterruptedException {
        String ffmpegPath = Paths.get(fFmpegProperties.getPath()).toString();
        // Convert minutes to seconds
        int startTimeSec = startTimeInMinutes * 60;
        int endTimeSec = endTimeInMinutes * 60;
        int durationSec = endTimeSec - startTimeSec;
        if (durationSec <= 0) {
            throw new IllegalArgumentException("End time must be greater than start time");
        }
        /*
         * Create temporary output file.
         *
         * This will be created in system temp directory,
         * not Desktop.
         */
        Path outputPath = Files.createTempFile("trimmed-video-", ".mp4");

        ProcessBuilder ffmpegBuilder = new ProcessBuilder(ffmpegPath, "-ss", String.valueOf(startTimeSec), "-i", videoFile.getAbsolutePath(), "-t", String.valueOf(durationSec), "-c", "copy", "-y", outputPath.toString());
        ffmpegBuilder.redirectErrorStream(true);
        Process process = ffmpegBuilder.start();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream()))) {
            while (reader.readLine() != null) {
                // Consume FFmpeg output
            }
        }
        int exitCode = process.waitFor();
        if (exitCode != 0) {
            Files.deleteIfExists(outputPath);
            throw new RuntimeException("Failed to trim video. FFmpeg exited with code: " + exitCode);
        }
        /*
         * Uploaded temp file is no longer required
         */
        Files.deleteIfExists(videoFile.toPath());
        return new FileSystemResource(outputPath);
    }

}
