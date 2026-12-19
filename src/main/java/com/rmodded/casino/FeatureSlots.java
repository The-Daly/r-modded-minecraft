package com.rmodded.casino;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import net.minecraft.util.RandomSource;

/** Five original grid-slot rule sets. Every result is produced on the server. */
public final class FeatureSlots {
    private FeatureSlots() {}
    public enum Kind {
        NEON_ALLEY(5,5,"Expanding wilds · 19 lines"),
        STORM_CROWN(5,4,"All-ways matches · coin bonus"),
        SUGAR_GARDEN(6,5,"Clusters · three cascades"),
        GOLD_HEIST(6,5,"Clusters · gold square · four cascades"),
        HERBAL_TRAIL(7,5,"Clusters · scatter bonus · two cascades");
        public final int columns,rows;
        public final String rules;
        Kind(int columns,int rows,String rules) { this.columns=columns;this.rows=rows;this.rules=rules; }
    }
    public record Spin(Kind kind,List<String> display,int multiplier,String feature) {}
    private static final char[] SYMBOLS={'A','B','C','D','E','W','S'};
    private static final int[] WEIGHTS={12,11,10,9,8,2,3};
    private static final int[][] LINES={
        {0,0,0,0,0},{1,1,1,1,1},{2,2,2,2,2},{3,3,3,3,3},{4,4,4,4,4},
        {0,1,2,1,0},{4,3,2,3,4},{0,0,1,0,0},{4,4,3,4,4},{1,2,3,2,1},
        {3,2,1,2,3},{0,1,1,1,0},{4,3,3,3,4},{1,0,0,0,1},{3,4,4,4,3},
        {2,1,0,1,2},{2,3,4,3,2},{1,1,2,3,3},{3,3,2,1,1}
    };

    public static Spin spin(Kind kind,RandomSource rng) {
        char[][] grid=new char[kind.columns][kind.rows];
        for(int x=0;x<kind.columns;x++)for(int y=0;y<kind.rows;y++)grid[x][y]=draw(rng);
        int pay=0;String feature=kind.rules;
        switch(kind) {
            case NEON_ALLEY -> {
                boolean expanded=false;
                for(int x=0;x<kind.columns;x++) {
                    boolean wild=false;for(int y=0;y<kind.rows;y++)wild|=grid[x][y]=='W';
                    if(wild) { Arrays.fill(grid[x],'W');expanded=true; }
                }
                for(int[] line:LINES) {
                    for(char symbol='A';symbol<='E';symbol++) {
                        int length=0;
                        for(int x=0;x<5 && (grid[x][line[x]]==symbol || grid[x][line[x]]=='W');x++)length++;
                        if(length>=3) pay+=length==5?12:length==4?4:1;
                    }
                }
                if(expanded) feature="Wild reel expanded · "+LINES.length+" paylines";
            }
            case STORM_CROWN -> {
                for(char symbol='A';symbol<='E';symbol++) {
                    int ways=1,length=0;
                    for(int x=0;x<5;x++) {
                        int matches=0;for(int y=0;y<4;y++)if(grid[x][y]==symbol||grid[x][y]=='W')matches++;
                        if(matches==0)break;
                        ways*=matches;length++;
                    }
                    if(length>=3)pay+=ways*(length==5?4:length==4?2:1);
                }
                int coins=count(grid,'S');
                if(coins>=4) { pay+=Math.min(40,coins*2);feature="Coin bonus · "+coins+" coins"; }
            }
            case SUGAR_GARDEN, GOLD_HEIST, HERBAL_TRAIL -> {
                int cascades=kind==Kind.GOLD_HEIST?4:kind==Kind.SUGAR_GARDEN?3:2;
                int goldX=kind==Kind.GOLD_HEIST?rng.nextInt(kind.columns):-1;
                int goldY=kind==Kind.GOLD_HEIST?rng.nextInt(kind.rows):-1;
                int wins=0;
                for(int i=0;i<cascades;i++) {
                    boolean[][] marked=new boolean[kind.columns][kind.rows];
                    int round=clusters(grid,marked);
                    if(round==0)break;
                    if(goldX>=0 && marked[goldX][goldY])round*=2;
                    pay+=round;wins++;
                    if(i+1<cascades) cascade(grid,marked,rng);
                }
                if(kind==Kind.HERBAL_TRAIL) {
                    int scatter=count(grid,'S');
                    if(scatter>=4) { pay+=Math.min(50,scatter*3);feature="Leaf scatter bonus · "+scatter+" leaves"; }
                }
                if(wins>0 && !feature.contains("bonus"))feature=wins+" cascade"+(wins==1?"":"s");
            }
        }
        var display=new ArrayList<String>();
        for(int y=0;y<kind.rows;y++) {
            var row=new StringBuilder();
            for(int x=0;x<kind.columns;x++) { if(x>0)row.append(' ');row.append(grid[x][y]); }
            display.add(row.toString());
        }
        return new Spin(kind,List.copyOf(display),Math.min(250,pay),feature);
    }
    private static char draw(RandomSource rng) {
        int total=0;for(int w:WEIGHTS)total+=w;
        int n=rng.nextInt(total);
        for(int i=0;i<WEIGHTS.length;i++) {n-=WEIGHTS[i];if(n<0)return SYMBOLS[i];}
        throw new IllegalStateException();
    }
    private static int count(char[][] grid,char symbol) {
        int n=0;for(char[] col:grid)for(char c:col)if(c==symbol)n++;return n;
    }
    private static int clusters(char[][] grid,boolean[][] marked) {
        int columns=grid.length,rows=grid[0].length,pay=0;
        boolean[][] seen=new boolean[columns][rows];
        for(int sx=0;sx<columns;sx++)for(int sy=0;sy<rows;sy++) {
            char symbol=grid[sx][sy];
            if(seen[sx][sy]||symbol=='W'||symbol=='S')continue;
            var cells=new ArrayList<int[]>();var queue=new ArrayDeque<int[]>();queue.add(new int[]{sx,sy});seen[sx][sy]=true;
            while(!queue.isEmpty()) {
                int[] p=queue.removeFirst();cells.add(p);
                for(int[] d:new int[][]{{1,0},{-1,0},{0,1},{0,-1}}) {
                    int x=p[0]+d[0],y=p[1]+d[1];
                    if(x<0||x>=columns||y<0||y>=rows||seen[x][y]||grid[x][y]!=symbol)continue;
                    seen[x][y]=true;queue.add(new int[]{x,y});
                }
            }
            if(cells.size()>=5) {
                pay+=Math.min(30,cells.size()-3);
                for(int[] p:cells)marked[p[0]][p[1]]=true;
            }
        }
        return pay;
    }
    private static void cascade(char[][] grid,boolean[][] marked,RandomSource rng) {
        for(int x=0;x<grid.length;x++) {
            int write=grid[x].length-1;
            for(int y=grid[x].length-1;y>=0;y--)if(!marked[x][y])grid[x][write--]=grid[x][y];
            while(write>=0)grid[x][write--]=draw(rng);
        }
    }
}
