package garden;

public final class BalanceChecks {
    private static void check(boolean ok,String name) {
        if(!ok) throw new AssertionError(name);
    }
    public static void main(String[] args) {
        int[] health={0,0,0,0,0,1,2,2,3,4,4,5,6,6,7,8,8};
        for(int i=0;i<=16;i++){
            check(Balance.speed(i)==Math.min(60,i*20),"speed "+i);
            check(Balance.heal(i)==health[i],"heal "+i);
            check(Balance.bonus(i)==(i==4||i==7||i==10||i==13||i==16),"bonus "+i);
        }
        for(int i=1;i<=1200;i++)
            check(Balance.cooldown(i)==40*(int)Math.ceil(i/20d),"flight "+i);
        check(Balance.step(12,13)&&Balance.step(14,13),"stairs");
        check(!Balance.step(12,14)&&!Balance.step(14,12),"two-block step");
        check(!Balance.step(12,14.5)&&!Balance.step(15,12),"cliff");
        double last=0;
        for(double ground:new double[]{1,2,3,3,2,1,0,-1,-2,-3}){
            check(Balance.step(last,ground),"reset at "+ground);
            last=ground;
        }
        check(Balance.lead(0)==0&&Balance.lead(4)>0&&Balance.lead(20)<=5,"shot");
        check(Balance.ease(-1)==0&&Balance.ease(.5)==.5&&Balance.ease(2)==1,"animation");
        check(Balance.SUMMON==68 && Balance.RISE==60,"summon timing");
        check(Balance.bend(68,false)==0 && Balance.bend(64,false)==.5,"start");
        check(Balance.bend(60,false)==1 && Balance.rise(60)==0,"plant tendrils");
        check(Balance.bend(30,false)==1 && Balance.rise(30)==.5,"hold ground");
        check(Balance.rise(0)==1 && Balance.bend(0,false)==1,"transfer");
        check(Balance.bend(8,true)==0 && Balance.bend(4,true)==.5 && Balance.bend(0,true)==1,"reentry");
        for(int frame=0;frame<=64;frame++){
            double k=frame/64d;
            check(Balance.hipHeight(k)>=.35 && Balance.hipHeight(k)<=.75,"seat "+frame);
            check(Balance.legYaw(k,1)==-Balance.legYaw(k,-1),"cross "+frame);
            check(Math.abs(Balance.legPitch(k,1)-Balance.legPitch(k,-1))<=.26,"asymmetry");
        }
        // Four-pixel-wide feet. The inner edges meet only in the final quarter.
        double angle=Balance.legYaw(1,1);
        double firstTouch=(Balance.hipOffset(1)-2.0*Math.cos(angle))/Math.sin(angle);
        check(firstTouch>9&&firstTouch<11.5,"toe overlap");
        check(24*Math.abs(Math.cos(Balance.legPitch(1,1)))<.5,"feet on one level");
        for(int dir=0;dir<4;dir++){
            int mask=Balance.quadrant(0,dir);
            check(mask==(1<<dir),"direction");
            for(int i=2;i<=4;i++){mask=Balance.quadrant(mask,dir);check(Integer.bitCount(mask)==i,"petals");}
            check(Balance.quadrant(mask,dir)==15,"full");
        }
        check(Balance.hipHeight(0)==.75&&Balance.hipHeight(1)<.55,"crouch height");
        check(Rituals.STAB_CD==600&&Rituals.HIDE_CD==700&&Rituals.RITUAL_CD==1000,"dagger timers");
        for(int i=0;i<100;i++){
            double phase=i/100d;
            double offset=Balance.strideOffset(phase);
            double height=Balance.strideHeight(phase);
            check(Math.abs(offset-Balance.strideOffset(phase+1))<.00001,"loop");
            if(phase<=.60)check(height==0&&Math.abs(offset+phase*1.8-.54)<.00001,"planted foot");
            check(height>=0&&height<=1&&height*Balance.strideHeight(phase+.5)==0,"support pair");
        }
        check(Balance.castExtension(0)==0 && Balance.castExtension(4)==1 && Balance.castExtension(12)==0,"miss trajectory");
        for(int action=0;action<3;action++){
            double duration=action==0?13:action==1?20:22;
            check(Balance.wind(action,duration)==0 && Balance.impact(action,duration)==0,"rest");
            check(Balance.wind(action,6)==0 && Balance.impact(action,6)==1,"damage frame");
            check(Balance.wind(action,0)==0 && Balance.impact(action,0)==0,"recovery");
            for(int frame=0;frame<duration*16;frame++){
                double left=frame/16d;
                check(Balance.wind(action,left)+Balance.impact(action,left)<=1.00001,"overlap");
                check(Math.abs(Balance.impact(action,left)-Balance.impact(action,left+.0625))<.04,"smooth");
            }
        }
        System.out.println("Balance checks passed");
    }
}


