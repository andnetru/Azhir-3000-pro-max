package garden;

final class Balance {
    static final int BEND=8, RISE=60, SUMMON=BEND+RISE;
    // Swing whole Minecraft limbs forward before settling into the centre of the blossom.
    static int quadrant(int mask,int dir){
        for(int i=0;i<4;i++){int bit=1<<((dir+i)%4);if((mask&bit)==0)return mask|bit;}
        return mask;
    }
    static double fold(double k) {return Math.sin(Math.PI*.5*k);}
    static double legPitch(double k,int side) {return -Math.PI*.5*fold(k)-side*.018*k;}
    static double legYaw(double k,int side) {return side*.171*ease((k-.13)/.87);}
    static double hipOffset(double k){return 1.9+1.66*ease(k);}
    static double hipHeight(double k) {
        return .75-.395*ease(k);
    }
    static double hipBack(double k) {return .085*k;}
    static double lean(double k) {return .43*k;}
    static double bow(double k) {return .99*ease(k);}
    static double bend(double left,boolean repeat) {
        return ease(((repeat?BEND:SUMMON)-left)/BEND);
    }
    static double rise(double left) {
        return Math.max(0,Math.min(1,1-left/RISE));
    }
    // A diagonal pair stays planted for 60% of a stride. The returning foot eases into contact.
    static double strideOffset(double phase){
        double u=phase-Math.floor(phase);
        return .54-1.8*u+1.8*Balance.ease((u-.60)/.40);
    }
    static double strideHeight(double phase){
        double u=phase-Math.floor(phase);
        return u<.6?0:Math.pow(Math.sin((u-.6)*Math.PI/.4),2);
    }
    // Server action times and render envelopes, all in ticks.
    static final int CAST_REACH=14, CAST_TICKS=12;
    static double castExtension(double age){
        return ease(age/3.5)*(1-ease((age-5)/7));
    }
    static double wind(int action,double left) {
        double duration=action==0?13:action==1?20:22;
        double downswing=action==0?3:action==1?5:6;
        return ease((duration-left)/(duration-6-downswing)) * ease((left-6)/downswing);
    }
    static double impact(int action,double left) {
        double downswing=action==0?3:action==1?5:6;
        return ease((6+downswing-left)/downswing)*ease(left/6);
    }
    static final double SPEED = .94;
    static double lead(double distance) {
        return Math.min(5, distance / SPEED * .64);
    }
    static int speed(int lost) { return Math.min(lost,3)*20; }
    static int heal(int lost) {
        int n=Math.max(0,lost-3);
        return (n/3)*2+(n%3==2 ? 1:0);
    }
    static boolean bonus(int lost) { return lost>3 && lost%3==1; }
    static int cooldown(int used) { return ((used+19)/20)*40; }
    static final int WAVE_STEP=1;
    static boolean step(double from,double to){return Math.abs(from-to)<=WAVE_STEP+.00001;}
    static double ease(double t) { t=Math.min(1,Math.max(0,t)); return t*t*(3-2*t); }
}


