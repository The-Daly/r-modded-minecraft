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
        if (roll<0 || roll>=100) throw new IllegalArgumentException("Expected roll 0..99");
        return roll<65?STANDARD:roll<90?HEAVY:COMMAND;
    }
}
