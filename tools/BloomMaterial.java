import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;
import static java.lang.Math.*;

// Periodic around each mesh ring. V follows growth from root to tip.
class BloomMaterial {
    static int rgb(double r,double g,double b){
        return (int)min(255,r)<<16 | (int)min(255,g)<<8 | (int)min(255,b);
    }
    static double band(double t){return .5+.5*cos(t);}
    static int dye(int tile,double u,double v){
        double a=2*PI*u, body=sin(PI*v);
        if(tile==3){
            double honey=.66+.24*v+.1*band(a*4);
            return rgb(255,255*honey,211*honey);
        }
        if(tile==2){
            double x=a+.17*sin(7*v)+.48*v;
            double silk=.7+.16*body+.11*band(x*5)+.095*pow(band(9*x+2*v),3)+.04*band(x*17);
            double ridge=pow(band(3*x-.7),7)*body;
            return rgb(91*silk+18*ridge,46*silk+12*ridge,147*silk+23*ridge);
        }
        double x=a+PI/8;
        double fold=pow(sin(x),2);
        double rib=pow(fold,16)*body;
        double edge=pow(1-fold,5)*(.35+.65*v);
        double fibers=band(14*x+1.5*sin(5*v))*body;
        double q=.64+.24*v+.19*body+.13*fold+.09*fibers;
        double base=switch(tile){case 0->.64;case 7->.36;case 13->1.23;default->1;};
        return rgb(base*(99*q+32*edge+22*rib+22*pow(v,5)),
                   base*(47*q+14*edge+12*rib+4*v),
                   base*(157*q+32*edge+22*rib+8*v));
    }
    public static void main(String[] args)throws Exception{
        int n=64;
        var atlas=new BufferedImage(4*n,4*n,BufferedImage.TYPE_INT_RGB);
        for(int i=0;i<16;i++)for(int y=0;y<n;y++)for(int x=0;x<n;x++)
            atlas.setRGB(i%4*n+x,i/4*n+y,dye(i,(x+.5)/n,(y+.5)/n));
        ImageIO.write(atlas,"png",new File("src/main/resources/assets/duskgarden/textures/bloom_atlas.png"));
    }
}
