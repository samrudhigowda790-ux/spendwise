package com.spendwise.web.service;

import com.spendwise.web.dto.GoalRequest;
import com.spendwise.web.dto.GoalResponse;
import org.springframework.stereotype.Service;
import persistence.DatabaseConfig;
import persistence.PersistenceException;
import validation.InputValidator;
import validation.ValidationException;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.NoSuchElementException;
import java.util.UUID;

@Service
public class GoalService {

    private final Path goalsFile;

    public GoalService() {
        String envDir = System.getenv("SPENDWISE_DATA_DIR");
        Path dir;
        if (envDir != null && !envDir.trim().isEmpty()) {
            dir = Paths.get(envDir.trim());
        } else {
            Path parentSrc = Paths.get("..", "src");
            Path parentData = Paths.get("..", "data");
            dir = (Files.isDirectory(parentSrc) && (Files.isDirectory(parentData) || !Files.exists(Paths.get("data"))))
                    ? parentData.normalize()
                    : Paths.get(DatabaseConfig.DEFAULT_DATA_DIR);
        }
        this.goalsFile = dir.resolve("goals.csv");
        try {
            Files.createDirectories(dir);
        } catch (IOException e) {
            throw new PersistenceException("Failed to initialize goals storage directory.", e);
        }
    }

    public synchronized List<GoalResponse> listGoals() {
        return readAll();
    }

    public synchronized GoalResponse createGoal(GoalRequest req) {
        if (req == null) throw new ValidationException("Request body cannot be empty.");
        String name = InputValidator.validateRequiredText(req.getName(), "Goal Name");
        if (req.getTargetAmount() == null) throw new ValidationException("Target amount is required.");
        double target = InputValidator.validatePositiveAmount(req.getTargetAmount(), "Target amount");
        double current = (req.getCurrentAmount() == null) ? 0.0 : Math.max(0.0, Math.round(req.getCurrentAmount() * 100.0) / 100.0);
        LocalDate targetDate = InputValidator.parseDate(req.getTargetDate(), false);

        String id = "GOAL-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase(Locale.ROOT);
        GoalResponse created = new GoalResponse(id, name, target, current, targetDate.toString());
        List<GoalResponse> all = readAll();
        all.add(created);
        writeAll(all);
        return created;
    }

    public synchronized GoalResponse contribute(String id, double amount) {
        double validAmount = InputValidator.validatePositiveAmount(amount, "Contribution amount");
        List<GoalResponse> all = readAll();
        for (int i = 0; i < all.size(); i++) {
            GoalResponse g = all.get(i);
            if (g.getId().equalsIgnoreCase(id)) {
                GoalResponse updated = new GoalResponse(
                        g.getId(), g.getName(), g.getTargetAmount(),
                        g.getCurrentAmount() + validAmount, g.getTargetDate());
                all.set(i, updated);
                writeAll(all);
                return updated;
            }
        }
        throw new NoSuchElementException("Goal not found: " + id);
    }

    public synchronized void deleteGoal(String id) {
        List<GoalResponse> all = readAll();
        boolean removed = all.removeIf(g -> g.getId().equalsIgnoreCase(id));
        if (!removed) {
            throw new NoSuchElementException("Goal not found: " + id);
        }
        writeAll(all);
    }

    private List<GoalResponse> readAll() {
        List<GoalResponse> list = new ArrayList<>();
        if (!Files.exists(goalsFile)) return list;
        try (BufferedReader reader = Files.newBufferedReader(goalsFile, StandardCharsets.UTF_8)) {
            String line;
            boolean header = true;
            while ((line = reader.readLine()) != null) {
                if (header) { header = false; continue; }
                if (line.trim().isEmpty()) continue;
                String[] cols = line.split(",", -1);
                if (cols.length >= 5) {
                    list.add(new GoalResponse(
                            cols[0],
                            cols[1].replace("&#44;", ","),
                            Double.parseDouble(cols[2]),
                            Double.parseDouble(cols[3]),
                            cols[4]
                    ));
                }
            }
            return list;
        } catch (IOException | NumberFormatException e) {
            throw new PersistenceException("Failed to load goals.", e);
        }
    }

    private void writeAll(List<GoalResponse> list) {
        Path temp = goalsFile.resolveSibling("goals.csv.tmp");
        try (BufferedWriter writer = Files.newBufferedWriter(temp, StandardCharsets.UTF_8)) {
            writer.write("id,name,target_amount,current_amount,target_date");
            writer.newLine();
            for (GoalResponse g : list) {
                writer.write(String.join(",",
                        g.getId(),
                        g.getName().replace(",", "&#44;"),
                        String.valueOf(g.getTargetAmount()),
                        String.valueOf(g.getCurrentAmount()),
                        g.getTargetDate()
                ));
                writer.newLine();
            }
        } catch (IOException e) {
            throw new PersistenceException("Failed to save goals.", e);
        }
        try {
            Files.move(temp, goalsFile, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            throw new PersistenceException("Failed to finalize goals file.", e);
        }
    }
}
