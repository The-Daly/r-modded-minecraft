package com.rmodded.guns;
public final class ViewmodelMotionCheck {
    public static void main(String[] args) {
        float peak=0, a=0;
        for(int i=0;i<100;i++) {
            a=ViewmodelMotion.step(a,.95F);
            peak=Math.max(peak,a);
            check(a<=1 && a>=0,"bounded impulse");
        }
        check(ViewmodelMotion.pitch(peak)<=1.15F,"pitch");
        check(ViewmodelMotion.rearward(peak)<=.018F,"translation");
        check(ViewmodelMotion.camera(.95F)<=.25F,"camera");
        for(int i=0;i<20;i++)a=ViewmodelMotion.step(a,0);
        check(a==0,"settling");
        check(ViewmodelMotion.sample(0,1,.5F)==.5F,"interpolation");
        check(ViewmodelMotion.sample(0,1,2F)==1F,"clamp");
        for(String item:new String[]{"ak47","m16","m14","longwatch","sentinel","m249","m60","glock","bowie","burst_grenade","smoke_bomb"}) {
            var profile=ViewmodelGrip.forItem(item);
            for(float sign:new float[]{-1,1}) {
                for(var point:new ViewmodelGrip.Point[]{profile.primary(),profile.support()}) {
                    if(point==null)continue;
                    var v=ViewmodelGrip.axis(point,point==profile.primary(),sign);
                    check(Math.abs(v.x()*v.x()+v.y()*v.y()+v.z()*v.z()-1)<.0001F,"unit axis");
                }
            }
        }
        System.out.println("PASS: bounded recoil, settling, interpolation, camera cap, grip axes");
    }
    private static void check(boolean valid,String message){if(!valid)throw new AssertionError(message);}
}
