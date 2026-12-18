package com.rmodded.military;

/** Proposed population defaults for future encounters; not active spawn rules. */
enum EncounterSize {
    RECON(4,6),
    PATROL(8,12),
    CAMP(10,16),
    FORT(20,30),
    HEADQUARTERS(30,40);

    final int minimum;
    final int maximum;

    EncounterSize(int minimum,int maximum) {
        this.minimum=minimum;
        this.maximum=maximum;
    }

    int boundedPopulation(int requested) {
        return Math.max(minimum,Math.min(maximum,requested));
    }
}
