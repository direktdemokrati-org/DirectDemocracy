package com.direkt_company.app.chronjobs;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.file.Paths;
import java.time.Duration;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import io.github.cdimascio.dotenv.Dotenv;

public class DownloadJob extends Chronjob {
    private static final Logger log = LoggerFactory.getLogger(DownloadJob.class);

    private static final Dotenv dotenv = Dotenv.configure().directory(Paths.get("..", ".env").toString()).load();

    private static final String PARLIAMENT;
    private static final Duration INTERVAL;
    private static final long TIME_PERIOD;

    static {
        PARLIAMENT = dotenv.get("PARLIAMENT");
        switch (PARLIAMENT) {
            case "eu"       -> { INTERVAL = Duration.ofMinutes(10); TIME_PERIOD = 1000L * 60 * 20; }
            case "riksdagen",
                 "sweden"   -> { INTERVAL = Duration.ofHours(1);   TIME_PERIOD = 1000L * 60 * 30; }
            default         -> throw new IllegalStateException("Unknown PARLIAMENT value: " + PARLIAMENT);
        }
    }

    @Override
    String getLastTimeFilename() {
        return "lastTimeSaved.txt";
    }

    @Override
    long getTimePeriod() {
        return TIME_PERIOD;
    }

    @Override
    Duration getSleepTime() {
        return INTERVAL;
    }

    @Override
    void doWork() {
        log.info("Starting download job");

        try {
            String pythonCommand = dotenv.get("PYTHON_CMD");
            String module = "projects." + PARLIAMENT + ".get_chronjob";

            ProcessBuilder processBuilder = new ProcessBuilder(pythonCommand, "-u", "-m", module);
            processBuilder.redirectErrorStream(true);

            Process process = processBuilder.start();

            BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream()));
            String line;
            while ((line = reader.readLine()) != null) {
                log.info("[python] {}", line);
            }

            int exitCode = process.waitFor();
            if (exitCode == 0) log.info("Download job finished successfully");
            else log.warn("Download job finished with non-zero exit code: {}", exitCode);

        } catch (Exception e) {
            log.error("Download job failed", e);
        }
    }
}
