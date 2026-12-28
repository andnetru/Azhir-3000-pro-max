import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;
import static java.lang.Math.*;

// Periodic grain, a ridged fracture field and deep violet subsurface light.
// Run from the project root using java tools/Carapace.java.
class Carapace {
    static double rand(int x,int y){
        int n=(x*12731+y*39847)^9437657;
        n=(n^(n>>>16))*0x7feb352d;
        n=(n^(n>>>15))*0x846ca68b;
        return ((n^(n>>>16))&0x7fffffff)/2147483648.;
    }
    static double lerp(double x,double a,double b){return a+x*(b-a);}
    static double fade(double x){return x*x*(3-2*x);}
    static double n(double u,double v,int a,int b){
        double x=u*a,y=v*b;
        int i=(int)floor(x),j=(int)floor(y);
        double h=fade(x-i),k=fade(y-j);
        int l=floorMod(i,a),r=(l+1)%a;
        return lerp(k,lerp(h,rand(l,j),rand(r,j)),lerp(h,rand(l,j+1),rand(r,j+1)));
    }
    static int c(double a){return (int)max(0,min(255,a));}
    static int rgb(double r,double g,double b){return c(r)*65536+c(g)*256+c(b);}
    public static void main(String[] args)throws Exception{
        BufferedImage atlas=new BufferedImage(1024,512,BufferedImage.TYPE_INT_RGB);
        for(int x=0;x<512;x++)for(int y=0;y<512;y++){
            double u=x/512.,v=y/512., speck=rand(x,y)-.5;
            double flow=u+.095*n(u,v,4,3)+.032*n(u,v,9,5)+.011*n(u,v,26,12)+.004*n(u,v,48,20);
            double grain=n(flow,v,32,5)*.49+n(flow,v,87,9)*.36+n(flow,v,185,19)*.15;
            int neutral=c(162+108*grain+12*speck);
            atlas.setRGB(x,y, x<9&&y<9?0xffffff:neutral*65793);
            double cell=n(flow,v+1,11,5), veins=n(flow,v+2,4,4);
            double d=abs(veins-.52+.15*(cell-.5)+.035*(grain-.5));
            double cut=exp(-d*51), glow=exp(-d*14), edge=exp(-abs(d-.037)*99);
            double fire=pow(n(flow,v,9,7),2)*(.6+.65*cell);
            double seam=fire*(1.60*pow(cut,2)+.48*glow);
            double tone=(.46*grain+.39*cell+.15*n(flow,v,23,11));
            double mass=pow(tone,1.9)*(1-.91*glow)+.15*edge+.022*speck;
            double blue=pow(n(flow,v,6,2),2);
            atlas.setRGB(512+x,y,rgb(9+126*mass+138*seam,5+54*mass+33*seam+18*blue,21+180*mass+245*seam+24*blue));
        }
        ImageIO.write(atlas,"png",new File("src/main/resources/assets/duskgarden/textures/carapace.png"));
    }
}