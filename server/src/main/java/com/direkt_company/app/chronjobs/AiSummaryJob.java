package com.direkt_company.app.chronjobs;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.file.Paths;
import java.time.Duration;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import io.github.cdimascio.dotenv.Dotenv;

public class AiSummaryJob extends Chronjob {
    private static final Logger log = LoggerFactory.getLogger(AiSummaryJob.class);

    private static final Duration INTERVAL = Duration.ofHours(1);

    static Dotenv dotenv = Dotenv.configure().directory(Paths.get("..", ".env").toString()).load();

    private static final String PARLIAMENT = dotenv.get("PARLIAMENT");

    @Override
    String getLastTimeFilename() {
        return "lastTimePromptEngineered.txt";
    }

    @Override
    long getTimePeriod() {
        return 1000 * 60 * 60;
    }

    @Override
    Duration getSleepTime() {
        return INTERVAL;
    }

    @Override
    void doWork() {
        log.info("Starting AI summary job");
        try {
            String pythonCommand = dotenv.get("PYTHON_CMD");
            
            ProcessBuilder processBuilder = new ProcessBuilder(pythonCommand, "-u", "-m", "projects." + PARLIAMENT + ".prompt_engineering");
            processBuilder.redirectErrorStream(true);
            Process process = processBuilder.start();
            // Capture the output from the process
            BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream()));
            String line;
            while ((line = reader.readLine()) != null) {
                log.info("[python] {}", line);
            }
            int exitCode = process.waitFor();
            if (exitCode == 0) log.info("AI summary job finished");
            else log.warn("AI summary job finished with exit code: {}", exitCode);
        } catch (Exception e) {
            log.error("AI summary job failed", e);
        }
    }
}

