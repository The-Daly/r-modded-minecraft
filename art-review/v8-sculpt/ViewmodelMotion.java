package com.rmodded.guns;

/** Bounded, local presentation only. All values are animation units. */
public final class ViewmodelMotion {
    private ViewmodelMotion() {}
    public static final float MAX = 1.0F;
    public static float step(float current, float impulse) {
        float next = Math.min(MAX, Math.max(0F,current)*.64F + Math.max(0F,impulse));
        return next < .008F ? 0F : next;
    }
    public static float sample(float previous,float current,float partial) {
        float t=Math.max(0F,Math.min(1F,partial));
        return Math.max(0F,Math.min(MAX,previous+(current-previous)*t));
    }
    public static float vertical(float motion) {return -.007F*motion;}
    public static float rearward(float motion) {return .018F*motion;}
    public static float pitch(float motion) {return 1.15F*motion;}
    public static float camera(float impulse) {return Math.min(.25F,.24F*impulse);}
}
