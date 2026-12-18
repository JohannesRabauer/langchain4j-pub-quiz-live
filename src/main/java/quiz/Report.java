package quiz;

import dev.langchain4j.agentic.observability.AgentMonitor;
import dev.langchain4j.agentic.observability.HtmlReportGenerator;

import java.nio.file.Files;
import java.nio.file.Path;

/** Prints the call tree the monitor recorded and writes an HTML report to target/reports. */
public final class Report {

    private Report() {
    }

    public static void print(String step, AgentMonitor monitor) throws Exception {
        System.out.println("\n--- calls ---");
        monitor.successfulExecutions().forEach(System.out::println);
        Path dir = Path.of("target", "reports");
        Files.createDirectories(dir);
        Path file = dir.resolve(step + ".html");
        HtmlReportGenerator.generateExecution(monitor, file);
        System.out.println("HTML report: " + file);
    }
}
