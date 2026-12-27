package ru.f1xal.pinofire;

import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

 
                                                                        
                                                                                           
 
public final class CleanupLogger {

    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("yy-MM-dd");
    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("HH-mm-ss");

    private final PiNoFIRE plugin;          
    private BufferedWriter writer;
    private LocalDate currentDay;

    public CleanupLogger(PiNoFIRE plugin) { 
        this.plugin = plugin;
    }

    public void log(String mode, FireCleaner.Result result) {
        if (!plugin.getConfigManager().isLogToFile()) return;   

        String line = String.format("[%s] [%s] removed=%d skipped_netherrack=%d skipped_other=%d worlds=%d",
                LocalTime.now().format(TIME_FMT),
                mode,
                result.removed,
                result.skippedNetherrack,
                result.skippedOther,
                result.worldsProcessed);

        try {
            ensureWriter();
            if (writer != null) {
                writer.write(line);
                writer.newLine();
                writer.flush();
            }
        } catch (IOException e) {
            plugin.getLogger().warning("Не удалось записать в лог-файл: " + e.getMessage());
        }
    }

    private void ensureWriter() throws IOException {
        LocalDate today = LocalDate.now();
        if (writer != null && today.equals(currentDay)) return;

        close();
        Path dir = plugin.getDataFolder().toPath().resolve("logs");
        Files.createDirectories(dir);
        Path file = dir.resolve("logs-" + today.format(DATE_FMT) + ".txt");
        this.writer = Files.newBufferedWriter(file, StandardCharsets.UTF_8,
                StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        this.currentDay = today;
    }

    public void close() {
        if (writer != null) {
            try { writer.close(); } catch (IOException ignored) {}
            writer = null;
        }
    }
}