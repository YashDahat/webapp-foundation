package io.github.yashdahat.foundation.core;

/** A stored image. {@code url} can be used directly in an img tag or saved on a record. */
public record UploadedImage(Long id, String url, String filename, String contentType, Long sizeBytes) {
}
