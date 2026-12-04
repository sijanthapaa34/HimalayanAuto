package com.HimalayanAuto.CFMoto.serviceImpl;

import com.HimalayanAuto.CFMoto.exception.BusinessException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Slf4j
@Service
public class LocalImageStorageService {

    private static final long MAX_FILE_SIZE = 5L * 1024 * 1024;
    private static final int MAX_FILES_PER_REQUEST = 8;

    private final Path uploadDirectory;

    public LocalImageStorageService(
            @Value("${app.uploads.directory:uploads}") String uploadDirectory) {
        this.uploadDirectory = Path.of(uploadDirectory).toAbsolutePath().normalize();
    }

    public Path getUploadDirectory() {
        return uploadDirectory;
    }

    public List<String> store(List<MultipartFile> files) {
        if (files == null || files.isEmpty()) {
            throw new BusinessException("UPLOAD_REQUIRED", "Choose at least one image to upload");
        }
        if (files.size() > MAX_FILES_PER_REQUEST) {
            throw new BusinessException("TOO_MANY_IMAGES", "Upload no more than 8 images at a time");
        }

        List<Path> storedFiles = new ArrayList<>();
        try {
            Files.createDirectories(uploadDirectory);
            List<String> names = new ArrayList<>(files.size());
            for (MultipartFile file : files) {
                names.add(storeOne(file, storedFiles));
            }
            return names;
        } catch (IOException e) {
            deleteStoredFiles(storedFiles);
            throw new IllegalStateException("Unable to store uploaded image", e);
        } catch (RuntimeException e) {
            deleteStoredFiles(storedFiles);
            throw e;
        }
    }

    private String storeOne(MultipartFile file, List<Path> storedFiles) throws IOException {
        if (file == null || file.isEmpty()) {
            throw new BusinessException("EMPTY_IMAGE", "Uploaded image is empty");
        }
        if (file.getSize() > MAX_FILE_SIZE) {
            throw new BusinessException("IMAGE_TOO_LARGE", "Each image must be 5 MB or smaller");
        }

        Path temporaryFile = null;
        try (InputStream input = file.getInputStream()) {
            byte[] signature = input.readNBytes(12);
            String extension = imageExtension(signature);
            if (extension == null) {
                throw new BusinessException("INVALID_IMAGE", "Upload a PNG, JPEG, GIF, or WebP image");
            }

            temporaryFile = Files.createTempFile(uploadDirectory, ".image-", ".tmp");
            try (OutputStream output = Files.newOutputStream(temporaryFile)) {
                output.write(signature);
                input.transferTo(output);
            }

            String name = UUID.randomUUID() + extension;
            Path destination = uploadDirectory.resolve(name);
            Files.move(temporaryFile, destination);
            storedFiles.add(destination);
            temporaryFile = null;
            return name;
        } finally {
            if (temporaryFile != null) {
                Files.deleteIfExists(temporaryFile);
            }
        }
    }

    private String imageExtension(byte[] signature) {
        if (signature.length >= 8
                && signature[0] == (byte) 0x89
                && signature[1] == 0x50
                && signature[2] == 0x4e
                && signature[3] == 0x47
                && signature[4] == 0x0d
                && signature[5] == 0x0a
                && signature[6] == 0x1a
                && signature[7] == 0x0a) {
            return ".png";
        }
        if (signature.length >= 3
                && signature[0] == (byte) 0xff
                && signature[1] == (byte) 0xd8
                && signature[2] == (byte) 0xff) {
            return ".jpg";
        }
        if (signature.length >= 6
                && signature[0] == 'G'
                && signature[1] == 'I'
                && signature[2] == 'F'
                && signature[3] == '8'
                && (signature[4] == '7' || signature[4] == '9')
                && signature[5] == 'a') {
            return ".gif";
        }
        if (signature.length >= 12
                && signature[0] == 'R'
                && signature[1] == 'I'
                && signature[2] == 'F'
                && signature[3] == 'F'
                && signature[8] == 'W'
                && signature[9] == 'E'
                && signature[10] == 'B'
                && signature[11] == 'P') {
            return ".webp";
        }
        return null;
    }

    private void deleteStoredFiles(List<Path> storedFiles) {
        for (Path storedFile : storedFiles) {
            try {
                Files.deleteIfExists(storedFile);
            } catch (IOException e) {
                log.warn("Could not remove partially stored image {}", storedFile, e);
            }
        }
    }
}
