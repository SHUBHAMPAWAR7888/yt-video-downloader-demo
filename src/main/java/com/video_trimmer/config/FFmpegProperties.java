package com.video_trimmer.config;


import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Configuration
@Getter
@Setter
@ConfigurationProperties(prefix = "ffmpeg")
public class FFmpegProperties {

    private String path;
    private String inputDir;
    private String outputDir;
    private String probePath;
    private String ytDlpPath;
    private String denoPath;;
}
