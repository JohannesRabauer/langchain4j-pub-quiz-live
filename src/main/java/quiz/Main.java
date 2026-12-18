package quiz;

/** Run one step: mvn -q compile exec:java -Dexec.args="1" (steps 1 to 6). */
public final class Main {

    public static void main(String[] args) throws Exception {
        System.setOut(new java.io.PrintStream(System.out, true, java.nio.charset.StandardCharsets.UTF_8));
        String step = args.length > 0 ? args[0] : "1";
        switch (step) {
            case "1" -> Step1Sequence.run();
            case "2" -> Step2ParallelMapper.run();
            case "3" -> Step3Loop.run();
            case "4" -> Step4Supervisor.run(args.length > 1 ? args[1] : "a 5-question music round");
            case "5" -> Step5GoalOriented.run();
            case "6" -> Step6DifficultyRamp.run();
            default -> System.err.println("Unknown step " + step + ", use 1 to 6");
        }
    }
}
