import java.awt.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.io.*;
import javax.imageio.ImageIO;
import java.util.Random;

/** Run from project root with java tools/GearArt.java */
public class GearArt {
    static final File dir=new File("src/main/resources/assets/duskgarden/textures");
    static final Random random=new Random(37145);
    static void metal(BufferedImage img){
        for(int tile=0;tile<8;tile++){
            for(int y=0;y<64;y++)for(int x=0;x<32;x++){
                int grain=random.nextInt(11)-5;
                int p=((y/2)*2+(x/3)*2)%32;
                int glint=(p<2?45:p<6?25:p<10?5:p>25?-16:0);
                int baked=(int)(14*Math.sin(x*.65+y*.36)+10*Math.sin(x*.4-y*.95));
                int b=switch(tile){
                    case 0-> (x<2?115:x<4?195:x<12?140+(x/3)*13:x<18?243:x<21?96:x<26?184:255)+glint+grain;
                    case 1-> 199+(int)(32*Math.sin(x*.75))+glint+grain;
                    case 2-> ((x+y/4)%10<2?95:(x+y/4)%10<4?241:185)+grain*2;
                    case 3-> 221+baked+grain+(y<22?-25:12);
                    case 4-> 186+baked*2+grain*5;
                    case 5-> 218+baked+grain*3;
                    case 6-> 187+(int)(40*Math.sin(x*.7+Math.sin(y*.19)))+grain;
                    default-> 255;
                };
                int warm=tile==3||tile==4?24:0,cold=tile<2?15:0;
                img.setRGB(tile*32+x,y,new Color(clamp(b+warm-cold),clamp(b),clamp(b-warm+cold)).getRGB());
            }
        }
    }
    static int clamp(int x){return Math.max(0,Math.min(255,x));}
    static void draw(BufferedImage img,int frame){
        Graphics2D g=img.createGraphics();
        g.setClip(128*frame,0,128,128);
        g.translate(frame*128+64,64);
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
        Area sun=new Area();
        if(frame==2){
            sun.add(new Area(new Ellipse2D.Double(-23,-23,46,46)));
            Path2D flame=new Path2D.Double();
            flame.moveTo(-10,-19);
            flame.curveTo(-18,-31,-7,-37,-11,-43);
            flame.curveTo(-5,-41,-8,-32,-3,-34);
            flame.curveTo(3,-38,-9,-48,6,-59);
            flame.curveTo(-1,-45,15,-42,10,-29);
            flame.curveTo(10,-36,3,-36,3,-31);
            flame.curveTo(3,-26,13,-30,10,-18);
            flame.closePath();
            for(int i=0;i<8;i++)sun.add(new Area(AffineTransform.getRotateInstance(Math.PI*i/4).createTransformedShape(flame)));
            sun.subtract(new Area(new Ellipse2D.Double(-14,-14,28,28)));
        }else{
            for(int j=0;j<3;j++){
                Path2D arc=new Path2D.Double();
                double start=j*2.094+frame*.6;
                for(int i=0;i<=100;i++){
                    double a=start+i*.017, r=55+3*Math.sin(a*3+frame)-(frame==0?4:2)*Math.pow(Math.sin(i*Math.PI/100),2);
                    if(i==0)arc.moveTo(r*Math.cos(a),r*Math.sin(a));else arc.lineTo(r*Math.cos(a),r*Math.sin(a));
                }
                for(int i=100;i>=0;i--){
                    double a=start+i*.017,r=55+3*Math.sin(a*3+frame);
                    arc.lineTo(r*Math.cos(a),r*Math.sin(a));
                }
                arc.closePath();sun.add(new Area(arc));
            }
        }
        for(int i=9;i>=1;i-=2){
            g.setStroke(new BasicStroke(i,BasicStroke.CAP_ROUND,BasicStroke.JOIN_ROUND));
            g.setColor(new Color(190,207,255,12));g.draw(sun);
        }
        g.setColor(Color.WHITE);g.fill(sun);
        g.dispose();
    }
    public static void main(String[] args)throws Exception{
        BufferedImage img=new BufferedImage(256,64,BufferedImage.TYPE_INT_ARGB);
        metal(img);ImageIO.write(img,"png",new File(dir,"gear.png"));
        img=new BufferedImage(384,128,BufferedImage.TYPE_INT_ARGB);
        for(int i=0;i<3;i++)draw(img,i);
        ImageIO.write(img,"png",new File(dir,"ritual.png"));
    }
}
