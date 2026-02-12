import java.io.*;
import java.nio.file.*;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.*;

public class Lab02HashingProgram {

    private static final String HASH_FILE = "hashes.json";

    public static void main(String[] args) {
        Scanner scanner = new Scanner(System.in);

        System.out.println("1) Generate new hash table");
        System.out.println("2) Verify hashes");
        System.out.print("Choose an option: ");
        String choice = scanner.nextLine();

        System.out.print("Enter directory path: ");
        String directoryPath = scanner.nextLine();

        if (choice.equals("1")) {
            generateHashTable(directoryPath);
        } else if (choice.equals("2")) {
            verifyHashes(directoryPath);
        } else {
            System.out.println("Invalid option.");
        }
        scanner.close();
    }

    // Generate SHA-256 hash of file
    public static String hashFile(Path filePath) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] fileBytes = Files.readAllBytes(filePath);
            byte[] hashBytes = digest.digest(fileBytes);

            StringBuilder sb = new StringBuilder();
            for (byte b : hashBytes) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();

        } catch (IOException | NoSuchAlgorithmException e) {
            e.printStackTrace();
            return null;
        }
    }

    // Traverse directory and generate hash map
    public static Map<String, String> traverseDirectory(String directoryPath) {
        Map<String, String> hashes = new HashMap<>();

        try {
            Files.walk(Paths.get(directoryPath))
                    .filter(Files::isRegularFile)
                    .forEach(path -> {
                        String hash = hashFile(path);
                        hashes.put(path.toString(), hash);
                    });
        } catch (IOException e) {
            e.printStackTrace();
        }

        return hashes;
    }

    // Generate JSON file
    public static void generateHashTable(String directoryPath) {
        Map<String, String> hashes = traverseDirectory(directoryPath);

        try (PrintWriter writer = new PrintWriter(new FileWriter(HASH_FILE))) {
            writer.println("{");
            int count = 0;
            for (Map.Entry<String, String> entry : hashes.entrySet()) {
                writer.print("  \"" + entry.getKey() + "\": \"" + entry.getValue() + "\"");
                count++;
                if (count < hashes.size()) writer.println(",");
                else writer.println();
            }
            writer.println("}");
            System.out.println("Hash table generated.");

        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    // Read stored JSON into map
    public static Map<String, String> readHashTable() {
        Map<String, String> storedHashes = new HashMap<>();

        try {
            List<String> lines = Files.readAllLines(Paths.get(HASH_FILE));
            for (String line : lines) {
                line = line.trim();
                if (line.contains(":")) {
                    String[] parts = line.split(":");
                    String path = parts[0].trim().replace("\"", "");
                    String hash = parts[1].trim().replace("\"", "").replace(",", "");
                    storedHashes.put(path, hash);
                }
            }
        } catch (IOException e) {
            System.out.println("No hash table found.");
        }

        return storedHashes;
    }

    // Verify hashes
    public static void verifyHashes(String directoryPath) {
        Map<String, String> storedHashes = readHashTable();
        Map<String, String> currentHashes = traverseDirectory(directoryPath);

        Set<String> matchedPaths = new HashSet<>();

        // Check for modified, valid, renamed, deleted
        for (String storedPath : storedHashes.keySet()) {

            if (currentHashes.containsKey(storedPath)) {
                if (storedHashes.get(storedPath).equals(currentHashes.get(storedPath))) {
                    System.out.println(storedPath + " hash is valid.");
                } else {
                    System.out.println(storedPath + " hash is invalid.");
                }
                matchedPaths.add(storedPath);

            } else {
                // BONUS: detect rename
                boolean renamed = false;
                for (String currentPath : currentHashes.keySet()) {
                    if (storedHashes.get(storedPath).equals(currentHashes.get(currentPath))
                            && !matchedPaths.contains(currentPath)) {

                        System.out.println("File name change detected: "
                                + storedPath + " renamed to " + currentPath);

                        renamed = true;
                        matchedPaths.add(currentPath);
                        break;
                    }
                }

                if (!renamed) {
                    System.out.println(storedPath + " was deleted.");
                }
            }
        }

        // Check for new files
        for (String currentPath : currentHashes.keySet()) {
            if (!storedHashes.containsKey(currentPath)) {
                System.out.println(currentPath + " was added.");
            }
        }
    }
}


