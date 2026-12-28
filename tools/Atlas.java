import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;

// Review sheet of the mod's texture files. The game applies tint and mesh UVs at render time.
class Atlas {
    static final String dir="src/main/resources/assets/duskgarden/textures/";
    static final BufferedImage page=new BufferedImage(1320,1550,BufferedImage.TYPE_INT_RGB);
    static final Graphics2D g=page.createGraphics();
    static void label(int x,int y,String s,int size,int rgb,boolean centered){
        g.setFont(new Font("Segoe UI",Font.BOLD,size));
        g.setColor(new Color(rgb));
        g.drawString(s,x-(centered?g.getFontMetrics().stringWidth(s)/2:0),y);
    }
    static void sample(String name,int x,int y,int w,int h)throws Exception{
        BufferedImage im=ImageIO.read(new File(dir+name+".png"));
        double zoom=Math.min((double)w/im.getWidth(),(double)h/im.getHeight());
        if(zoom>=1)zoom=Math.floor(zoom);
        int a=(int)(zoom*im.getWidth()),b=(int)(zoom*im.getHeight());
        g.drawImage(im,x+(w-a)/2,y+(h-b)/2,a,b,null);
    }
    public static void main(String[] args)throws Exception{
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        g.setColor(new Color(0x100e19));g.fillRect(0,0,1320,1550);
        label(34,58,"Лозы   /   Текстуры",38,0xf6efff,false);
        label(1030,54,"1.7.0-r3    •    1.20.4",23,0xba9dff,false);
        String[] files=("item/nightbloom item/petals item/dusk_sapling block/dusk_leaves block/dusk_log block/dusk_moss "
            +"item/pruner item/water_can item/activator item/deactivator item/essence mob_effect/ward "
            +"block/swarm_altar block/sealed item/gold_key item/swarm_charm item/royal_sting item/dagger "
            +"item/death_apple item/death_sword item/azhir_hat item/burger item/lure item/wing "
            +"item/carton item/large_carton item/half_carton item/wing_bucket item/wing_carton item/feast "
            +"bloom_atlas item/witch_felt sentinel radiance hearts palette").split(" ");
        String[] names=("Ночноцвет|Лепестки|Саженец|Крона|Ствол|Мох|Секатор|Лейка|Активатор|Деактиватор|Сгусток магии|Защита|Алтарь|Печать|Ключ|Талисман|Жало|Кинжал|Яблоко смерти|Меч смерти|Шляпа Ажира|Бургер|Удочка|Крылышко|Ведёрко|Большое|Половина|Ведро KFC|Ведёрко KFC|Пир|Растения|Ткань шляпы|Голем|Свечение|Здоровье|Цвета моделей").split("[|]");
        for(int i=0;i<files.length;i++){
            int x=32+(i%6)*210,y=92+(i/6)*211;
            g.setColor(new Color(i>=30?0x28213e:0x211d30));g.fillRoundRect(x,y,198,199,18,18);
            if(files[i].equals("palette")){
                for(int j=0;j<15;j++)sample("block/paint"+j,x+24+30*(j%5),y+40+30*(j/5),28,28);
            } else sample(files[i],x+19,y+8,160,154);
            label(x+99,y+181,names[i],19,0xf0edf9,true);
        }
        label(36,1394,"Способности",24,0xc0adff,false);
        sample("glyphs",34,1410,1252,104);
        g.dispose();
        ImageIO.write(page,"png",new File(args[0]));
    }
}
