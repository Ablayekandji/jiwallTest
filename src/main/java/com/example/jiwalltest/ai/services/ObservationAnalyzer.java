package com.example.jiwalltest.ai.services;

import com.example.jiwalltest.ai.dtos.ObservationAnalysis;

public interface ObservationAnalyzer {

    ObservationAnalysis analyze(String rawText);
}
