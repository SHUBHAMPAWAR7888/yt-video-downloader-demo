# Video Downloader & Trimmer API

A Spring Boot application for downloading and processing videos using **yt-dlp**, **FFmpeg**, and **FFprobe**.

The application currently supports:

- YouTube video downloading
- Audio-only downloading
- Video quality/format selection
- Video trimming based on start and end time
- Splitting an uploaded video into multiple parts
- Returning trimmed videos directly to the client
- Returning split video parts as a ZIP file
- Temporary server-side processing instead of permanently storing generated videos

---

# 1. Technology Stack

The project uses:

- Java 17+
- Spring Boot
- Gradle
- Spring Web
- Swagger / OpenAPI
- FFmpeg
- FFprobe
- yt-dlp
- Deno
- Lombok

---

# 2. Package Name

The original package name:

```text
com.video-trimmer
```

is not a valid Java package name because Java package names cannot contain `-`.

Therefore, the project uses:

```text
com.video_trimmer
```

---

# 3. Prerequisites

Before running the application, install:

- Windows 10 or Windows 11
- Java 17 or later
- Gradle or Gradle Wrapper
- FFmpeg
- FFprobe
- yt-dlp
- Deno
- Internet connection for YouTube downloads

Check Java:

```powershell
java -version
```

---

# 4. Install FFmpeg

FFmpeg is used for:

- Video trimming
- Video splitting
- Audio/video processing
- Merging streams downloaded by yt-dlp

## Download

Download a Windows FFmpeg build from:

https://www.gyan.dev/ffmpeg/builds/

Download either:

```text
ffmpeg-git-full.7z
```

or:

```text
ffmpeg-release-full.7z
```

## Extract

Extract the archive and move the FFmpeg directory to:

```text
C:\ffmpeg
```

The executables should be available at:

```text
C:\ffmpeg\bin\ffmpeg.exe
C:\ffmpeg\bin\ffprobe.exe
```

## Verify FFmpeg

Open PowerShell:

```powershell
C:\ffmpeg\bin\ffmpeg.exe -version
```

Verify FFprobe:

```powershell
C:\ffmpeg\bin\ffprobe.exe -version
```

Both commands should print version information.

---

# 5. Install yt-dlp

yt-dlp is used for downloading videos from YouTube and other supported websites.

Download the latest Windows executable from:

https://github.com/yt-dlp/yt-dlp/releases/latest

Download:

```text
yt-dlp.exe
```

Create:

```text
D:\video-tools
```

and move the executable to:

```text
D:\video-tools\yt-dlp.exe
```

Verify:

```powershell
D:\video-tools\yt-dlp.exe --version
```

---

# 6. Update yt-dlp

YouTube frequently changes its video delivery mechanisms. Keeping yt-dlp updated is important.

Update to the stable version:

```powershell
D:\video-tools\yt-dlp.exe --update-to stable
```

If YouTube extraction stops working, try the latest nightly version:

```powershell
D:\video-tools\yt-dlp.exe --update-to nightly
```

Verify:

```powershell
D:\video-tools\yt-dlp.exe --version
```

---

# 7. Install Deno

Deno can be used by newer yt-dlp versions as a JavaScript runtime for YouTube challenge solving.

## Option 1 — Winget

Open PowerShell:

```powershell
winget install DenoLand.Deno
```

Restart PowerShell.

Verify:

```powershell
deno --version
```

Find the installed executable:

```powershell
where deno
```

## Option 2 — Portable Installation

Download the latest Windows release from:

https://github.com/denoland/deno/releases/latest

Download:

```text
deno-x86_64-pc-windows-msvc.zip
```

Extract:

```text
deno.exe
```

and place it in:

```text
D:\video-tools\deno.exe
```

Verify:

```powershell
D:\video-tools\deno.exe --version
```

---

# 8. Verify Required Tools

Before starting the Spring Boot application, verify all required external tools.

FFmpeg:

```powershell
C:\ffmpeg\bin\ffmpeg.exe -version
```

FFprobe:

```powershell
C:\ffmpeg\bin\ffprobe.exe -version
```

yt-dlp:

```powershell
D:\video-tools\yt-dlp.exe --version
```

Deno:

```powershell
D:\video-tools\deno.exe --version
```

All commands should execute without errors.

---

# 9. Application Configuration

Configure the external executable paths in:

```text
src/main/resources/application.yml
```

Example:

```yaml
ffmpeg:
  path: "C:/ffmpeg/bin/ffmpeg.exe"
  probePath: "C:/ffmpeg/bin/ffprobe.exe"
  ytDlpPath: "D:/video-tools/yt-dlp.exe"
  denoPath: "D:/video-tools/deno.exe"
```

Use forward slashes `/` in Windows paths.

Do not use:

```text
C:\ffmpeg\bin\ffmpeg.exe
```

Prefer:

```text
C:/ffmpeg/bin/ffmpeg.exe
```

---

# 10. Run the Application

## IntelliJ IDEA

1. Open the project.
2. Wait for Gradle dependencies to finish loading.
3. Locate the main Spring Boot application class.
4. Run the application.

## Gradle Wrapper

Windows:

```powershell
.\gradlew bootRun
```

or:

```powershell
gradlew bootRun
```

## Build Application

```powershell
.\gradlew clean build
```

Skip tests if required:

```powershell
.\gradlew clean build -x test
```

The generated JAR will be available under:

```text
build/libs/
```

---

# 11. Swagger UI

After starting the application, open Swagger UI in the browser.

Typical URL:

```text
http://localhost:8080/swagger-ui/index.html
```

Swagger can be used to upload videos, provide parameters, test trimming/splitting, and download API responses.

---

# 12. YouTube Download API

The YouTube download API downloads media using yt-dlp.

Example:

```http
POST /api/youtube/download
```

Example parameters:

```text
url=https://youtu.be/<video-id>
audioOnly=false
format=mp4
quality=1080
subtitles=false
playlist=false
```

The backend uses yt-dlp and FFmpeg to process the requested media.

The generated media is returned to the client instead of requiring the user to access the server filesystem.

---

# 13. Video Trim API

The trim API accepts an uploaded video and trims it based on the provided start and end times.

Example:

```http
POST /upload-and-trim
```

Multipart parameters:

```text
file = video.mp4
startTimeInMinutes = 2
endTimeInMinutes = 5
```

For this example, the resulting video contains approximately:

```text
02:00 → 05:00
```

The backend internally converts the values to seconds:

```text
start = 2 × 60 = 120 seconds
end   = 5 × 60 = 300 seconds

duration = 300 - 120
         = 180 seconds
```

FFmpeg performs the trimming.

The trimmed video is returned to the client as:

```text
trimmed-video.mp4
```

The generated output should not be permanently stored on the server.

---

# 14. Video Split API

The split API accepts an uploaded video and splits it into multiple video files based on the requested duration.

Example:

```http
POST /upload-and-split
```

Multipart parameters:

```text
file = video.mp4
partDurationSec = 30
```

For a 2-minute video:

```text
Total duration = 120 seconds
Part duration  = 30 seconds
```

The application generates:

```text
part01.mp4
part02.mp4
part03.mp4
part04.mp4
```

---

# 15. Split Video ZIP Download

Previously, split videos were stored permanently under a server-side directory such as:

```text
Desktop/stream-video/
```

This approach was removed because after deployment the server filesystem belongs to the server/container, not the client.

The updated implementation uses temporary storage.

Processing flow:

```text
Client uploads video
        |
        v
Spring Boot receives MultipartFile
        |
        v
Temporary working directory created
        |
        v
FFprobe detects video duration
        |
        v
FFmpeg creates video parts
        |
        v
part01.mp4
part02.mp4
part03.mp4
...
        |
        v
ZIP file created
        |
        v
split-videos.zip
        |
        v
HTTP response
        |
        v
Client downloads ZIP
```

The ZIP contains:

```text
split-videos.zip
|
+-- part01.mp4
+-- part02.mp4
+-- part03.mp4
+-- part04.mp4
```

This allows all generated videos to be downloaded in a single HTTP response.

---

# 16. Why ZIP Is Used for Split Videos

A normal HTTP response returns one response body.

Returning multiple independent `.mp4` files in a single standard download response is therefore inconvenient.

Instead of requiring the frontend to make multiple download requests, the application packages the generated files into:

```text
split-videos.zip
```

Advantages:

- One HTTP request
- One client download
- All split videos stay together
- No multiple-download browser restrictions
- Easier Angular integration
- Easier deployment
- No permanent output directory required

---

# 17. Temporary File Handling

Uploaded and generated files should be treated as temporary processing files.

Do not permanently store generated videos under:

```text
Desktop/stream-video
```

or:

```text
Downloads/stream-video
```

on the backend server.

After deployment, paths such as:

```java
System.getProperty("user.home")
```

refer to the server/container user, not the browser user's computer.

The recommended architecture is:

```text
Client
  |
  | upload
  v
Backend
  |
  +-- temporary uploaded video
  |
  +-- temporary generated videos
  |
  +-- temporary ZIP
  |
  v
HTTP response
  |
  v
Client Downloads
```

Temporary files should be deleted after they are no longer needed.

---

# 18. Client-Side Downloads

The backend cannot directly save a file into a specific directory on the client's machine, such as:

```text
C:/Users/user/Downloads/
```

The backend sends the file through HTTP.

For example:

```http
Content-Disposition: attachment; filename="split-videos.zip"
```

The browser determines the final client-side download location.

Normally this will be the user's configured Downloads directory.

---

# 19. Important HTTP Response Types

## Single Trimmed Video

Recommended response:

```text
Content-Type: video/mp4
Content-Disposition: attachment; filename="trimmed-video.mp4"
```

## Split Videos

Recommended response:

```text
Content-Type: application/octet-stream
Content-Disposition: attachment; filename="split-videos.zip"
```

The ZIP can be returned using Spring's:

```java
Resource
```

or:

```java
FileSystemResource
```

---

# 20. FFmpeg Split Command

The application uses the equivalent of:

```bash
ffmpeg \
-ss <start-seconds> \
-i input.mp4 \
-t <duration-seconds> \
-c copy \
-avoid_negative_ts make_zero \
-y \
part01.mp4
```

`-ss` specifies the start position.

`-t` specifies the duration.

`-c copy` copies the existing audio/video streams without re-encoding.

`-y` automatically overwrites an existing output file.

---

# 21. FFprobe

FFprobe is used to determine the total duration of an uploaded video.

Equivalent command:

```bash
ffprobe \
-v error \
-show_entries format=duration \
-of default=noprint_wrappers=1:nokey=1 \
video.mp4
```

Example output:

```text
125.450000
```

The backend rounds this value up when calculating the number of video parts.

---

# 22. API Processing Architecture

The current architecture is:

```text
                    Client / Angular
                           |
            +--------------+--------------+
            |                             |
            v                             v
     YouTube Download               Video Upload
            |                             |
            v                             v
         yt-dlp                       Spring Boot
            |                             |
            v                    +--------+--------+
         FFmpeg                  |                 |
            |                    v                 v
            |                  Trim              Split
            |                    |                 |
            |                  FFmpeg            FFprobe
            |                    |                 |
            |                    |                 v
            |                    |               FFmpeg
            |                    |                 |
            v                    v                 v
       Media Response       trimmed.mp4      part01.mp4
                                             part02.mp4
                                             part03.mp4
                                                  |
                                                  v
                                            ZIP creation
                                                  |
                                                  v
                                         split-videos.zip
                                                  |
                         +------------------------+
                         |
                         v
                       Client
```

---

# 23. Troubleshooting

## FFmpeg Not Found

Verify:

```powershell
C:\ffmpeg\bin\ffmpeg.exe -version
```

Check:

```yaml
ffmpeg:
  path: "C:/ffmpeg/bin/ffmpeg.exe"
```

---

## FFprobe Not Found

Verify:

```powershell
C:\ffmpeg\bin\ffprobe.exe -version
```

Check:

```yaml
ffmpeg:
  probePath: "C:/ffmpeg/bin/ffprobe.exe"
```

---

## yt-dlp Not Found

Verify:

```powershell
D:\video-tools\yt-dlp.exe --version
```

Check:

```yaml
ffmpeg:
  ytDlpPath: "D:/video-tools/yt-dlp.exe"
```

---

## Deno Not Found

Verify:

```powershell
deno --version
```

or:

```powershell
D:\video-tools\deno.exe --version
```

Check the configured `denoPath`.

---

## YouTube Download Fails

First update yt-dlp:

```powershell
D:\video-tools\yt-dlp.exe --update-to stable
```

If the issue remains:

```powershell
D:\video-tools\yt-dlp.exe --update-to nightly
```

Restart the Spring Boot application after updating.

---

## FFmpeg Split Fails

Check that both commands work:

```powershell
C:\ffmpeg\bin\ffmpeg.exe -version
```

```powershell
C:\ffmpeg\bin\ffprobe.exe -version
```

Also verify:

```text
partDurationSec > 0
```

---

## Invalid Trim Range

The end time must be greater than the start time.

Invalid:

```text
startTimeInMinutes = 5
endTimeInMinutes   = 2
```

Valid:

```text
startTimeInMinutes = 2
endTimeInMinutes   = 5
```

---

## HttpMessageNotWritableException for StreamingResponseBody

If an error similar to this occurs:

```text
HttpMessageNotWritableException:
No converter for VideoServiceImpl$$Lambda
with preset Content-Type 'application/octet-stream'
```

Spring is attempting to serialize a lambda instead of writing the expected binary response.

For the current ZIP implementation, use:

```java
Resource
```

with:

```java
FileSystemResource
```

and return it through:

```java
ResponseEntity<Resource>
```

Example response headers:

```java
.header(
    HttpHeaders.CONTENT_DISPOSITION,
    "attachment; filename=\"split-videos.zip\""
)
.contentType(MediaType.APPLICATION_OCTET_STREAM)
```

---

# 24. Production / Deployment Notes

Do not rely on Windows-specific paths when deploying the application.

Local configuration:

```yaml
ffmpeg:
  path: "C:/ffmpeg/bin/ffmpeg.exe"
```

will not work inside a Linux Docker container.

For production, FFmpeg, FFprobe, and yt-dlp should be installed inside the Docker image.

The application configuration should then use commands such as:

```yaml
ffmpeg:
  path: "ffmpeg"
  probePath: "ffprobe"
  ytDlpPath: "yt-dlp"
```

A future Docker deployment can therefore contain:

```text
Docker Container
|
+-- Java
+-- Spring Boot
+-- FFmpeg
+-- FFprobe
+-- yt-dlp
+-- Deno
```

This makes the application portable across platforms such as Railway, AWS, Render, or other container hosting services.

---

# 25. Security and Resource Considerations

Video processing can consume significant:

- CPU
- Memory
- Disk space
- Network bandwidth

Before exposing the API publicly, consider adding:

- Maximum upload file size
- Maximum video duration
- Maximum split count
- Request timeout
- Authentication
- Rate limiting
- Temporary-file cleanup
- Concurrent processing limits
- Validation of uploaded file types

Do not trust the uploaded filename or file extension alone when validating uploaded content.

---

# 26. Recommended Project Flow

For local development:

```text
Install Java
     |
Install FFmpeg + FFprobe
     |
Install yt-dlp
     |
Install Deno
     |
Configure application.yml
     |
Run Gradle
     |
Open Swagger
     |
Test YouTube download
     |
Test video trim
     |
Test video split
     |
Download generated output
```

---

# 27. Reference Documentation

- Gradle Documentation  
  https://docs.gradle.org

- Spring Boot Gradle Plugin  
  https://docs.spring.io/spring-boot/3.4.5/gradle-plugin

- Spring Web  
  https://docs.spring.io/spring-boot/3.4.5/reference/web/servlet.html

- Spring Boot OCI Images  
  https://docs.spring.io/spring-boot/3.4.5/gradle-plugin/packaging-oci-image.html

- FFmpeg Documentation  
  https://ffmpeg.org/documentation.html

- yt-dlp  
  https://github.com/yt-dlp/yt-dlp

- Deno  
  https://deno.com/

---

# 28. Current Features

| Feature | Status |
|---|---|
| YouTube video download | Supported |
| Audio-only download | Supported |
| Video format selection | Supported |
| Video quality selection | Supported |
| Subtitle option | Supported |
| FFmpeg integration | Supported |
| FFprobe integration | Supported |
| Deno integration | Supported |
| Upload video | Supported |
| Trim uploaded video | Supported |
| Return trimmed video to client | Supported |
| Split video by duration | Supported |
| ZIP split videos | Supported |
| Return ZIP to client | Supported |
| Temporary processing | Supported |
| Docker deployment | Planned |
| Angular client integration | In progress |

---

# 29. Important Note

This application should be used only to download or process media that you own or have permission to use.

When downloading content from third-party platforms, ensure that your usage complies with the platform's terms and applicable copyright laws.