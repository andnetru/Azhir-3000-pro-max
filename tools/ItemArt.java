import java.awt.*;
import java.awt.image.BufferedImage;
import java.nio.file.*;
import java.util.*;
import javax.imageio.ImageIO;
import static java.lang.Math.*;

/** Renders the hand-authored inventory pixels and the two UV layouts. Run from project root. */
class ItemArt {
    static Path folder=Path.of("src/main/resources/assets/duskgarden/textures");
    static BufferedImage img;
    static Graphics2D g;
    static void canvas(int w,int h){
        img=new BufferedImage(w,h,BufferedImage.TYPE_INT_ARGB);
        if(g!=null)g.dispose();
        g=img.createGraphics();
    }
    static void save(String name)throws Exception{ImageIO.write(img,"png",folder.resolve(name+".png").toFile());}
    static void fill(int x,int y,int w,int h,int rgb){
        g.setColor(new Color(rgb));g.fillRect(x,y,w,h);
    }
    static int tint(int c,double k){
        return (min(255,(int)((c>>16)*k))<<16)|(min(255,(int)(((c>>8)&255)*k))<<8)|min(255,(int)((c&255)*k));
    }
    static void icon(String name)throws Exception{
        if(name.isEmpty())return;
        if(name.equals("feast")||name.equals("wing_carton")||name.equals("large_carton")||name.equals("half_carton")||name.equals("carton")){
            int y=name.equals("carton")?19:18;
            fill(7,y-1,18,8,0x961522);fill(7,y-1,17,7,0xcd1822);
            String[] logo={"10101110111","11001000100","10001110100","11001000100","10101000111"};
            for(int j=0;j<5;j++)for(int x=0;x<11;x++)if(logo[j].charAt(x)=='1')fill(10+x,y+j,1,1,0xfffaef);
        }
        save("item/"+name);
    }
    static void icons()throws Exception{
        var colors=new HashMap<Character,Integer>();
        String name="";int y=0,k=1;
        for(String row:Files.readAllLines(Path.of("tools/items.txt"))){
            if(row.isBlank()||row.startsWith("#"))continue;
            if(row.startsWith(":")){
                colors.clear();
                for(String pair:row.substring(2).split(" "))colors.put(pair.charAt(0),Integer.parseInt(pair.substring(2),16));
            }else if(row.startsWith("@")){
                icon(name);
                String[] args=row.substring(1).split(" ");
                name=args[0];y=Integer.parseInt(args[1]);
                k=(name.endsWith("carton")||name.equals("feast")||name.equals("burger"))?2:1;
                canvas(16*k,16*k);
            }else{
                if(y>15||row.length()>16)throw new IllegalArgumentException(name+" "+row);
                for(int x=0;x<row.length();x++){
                    char ch=row.charAt(x);
                    if(ch!='.')fill(x*k,y*k,k,k,colors.get(ch));
                }
                y++;
            }
        }
        icon(name);
    }
    static void cut(int rgb,int... points){
        Polygon p=new Polygon();
        for(int i=0;i<points.length;i+=2)p.addPoint(points[i],points[i+1]);
        g.setColor(new Color(rgb));g.fillPolygon(p);
    }
    static void velvet()throws Exception{
        canvas(256,256);
        Random r=new Random(431);
        for(int y=0;y<256;y++)for(int x=0;x<256;x++){
            double a=2*PI*x/256;
            double v=sin(6*a+.047*y+.6*cos(9*a-.08*y));
            double fold=cos(.247*y+3*sin(a*3)+1.4*cos(4*a+y*.07));
            double t=.64+.22*v+.13*fold+.12*cos(15*a-.11*y)+r.nextDouble()*.16;
            int color=y<145?0x241348:0x211343;
            if(y>=116&&y<=125)color=0x130c25;
            if(y==116||y==125||y==191||y==192)color=0x5634a1;
            if(y>201)color=0x120c22;
            if(fold>.83&&v>.25&&y<188)color=0x372778;
            fill(x,y,1,1,tint(color,t));
        }
        // Thin cobalt seams around the bend and the curled brim.
        for(int i=0;i<65;i++){
            int x=r.nextInt(256),y=15+r.nextInt(165);
            if(x>75&&x<181&&y>65&&y<127)continue;
            int l=5+r.nextInt(15);
            cut(i%3==0?0x392797:0x19135a,x,y,x+4,y-2,x+l,y-3,x+4,y);
        }
        for(int s:new int[]{-1,1}){
            var original=g.getTransform();
            g.translate(128,s>0?0:2);g.scale(s,1);
            cut(0x491079,6,91,9,79,20,66,23,71,29,69,34,88,30,98,26,93,13,97);
            cut(0x9413c1,8,89,13,76,20,69,25,76,28,73,30,88,27,100,24,90,18,92,16,101,14,92);
            cut(0xdd16ed,10,89,13,79,20,72,26,78,28,89,24,88,23,95,20,89,17,92);
            cut(0xff5dff,14,86,16,78,20,75,25,83,23,88,20,87,18,91,18,86);
            fill(14,86,2,s<0?14:10,0xcf14eb);fill(15,98,1,s<0?5:1,0xf041ff);
            fill(26,88,2,s<0?6:11,0xdf16ef);fill(27,98,1,3,0xba15d6);
            g.setTransform(original);
        }
        cut(0x7105a4,81,91,99,100,111,105,126,102,141,104,161,96,173,89,164,103,158,109,153,107,149,115,143,112,136,119,124,116,112,118,103,110,97,111);
        cut(0xd610ef,86,94,101,101,108,100,113,106,120,104,127,107,136,102,143,104,155,100,169,93,161,103,154,106,152,112,148,108,143,112,138,111,135,118,131,112,126,115,119,112,114,117,112,111,105,110,99,106);
        cut(0xff78ff,96,100,107,104,111,104,116,108,124,107,130,110,138,105,144,107,159,101,148,108,141,108,137,111,130,112,120,110,117,113,112,109,107,108);
        for(int[] q:new int[][]{{99,105,8},{111,109,6},{115,111,12},{122,110,7},{133,111,10},{144,108,9},{152,106,8},{161,101,6}}){
            fill(q[0],q[1],2,q[2],0xde1af9);fill(q[0],q[1]+q[2],1,2,0xff53fa);
        }
        save("item/witch_felt");
    }
    static void stone()throws Exception{
        canvas(64,64);
        Random r=new Random(625);
        int[] colors={0x21182f,0x352356,0x1b1829,0x543185,0x372348,0x221638,0x573075,0x14111e,
            0x32134e,0x551d83,0x7136a0,0xcc8637,0x79359c,0x991ac5,0xe642fb,0xffc7ff};
        for(int i=0;i<16;i++){
            int x=i%4*16,y=i/4*16,c=colors[i];
            fill(x,y,16,16,c);
            for(int j=0;j<34;j++){
                int a=r.nextInt(16),b=r.nextInt(16);
                fill(x+a,y+b,min(16-a,1+r.nextInt(4)),min(16-b,1+r.nextInt(3)),tint(c,.76+r.nextDouble()*.48));
            }
            if(i<12){
                fill(x,y,16,1,tint(c,1.30));fill(x,y+15,16,1,tint(c,.64));
                fill(x,y+1,1,14,tint(c,1.14));fill(x+15,y+1,1,14,tint(c,.79));
            }
        }
        save("sentinel");
    }
    public static void main(String[] args)throws Exception{icons();velvet();stone();}
}
