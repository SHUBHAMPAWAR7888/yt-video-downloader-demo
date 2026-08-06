package com.video_trimmer.exceptionhandeler;

public class YouTubeDownloadException extends RuntimeException {

    public YouTubeDownloadException(String message) {
        super(message);
    }

    public YouTubeDownloadException(
            String message,
            Throwable cause) {
        super(message, cause);
    }
}
