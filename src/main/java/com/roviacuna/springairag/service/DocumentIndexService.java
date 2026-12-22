package com.roviacuna.springairag.service;

import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;

@Service
public interface DocumentIndexService {

    void indexDocument(MultipartFile file) throws IOException;

}