package com.ssdgen.generator.documents.data.model;

import com.ssdgen.generator.documents.data.generator.GenerationContext;
import com.ssdgen.generator.documents.data.generator.ModelGenerator;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;
import java.util.logging.Logger;

public class LeaveInformation {

    private static final Logger LOGGER = Logger.getLogger(LeaveInformation.class.getName());
    private final Random random;
    private LocalDate date;
    private int[] cpNMinus1;
    private int[] cpN;

    public LeaveInformation(LocalDate date, Random random) {

        this.date = date;
        this.random = random;
    }

    public LeaveInformation(LocalDate date, int[] cpNMinus1, int[] cpN, Random random) {
        this.date = date;
        this.cpNMinus1 = cpNMinus1;
        this.cpN = cpN;
        this.random = random;
    }

    public String getDateLabel() {
        List<String> labels = new ArrayList<String>(Arrays.asList("Date :", "Period : "));
        return labels.get(this.random.nextInt(labels.size()));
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

    public LocalDate getDate() {
        return date;
    }

    public void setDate(LocalDate date) {
        this.date = date;
    }

    public int[] getCpNMinus1() {
        return cpNMinus1;
    }

    public int[] getCpN() {
        return cpN;
    }

    public void setCpNMinus1(int[] cpNMinus1) {
        this.cpNMinus1 = cpNMinus1;
    }

    public void setCpN(int[] cpN) {
        this.cpN = cpN;
    }

    public static class Generator implements ModelGenerator<LeaveInformation> {
        // TODO LISTS OF HEADS AND CONTENT

        @Override
        public LeaveInformation generate(GenerationContext ctx) {
            Random rand = ctx.getRandom();
            LocalDate date1 = ctx.getNow().toLocalDate();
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
            return new LeaveInformation(date1, cpNN, cpN, rand);
        }
    }
}
