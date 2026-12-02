package com.ssdgen.generator.documents.data.model;

import com.ssdgen.generator.documents.data.generator.GenerationContext;
import com.ssdgen.generator.documents.data.generator.ModelGenerator;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;

public class LeaveInformation {

    private final Random random;
    private int[] cpNMinus1;
    private int[] cpN;

    public LeaveInformation(int[] cpNMinus1, int[] cpN, Random random) {
        this.cpNMinus1 = cpNMinus1;
        this.cpN = cpN;
        this.random = random;
    }

    public String getAquisLabel() {
        List<String> labels = new ArrayList<String>(Arrays.asList("EARNED", "Due", "Earned"));
        return labels.get(this.random.nextInt(labels.size()));
    }

    public String getPrisLabel() {
        List<String> labels = new ArrayList<String>(Arrays.asList("TAKEN", "Taken", "Total taken"));
        return labels.get(this.random.nextInt(labels.size()));
    }

    public String getSoldeLabel() {
        List<String> labels = new ArrayList<String>(Arrays.asList("BALANCE", "Remaining"));
        return labels.get(this.random.nextInt(labels.size()));
    }

    public int[] getCpNMinus1() {
        return cpNMinus1;
    }

    public int[] getCpN() {
        return cpN;
    }

    public static class Generator implements ModelGenerator<LeaveInformation> {
        // TODO LISTS OF HEADS AND CONTENT

        @Override
        public LeaveInformation generate(GenerationContext ctx) {
            Random rand = ctx.getRandom();
            int[] maxes = { 34, 30, 20 };
            int max = maxes[rand.nextInt(maxes.length)];
            int[] acq = { rand.nextInt(max), rand.nextInt(max) };
            int[] pris = { 0, 0 };

            if (acq[0] != 0)
                pris[0] = rand.nextInt(acq[0]);
            if (acq[1] != 0)
                pris[1] = rand.nextInt(acq[1]);
            int[] cpNN = { acq[0], pris[0], acq[0] - pris[0] }; // + min
            int[] cpN = { acq[1], pris[1], acq[1] - pris[1] }; // + min
            return new LeaveInformation(cpNN, cpN, rand);
        }
    }
}
