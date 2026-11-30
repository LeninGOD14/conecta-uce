package com.conectauce.clasificados.storage;

import org.springframework.core.io.Resource;
import org.springframework.web.multipart.MultipartFile;

public interface ClassifiedImageStorage {

    StoredImage store(MultipartFile file);

    Resource loadAsResource(String storageKey);

    void deleteQuietly(String storageKey);
}
