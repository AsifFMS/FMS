import java.io.*;
import java.nio.file.*;
import java.util.regex.*;

/**
 * Utility to fix date formats in backup files
 * Converts date literals to TO_DATE() function calls
 */
public class FixBackupDateFormats {
    public static void main(String[] args) {
        if (args.length < 1) {
            System.out.println("Usage: java FixBackupDateFormats <backup_file.sql>");
            System.out.println("Example: java FixBackupDateFormats FMS_Backup_1_20251028_205546.sql");
            return;
        }

        String inputFile = args[0];
        String outputFile = inputFile.replace(".sql", "_FIXED.sql");

        try {
            System.out.println("Reading backup file: " + inputFile);
            String content = new String(Files.readAllBytes(Paths.get(inputFile)));

            int fixCount = 0;

            // Pattern 1: Match date strings like '2025-01-28 00:00:00.0' or '2025-01-28'
            // This handles ISO format dates
            Pattern pattern1 = Pattern.compile("'(\\d{4})-(\\d{2})-(\\d{2})(\\s+\\d{2}:\\d{2}:\\d{2}(?:\\.\\d+)?)?'");
            Matcher matcher1 = pattern1.matcher(content);
            StringBuffer sb = new StringBuffer();

            while (matcher1.find()) {
                String year = matcher1.group(1);
                String month = matcher1.group(2);
                String day = matcher1.group(3);
                String time = matcher1.group(4);

                String replacement;
                if (time != null && !time.trim().isEmpty()) {
                    // It's a timestamp
                    replacement = "TO_TIMESTAMP('" + day + "-" + month + "-" + year + time.trim() + "', 'dd-MM-yyyy HH24:MI:SS')";
                } else {
                    // It's a date
                    replacement = "TO_DATE('" + day + "-" + month + "-" + year + "', 'dd-MM-yyyy')";
                }

                matcher1.appendReplacement(sb, Matcher.quoteReplacement(replacement));
                fixCount++;
            }
            matcher1.appendTail(sb);

            // Write fixed content
            Files.write(Paths.get(outputFile), sb.toString().getBytes());

            System.out.println("\n==============================================");
            System.out.println("SUCCESS! Date formats fixed.");
            System.out.println("==============================================");
            System.out.println("Fixed " + fixCount + " date/timestamp values");
            System.out.println("Output file: " + outputFile);
            System.out.println("\nYou can now restore from: " + outputFile);

        } catch (IOException e) {
            System.err.println("Error: " + e.getMessage());
            e.printStackTrace();
        }
    }
}
