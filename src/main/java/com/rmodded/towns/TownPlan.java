package com.rmodded.towns;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** Seeded, chunk-independent street and lot plan. No world writes or shared RNG. */
final class TownPlan {
    record Lot(int x,int z,int width,int height,int lane,boolean shop,boolean cache) {}
    record Lane(int z,int end) {}
    record Plan(List<Lot> lots,List<Lane> lanes) {}
    static Plan create(int centerX,int centerZ,int variant,int radius) {
        long seed=(long)centerX*341873128712L ^ (long)centerZ*132897987541L ^ (long)variant*0x9E3779B97F4A7C15L;
        Random rng=new Random(seed);
        List<Lot> lots=new ArrayList<>();
        List<Lane> lanes=new ArrayList<>();
        for(int side:new int[]{-1,1}) {
            int count=radius>=48?2:1;
            for(int row=0;row<count;row++) {
                int lane=side*(row==0?(radius>=48?10+rng.nextInt(2):15+rng.nextInt(2)):34+rng.nextInt(2));
                for(int east:new int[]{-1,1}) {
                    int end=east*(radius-5-rng.nextInt(3));
                    lanes.add(new Lane(lane,end));
                    for(int face:new int[]{-1,1}) {
                        // Keep inner rows clear of the central market and separate opposing blocks.
                        if(radius>=48 && row==0 && face==-side) continue;
                        int cursor=(radius<48 && face==-side?10:6)+rng.nextInt(3);
                        while(cursor<Math.abs(end)-2) {
                            int w=2+rng.nextInt(3);
                            int z=lane+face*(6+(radius<48 && face==-side?0:rng.nextInt(2)));
                            int x=east*(cursor+w+1);
                            if(cursor+2*w+2>Math.abs(end) || Math.abs(z)+4>radius-3) break;
                            boolean shop=rng.nextInt(4)==0;
                            lots.add(new Lot(x,z,w,3+rng.nextInt(3),lane,shop,rng.nextInt(5)==0));
                            cursor+=2*w+4+rng.nextInt(3);
                        }
                    }
                }
            }
        }
        return new Plan(List.copyOf(lots),List.copyOf(lanes));
    }
}
