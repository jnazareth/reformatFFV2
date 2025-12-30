import java.io.*;
import java.nio.file.*;
import java.text.*;
import java.util.*;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

public class formatFFV2 {

    private static final String DATE_FORMAT = "MMM-dd-yyyy";

    // Display usage instructions
    private static void showUsage() {
        System.out.println("Usage: formatFFV2 <inputfile> <outputfile>");
    }

    public static void main(String[] args) {
        try {

			int parmNo;
			String inFile = "", outFile = "" ;

			// Validate command line arguments
			if (args.length < 1 || args.length > 2 ) {
				formatFFV2.showUsage();
				return;
			}

			for (parmNo = 0; parmNo < args.length; parmNo++) {
				String arg = args[parmNo];

				// Check for help flag
				/*if (arg.equals("-h")) {
					app.showUsage();
					return;
				}*/

				if (parmNo == 0) inFile = args[parmNo] ;
				if (parmNo == 1) outFile = args[parmNo] ;
			}

            transformCsv(inFile, outFile);
            System.out.println("Transformation complete. Output written to: " + outFile);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private static void transformCsv(String inputFile, String outputFile) throws Exception {
        List<String[]> rows = new ArrayList<>();
        boolean inTransactionSection = false;

        try (BufferedReader br = Files.newBufferedReader(Paths.get(inputFile))) {
            String line;
            while ((line = br.readLine()) != null) {
                line = line.trim();

                // Detect start of transaction data
                if (line.startsWith("\"Date\"")) {
                    inTransactionSection = true;
                    continue;
                }

                // Stop reading when glossary starts
                if (line.startsWith("\"DATA GLOSSARY")) {
                    break;
                }

                if (inTransactionSection && !line.isEmpty()) {
                    // Parse CSV line safely
                    List<String> fields = parseCsvLine(line);
                    if (fields.size() >= 8) {
                        rows.add(fields.toArray(new String[0]));
                    }
                }
            }
        }

        // Write transformed output
        try (BufferedWriter bw = Files.newBufferedWriter(Paths.get(outputFile))) {
            bw.write("date formatted\tCategory\tSubcategory\tDescription\tAccount Name\tTransaction Type\tHidden Transaction\tAmount");
            bw.newLine();

            for (String[] row : rows) {
                String date = stripQuotes(row[0]);
                String description = stripQuotes(row[1]);
                String amount = stripQuotes(row[2]);
                String accountName = stripQuotes(row[3]);
                String transactionType = stripQuotes(row[4]);
                String category = stripQuotes(row[5]);
                String subcategory = stripQuotes(row[6]);
                String hidden = stripQuotes(row[7]);

                //String excelDate = formattedDate(date);
                String excelDate = String.valueOf(convertToExcelDate(date));

                String outputLine = String.join("\t",
                        excelDate,
                        category,
                        subcategory,
                        description,
                        accountName,
                        transactionType,
                        hidden,
                        amount
                );

                bw.write(outputLine);
                bw.newLine();
            }
        }
    }

	private static String formattedDate(String dateStr) {
        DateTimeFormatter inputFormatter = DateTimeFormatter.ofPattern(DATE_FORMAT);
        LocalDate date = LocalDate.parse(dateStr, inputFormatter);
        DateTimeFormatter outputFormatter = DateTimeFormatter.ofPattern("EEE dd.MMM", Locale.ENGLISH);
        return date.format(outputFormatter);
	}

    // Converts "Nov-21-2025" to Excel serial date number (days since 1899-12-31)
    private static long convertToExcelDate(String dateStr) throws ParseException {
        SimpleDateFormat sdf = new SimpleDateFormat(DATE_FORMAT, Locale.ENGLISH);
        Date date = sdf.parse(dateStr);
        Calendar excelEpoch = Calendar.getInstance();
        excelEpoch.set(1899, Calendar.DECEMBER, 31, 0, 0, 0);
        long diffMillis = date.getTime() - excelEpoch.getTimeInMillis();

        return diffMillis / (1000 * 60 * 60 * 24);
    }

    private static String stripQuotes(String s) {
        if (s == null) return "";
        return s.replaceAll("^\"|\"$", "");
    }

    // Basic CSV parser that handles quoted fields with commas
    private static List<String> parseCsvLine(String line) {
        List<String> result = new ArrayList<>();
        StringBuilder sb = new StringBuilder();
        boolean inQuotes = false;

        for (char c : line.toCharArray()) {
            if (c == '\"') {
                inQuotes = !inQuotes;
            } else if (c == ',' && !inQuotes) {
                result.add(sb.toString());
                sb.setLength(0);
            } else {
                sb.append(c);
            }
        }
        result.add(sb.toString());
        return result;
    }
}