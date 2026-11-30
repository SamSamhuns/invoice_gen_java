package com.ssdgen.generator.documents.data.model;

import com.ssdgen.generator.documents.data.generator.GenerationContext;
import com.ssdgen.generator.documents.data.generator.ModelGenerator;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import java.util.logging.Logger;

public class SumUpSalary {

    private static final Logger LOGGER = Logger.getLogger(SumUpSalary.class.getName());
    private final Random random;

    public SumUpSalary(Random random) {
        this.random = random;
    }

    public String getNetAvantImpotLabel() {
        List<String> labels = new ArrayList<String>(
                Collections.singletonList("Net pay before income tax :"));
        return labels.get(this.random.nextInt(labels.size()));
    }

    public String getNetApayerLabel() {
        List<String> labels = new ArrayList<String>(Arrays.asList("Net pay :", "Net salary to pay"));
        return labels.get(this.random.nextInt(labels.size()));
    }

    public static class Generator implements ModelGenerator<SumUpSalary> {

        @Override
        public SumUpSalary generate(GenerationContext ctx) {
            return new SumUpSalary(ctx.getRandom());
        }
    }
}
