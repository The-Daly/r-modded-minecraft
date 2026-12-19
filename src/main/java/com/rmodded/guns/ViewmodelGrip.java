package com.rmodded.guns;

/** Cosmetic anchors in first-person item-parent coordinates, right-handed baseline.
 * Values follow the REMMY artwork, not any real object dimensions.
 * No hitboxes, shooting, networking, save data, or gameplay parameters.
 */
public final class ViewmodelGrip {
    private ViewmodelGrip() {}
    public record Point(float x,float y,float z) {}
    public record Profile(Point primary,Point support) {}
    private static Point p(float x,float y,float z) {return new Point(x,y,z);}
    private static Profile two(float x,float y,float z,float sx,float sy,float sz) {
        return new Profile(p(x,y,z),p(sx,sy,sz));
    }
    private static Profile one(float x,float y,float z) {return new Profile(p(x,y,z),null);}
    public static Profile forItem(String id) {
        return switch(id) {
            case "ak47" -> two(-.105F,-.145F,-.075F,-.235F,-.025F,-.515F);
            case "ak74u" -> two(-.105F,-.145F,-.075F,-.235F,-.025F,-.480F);
            case "m16" -> two(-.105F,-.145F,-.110F,-.235F,-.015F,-.540F);
            case "m14" -> two(-.105F,-.120F,.035F,-.230F,-.030F,-.510F);
            case "sentinel" -> two(-.105F,-.130F,.025F,-.230F,-.030F,-.510F);
            case "longwatch" -> two(-.105F,-.165F,.035F,-.245F,-.040F,-.440F);
            case "m249" -> two(-.095F,-.145F,-.095F,-.240F,-.025F,-.550F);
            case "m60" -> two(-.095F,-.145F,-.095F,-.240F,-.025F,-.550F);
            case "ump45" -> two(-.105F,-.145F,-.100F,-.235F,-.015F,-.465F);
            case "musket" -> two(-.100F,-.105F,-.115F,-.230F,-.020F,-.530F);
            case "blunderbuss" -> two(-.100F,-.105F,-.115F,-.230F,-.020F,-.470F);
            case "rpg" -> two(-.100F,-.155F,-.220F,-.225F,-.095F,-.480F);
            case "glock","desert_eagle","harrier" -> one(-.100F,-.160F,-.097F);
            case "flintlock" -> one(-.105F,-.160F,-.125F);
            case "bowie" -> one(-.130F,-.155F,-.145F);
            case "burst_grenade","smoke_bomb","brass_knuckles" -> one(-.090F,-.090F,-.170F);
            default -> one(-.100F,-.140F,-.120F);
        };
    }
    /** Unit vector pointing from the offscreen forearm toward the hand.
     * This vector is mirrored rather than interchanging the grip locations.
     */
    public static Point axis(Point hand,boolean primary,float handedness) {
        float dx=(hand.x()-(primary?.26F:-.54F))*handedness;
        float dy=hand.y()+.60F, dz=hand.z()-.28F;
        float n=(float)Math.sqrt(dx*dx+dy*dy+dz*dz);
        return new Point(dx/n,dy/n,dz/n);
    }
}
