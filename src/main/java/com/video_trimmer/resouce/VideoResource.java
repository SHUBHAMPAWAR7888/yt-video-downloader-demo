package com.video_trimmer.resouce;

import com.video_trimmer.service.VideoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import jakarta.annotation.PostConstruct;
import jakarta.servlet.MultipartConfigElement;
import lombok.AllArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;

@RestController
@RequestMapping("/api/video")
@AllArgsConstructor
public class VideoResource {
    private final MultipartConfigElement multipartConfigElement;
    private final VideoService videoService;


    @PostConstruct
    public void logMultipartLimit() {
        System.out.println("Max file size: " + multipartConfigElement.getMaxFileSize());
        System.out.println("Max request size: " + multipartConfigElement.getMaxRequestSize());
    }

    @Operation(summary = "Upload video and split into multiple parts")
    @PostMapping(value = "/upload-and-split", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<Resource> uploadAndSplitVideo(@RequestParam("file") MultipartFile file,
            @Parameter(description = "Duration of each video part in seconds", example = "30", required = true)
            @RequestParam("partDurationSec") int partDurationSec) {
        try {
            if (file.isEmpty()) {
                return ResponseEntity.badRequest().build();
            }
            if (partDurationSec <= 0) {
                return ResponseEntity.badRequest().build();
            }
            Resource zipResource = videoService.splitVideoIntoParts(file, partDurationSec);
            return ResponseEntity.ok()
                    .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"split-videos.zip\"")
                    .contentType(MediaType.APPLICATION_OCTET_STREAM)
                    .contentLength(zipResource.contentLength())
                    .body(zipResource);
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    @PostMapping(value = "/upload-and-trim", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<Resource> uploadAndTrimVideo(@Parameter(description = "Video file to trim", required = true) @RequestParam("file") MultipartFile file, @Parameter(description = "Start time in minutes", example = "2", required = true) @RequestParam("startTimeInMinutes") int startTimeInMinutes, @Parameter(description = "End time in minutes", example = "5", required = true) @RequestParam("endTimeInMinutes") int endTimeInMinutes) {
        try {
            if (file.isEmpty()) {
                return ResponseEntity.badRequest().build();
            }
            if (startTimeInMinutes < 0 || endTimeInMinutes <= startTimeInMinutes) {
                return ResponseEntity.badRequest().build();
            }
            File tempFile = File.createTempFile("uploaded-", ".mp4");
            file.transferTo(tempFile);
            Resource resource = videoService.trimVideoBasedOnDuration(tempFile, startTimeInMinutes, endTimeInMinutes);
            return ResponseEntity.ok().contentType(MediaType.parseMediaType("video/mp4")).header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"trimmed-video.mp4\"").body(resource);
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }


}
