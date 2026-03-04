package com.parser.benchmark;

import org.openjdk.jmh.Main;
import org.openjdk.jmh.runner.RunnerException;

import java.io.IOException;

/**
 * Запуск JMH из IDE или: mvn test-compile exec:java -Dexec.mainClass="com.parser.benchmark.JmhRunner"
 */
public class JmhRunner {
    public static void main(String[] args) throws IOException, RunnerException {
        Main.main(new String[]{
                "com.parser.benchmark.ParsingBenchmark",
                "-bm", "avgt",
                "-tu", "ms",
                "-f", "0"
        });
    }
}
