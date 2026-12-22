package com.roviacuna.springairag.service;

import org.springframework.stereotype.Service;

@Service
public interface RagService {
    String ask(String question);
}
