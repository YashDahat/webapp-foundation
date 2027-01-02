package io.github.yashdahat.foundation.core;

import org.springframework.web.multipart.MultipartFile;

/** Optionally supplied by the site: validates and stores an image. */
@ExtensionPoint
public interface ImageUploader {
    UploadedImage upload(MultipartFile file, String label);
}
