package com.direkt_company.app.chronjobs;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.nio.file.Paths;
import java.text.ParseException;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import java.text.SimpleDateFormat;
import java.time.Duration;
import java.util.Date;

public abstract class Chronjob implements Runnable {
    private static final Logger log = LoggerFactory.getLogger(Chronjob.class);

    abstract String getLastTimeFilename();
    abstract long getTimePeriod();
    abstract Duration getSleepTime();
    abstract void doWork(); 

    protected boolean checkTimeToRun() throws IOException
    {
        String path = Paths.get("..", "scripts", getLastTimeFilename()).toString();
        SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd-HH-mm");
        Date lastSaved;
        Date now = new Date();
        boolean fileExists = new File(path).exists();
        if(fileExists)
        {
            try(BufferedReader br = new BufferedReader(new FileReader(path))) {
                StringBuilder sb = new StringBuilder();
                String line = br.readLine();

                while (line != null) {
                    sb.append(line);
                    sb.append(System.lineSeparator());
                    line = br.readLine();
                }
                lastSaved = dateFormat.parse(sb.toString());
            } catch (ParseException e) {
                log.error("Failed to parse timestamp file, skipping run", e);
                return false;
            }
        }else{
            try {
                FileWriter fileWriter = new FileWriter(path);
                fileWriter.write(dateFormat.format(now));
                fileWriter.close();
            } catch (IOException e) {
                log.error("Failed to write timestamp file: {}", e.getMessage());
            }
            return true;
        }
        if(now.getTime() - lastSaved.getTime() > getTimePeriod())
        {
            try {
                FileWriter fileWriter = new FileWriter(path);
                fileWriter.write(dateFormat.format(now));
                fileWriter.close();
            } catch (IOException e) {
                log.error("Failed to write timestamp file: {}", e.getMessage());
            }
            return true;
        }
        return false;
    }

    @Override
    public void run() {
        while (true) {
            try {
                if(checkTimeToRun())
                {
                    doWork();
                }
                Thread.sleep(getSleepTime().toMillis());
            } catch (Exception e) {
                log.error("Chronjob run failed", e);
            }
        }
    }
}
