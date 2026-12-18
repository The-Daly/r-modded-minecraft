package com.rmodded.military;

/** Provisional encounter variants, not yet wired to natural spawning. */
enum PatrolVariant {
    STANDARD(4,8,false),
    HEAVY(8,12,false),
    COMMAND(10,16,true);

    final int minimum, maximum;
    final boolean officer;

    PatrolVariant(int minimum,int maximum,boolean officer) {
        this.minimum=minimum;
        this.maximum=maximum;
        this.officer=officer;
    }

    static PatrolVariant choose(int roll) {
        return choose(roll,10);
    }

    static PatrolVariant choose(int roll,int commandPercent) {
        if (roll<0 || roll>=100 || commandPercent<0 || commandPercent>100)
            throw new IllegalArgumentException("Invalid patrol selection");
        int ordinary=100-commandPercent;
        int standard=(ordinary*65+45)/90;
        return roll<standard?STANDARD:roll<ordinary?HEAVY:COMMAND;
    }
}
