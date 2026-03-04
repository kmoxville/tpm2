package com.parser.benchmark;

import org.openjdk.jmh.annotations.*;
import org.openjdk.jmh.infra.Blackhole;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.stream.IntStream;

/**
 * Бенчмарк: for, Stream, parallelStream — имитация обработки списка (как при парсинге).
 * Запуск: mvn clean test -Dtest=ParsingBenchmark -Djmh.timeUnit=ms
 * Или: java -jar target/benchmarks.jar (после mvn package с jmh-maven-plugin)
 */
@State(Scope.Thread)
@BenchmarkMode(Mode.AverageTime)
@OutputTimeUnit(TimeUnit.MILLISECONDS)
@Warmup(iterations = 2, time = 1)
@Measurement(iterations = 3, time = 2)
@Fork(1)
public class ParsingBenchmark {

    @Param({"1000", "10000", "50000"})
    private int size;

    private List<String> items;

    @Setup
    public void setup() {
        items = new ArrayList<>(size);
        for (int i = 0; i < size; i++) {
            items.add("item-" + i + "-data");
        }
    }

    @Benchmark
    public void processWithFor(Blackhole bh) {
        for (String s : items) {
            bh.consume(processItem(s));
        }
    }

    @Benchmark
    public void processWithStream(Blackhole bh) {
        items.stream()
                .map(this::processItem)
                .forEach(bh::consume);
    }

    @Benchmark
    public void processWithParallelStream(Blackhole bh) {
        items.parallelStream()
                .map(this::processItem)
                .forEach(bh::consume);
    }

    private String processItem(String s) {
        return s.toUpperCase().replace("-", "_");
    }
}
