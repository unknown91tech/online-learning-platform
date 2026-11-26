package com.elearning.model;

import com.elearning.exception.ValidationException;
import jakarta.persistence.Column;
import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;

import java.net.URI;
import java.net.URISyntaxException;

/** A lesson the student watches. We store a link (e.g. YouTube or an .mp4), not the video file. */
@Entity
@DiscriminatorValue("VIDEO")
public class VideoLesson extends Lesson {

    @Column(name = "video_url", columnDefinition = "TEXT")
    private String videoUrl;

    protected VideoLesson() {
    }

    public VideoLesson(String title, int durationMin, String videoUrl) {
        super(title, durationMin);
        this.videoUrl = videoUrl == null ? null : videoUrl.trim();
    }

    @Override
    public LessonType getType() {
        return LessonType.VIDEO;
    }

    @Override
    public String getMainContent() {
        return videoUrl;
    }

    @Override
    public void validateContent() {
        if (videoUrl == null || videoUrl.isBlank()) {
            throw new ValidationException("A video lesson needs a video URL");
        }
        try {
            URI uri = new URI(videoUrl);
            String scheme = uri.getScheme();
            if (uri.getHost() == null || scheme == null
                    || !(scheme.equalsIgnoreCase("http") || scheme.equalsIgnoreCase("https"))) {
                throw new ValidationException("Video URL must start with http:// or https://");
            }
        } catch (URISyntaxException e) {
            throw new ValidationException("Video URL is not a valid link: " + videoUrl);
        }
    }

    @Override
    public void changeContent(String newContent) {
        this.videoUrl = newContent == null ? null : newContent.trim();
        validateContent();
    }

    public String getVideoUrl() {
        return videoUrl;
    }
}
