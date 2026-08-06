package com.video_trimmer.service;

import com.video_trimmer.dto.DownloadResult;

public interface YouTubeService {
    DownloadResult downloadVideo(String url, boolean audioOnly, String format, boolean subtitles, boolean playlist, Integer quality);
}
