package barbershop;

import barbershop.model.Client;
import barbershop.model.OpeningHours;
import barbershop.model.Role;
import barbershop.model.Treatment;
import barbershop.service.AuthService;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

// Reads the text files in the data folder. Each line is one record, split by commas
final class TextFiles {

    private static final Path FOLDER = Path.of("data");

    private TextFiles() { }

    static OpeningHours openingHours() {
        Map<DayOfWeek, OpeningHours.Hours> week = new HashMap<>();
        read("opening_hours.txt", 3, parts -> {
            LocalTime opens = LocalTime.parse(parts[1]);
            LocalTime closes = LocalTime.parse(parts[2]);
            if (!opens.isBefore(closes)) {
                throw new IllegalArgumentException("opening time must be before closing time");
            }
            week.put(DayOfWeek.valueOf(parts[0].toUpperCase()), new OpeningHours.Hours(opens, closes));
        });
        return new OpeningHours(week);
    }

    static List<Treatment> treatments() {
        List<Treatment> treatments = new ArrayList<>();
        read("treatments.txt", 3, parts -> {
            int pence = new BigDecimal(parts[2]).movePointRight(2).intValueExact();
            treatments.add(new Treatment(0, parts[0], Integer.parseInt(parts[1]), pence));
        });
        return treatments;
    }

    static List<Client> clients() {
        List<Client> clients = new ArrayList<>();
        read("clients.txt", 3, parts -> clients.add(new Client(0, parts[0], parts[1], parts[2])));
        return clients;
    }

    static void createStaff(AuthService auth) {
        read("staff.txt", 4, parts ->
                auth.createAccount(parts[0], parts[1], Role.valueOf(parts[2].toUpperCase()), parts[3]));
    }

    private interface LineReader {
        void use(String[] parts);
    }

    // Skips blank lines and # comments, and says which line is wrong if one can't be read
    private static void read(String fileName, int columns, LineReader reader) {
        List<String> lines;
        try {
            lines = Files.readAllLines(FOLDER.resolve(fileName));
        } catch (IOException e) {
            throw new IllegalStateException("Can't read data/" + fileName + ". Run the app from the project folder.");
        }
        for (int i = 0; i < lines.size(); i++) {
            String line = lines.get(i).strip();
            if (line.isEmpty() || line.startsWith("#")) {
                continue;
            }
            String[] parts = line.split("\\s*,\\s*", -1);
            try {
                if (parts.length != columns) {
                    throw new IllegalArgumentException("expected " + columns + " values");
                }
                reader.use(parts);
            } catch (RuntimeException e) {
                throw new IllegalStateException("data/" + fileName + " line " + (i + 1) + ": " + e.getMessage());
            }
        }
    }
}
