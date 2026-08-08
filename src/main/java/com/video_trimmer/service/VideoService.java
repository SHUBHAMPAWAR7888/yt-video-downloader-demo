package com.video_trimmer.service;

import org.springframework.core.io.Resource;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;


public interface VideoService {

    Resource splitVideoIntoParts(MultipartFile file, int partDurationSec) throws IOException, InterruptedException;

    Resource trimVideoBasedOnDuration(File uploadedFile, int startTimeInMinutes, int endTimeInMinutes) throws IOException, InterruptedException;
}
