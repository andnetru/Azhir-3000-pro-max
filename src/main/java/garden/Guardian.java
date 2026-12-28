package garden;

import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.render.*;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import static java.lang.Math.*;

/** The creature and the grounded blossom share a set of tapered, curved surfaces. */
final class Guardian {
    static final Vec3d UP=new Vec3d(0,1,0), EAST=new Vec3d(1,0,0);
    static final double TAU=PI*2;
    static final int BLACK=0x100b1b, WOOD=0x211533, SCALE=0x372057, VIOLET=0x592c96,
        RIDGE=0x7742bb, DEEP=0x210d43, CRACK=0xa429e2, LIGHT=0xff87ff, CORE=0xffedff;
    private static final int[] DETAIL={5,8,12};
    final WorldRenderContext context;
    final Matrix4f matrix;
    final Vec3d cam;
    final float dt;
    final double t;
    final List<Halo> lights=new ArrayList<>();
    final VertexConsumer out;
    record Halo(Vec3d center,double radius,int color,int alpha){}
    int lod=2;
    boolean plate;
    int localLight=0xf000f0;
    Guardian(Matrix4f transform,VertexConsumerProvider buffers){
        context=null; matrix=transform; cam=Vec3d.ZERO; dt=0; t=0; out=null;
        velvet=buffers.getBuffer(RenderLayer.getEntityCutoutNoCull(Garden.id("textures/item/witch_felt.png")));
    }
    Guardian(WorldRenderContext c){
        context=c;
        cam=c.camera().getPos();
        matrix=c.matrixStack().peek().getPositionMatrix();
        dt=c.tickDelta();
        t=(c.world().getTime()%24000+dt)*.05;
        out=c.consumers().getBuffer(RenderLayer.getEntityCutoutNoCull(Garden.id("textures/carapace.png")));
    }
    static int scale(int rgb,double k){
        return ((int)min(255,(rgb>>16&255)*k)<<16)|((int)min(255,(rgb>>8&255)*k)<<8)|(int)min(255,(rgb&255)*k);
    }
    static int mix(int a,int b,double k){
        return ((int)MathHelper.lerp(k,a>>16&255,b>>16&255)<<16)|
               ((int)MathHelper.lerp(k,a>>8&255,b>>8&255)<<8)|(int)MathHelper.lerp(k,a&255,b&255);
    }
    boolean asleep;
    Vec3d stretchOrigin,stretchAxis;
    double surface=Double.NEGATIVE_INFINITY;
    Vec3d stretched(Vec3d v){
        return stretchOrigin==null?v:v.add(stretchAxis.multiply(1.05*v.subtract(stretchOrigin).dotProduct(stretchAxis)));
    }

    // Clip emerging faces instead of stacking submerged surfaces on the ground.
    private record Corner(Vec3d v,int color,float u,float w){}
    private final Corner[] quad=new Corner[4],cut=new Corner[8];
    private int count;
    private void vertex(Vec3d v,int color,float u,float w){
        if(surface==Double.NEGATIVE_INFINITY){emit(v,color,u,w);return;}
        quad[count++]=new Corner(v,color,u,w);
        if(count<4)return;
        count=0;
        int n=0;
        Corner a=quad[3];
        for(Corner b:quad){
            if((a.v.y<surface)!=(b.v.y<surface)){
                double k=(surface-a.v.y)/(b.v.y-a.v.y);
                cut[n++]=new Corner(a.v.lerp(b.v,k),mix(a.color,b.color,k),
                    (float)(a.u+k*(b.u-a.u)),(float)(a.w+k*(b.w-a.w)));
            }
            if(b.v.y>=surface)cut[n++]=b;
            a=b;
        }
        for(int i=1;i+1<n;i+=2){
            emit(cut[0]);emit(cut[i]);emit(cut[i+1]);emit(cut[min(i+2,n-1)]);
        }
    }
    private void emit(Corner c){emit(c.v,c.color,c.u,c.w);}
    private void emit(Vec3d v,int color,float u,float w){
        v=stretched(v);
        if(asleep)color=mix(0x100e20,color,.37);
        u=(plate?.501f:.001f)+.498f*u;
        if(color==CORE){u=.004f;w=.008f;}
        out.vertex(matrix,(float)(v.x-cam.x),(float)(v.y-cam.y),(float)(v.z-cam.z))
            .color((color>>16)&255,(color>>8)&255,color&255,255).texture(u,w)
            .overlay(OverlayTexture.DEFAULT_UV).light(color==CORE?0xf000f0:localLight).normal(0,1,0).next();
    }
    void insect(Swarm e){
        boolean king=e.king();
        double k=king?1.55:.4;
        Vec3d p=e.getLerpedPos(dt).add(0,k*.73,0), f=Vec3d.fromPolar(0,e.getYaw(dt)),r=f.crossProduct(UP);
        Vec3d head=p.add(f.multiply(.45*k)),rear=p.subtract(f.multiply(.7*k)).add(0,-.25*k,0);
        shell(p,r,UP,.35*k,.35*k,.58*k,WOOD);
        shell(rear,r,UP,.31*k,.35*k,.55*k,0x851745);
        shell(head,r,UP,.42*k,.38*k,.37*k,BLACK);
        spike(head,head.add(f.multiply(.64*k)),head.add(f.multiply(1.32*k)).add(0,-.4*k,0),.09*k,0xcebb95);
        for(int side:new int[]{-1,1}){
            Vec3d s=r.multiply(side*k);
            Vec3d eye=head.add(s.multiply(.25)).add(f.multiply(.27*k));
            shell(eye,r,UP,.14*k,.18*k,.1*k,0xff284f);glow(eye,.42*k,0xff3535,171);
            Vec3d wing=p.add(s.multiply(1.2)).subtract(f.multiply(.51*k)).add(0,(.58+.52*sin(t*40+e.getId()))*k,0);
            loft(new Vec3d[]{p,p.lerp(wing,.65),wing},f,.13,6,0xb7d2ef,.07*k,.31*k,0);
            for(int j=-1;j<2;j++){
                Vec3d knee=p.add(s.multiply(.67)).add(f.multiply(.55*k*j));
                Vec3d foot=knee.add(s.multiply(.22)).add(0,-.72*k,0);
                spike(p,knee,foot,.067*k,BLACK);
                if(j==1){
                    line(foot.subtract(f.multiply(.21*k)),foot.add(f.multiply(.22*k)),.06*k,0xf7a345);
                    spike(foot,foot.add(f.multiply(.51*k)),foot.add(f.multiply(.98*k)).add(0,.15*k,0),.118*k,0xe3e6ee);
                }
            }
        }
        if(king){
            Vec3d base=head.add(0,.36*k,0);
            shell(base,r,UP,.36*k,.08*k,.34*k,0xffbf32);
            for(int j=0;j<7;j++){
                Vec3d a=base.add(polar(f,r,j*TAU/7).multiply(.29*k));
                spike(a,a.add(0,.21,0),a.add(0,.56,0),.14,0xffdf59);
            }
        }
    }
    void glow(Vec3d p,double radius,int color,int opacity){
        if(!asleep&&lod>0&&p.y>=surface)lights.add(new Halo(stretched(p),radius,color,opacity));
    }
    void finish(){
        if(!hats.isEmpty()){
            velvet=context.consumers().getBuffer(RenderLayer.getEntityCutoutNoCull(Garden.id("textures/item/witch_felt.png")));
            hats.forEach(Runnable::run);
        }
        drawLights(context,cam,matrix,lights);
    }
    static void drawLights(WorldRenderContext context,Vec3d cam,Matrix4f matrix,List<Halo> lights){
        if(lights.isEmpty())return;
        var buffer=context.consumers().getBuffer(RenderLayer.getEntityTranslucent(Garden.id("textures/radiance.png")));
        var q=context.camera().getRotation();
        Vector3f a=new Vector3f(1,0,0).rotate(q),b=new Vector3f(0,1,0).rotate(q);
        Vec3d right=new Vec3d(a.x,a.y,a.z),up=new Vec3d(b.x,b.y,b.z);
        drawHalos(buffer,cam,matrix,lights,right,up);
    }
    static void drawHalos(VertexConsumer buffer,Vec3d cam,Matrix4f matrix,List<Halo> lights,Vec3d right,Vec3d up){
        for(Halo h:lights){
            if(cam.squaredDistanceTo(h.center)<.04)continue;
            Vec3d center=h.center.subtract(cam);
            for(int j=0;j<4;j++){
                int sx=j==0||j==3?-1:1,sy=j<2?1:-1;
                Vec3d v=center.add(right.multiply(sx*h.radius)).add(up.multiply(sy*h.radius));
                buffer.vertex(matrix,(float)v.x,(float)v.y,(float)v.z)
                  .color((h.color>>16)&255,(h.color>>8)&255,h.color&255,h.alpha).texture(sx>0?1:0,sy>0?0:1)
                  .overlay(OverlayTexture.DEFAULT_UV).light(0xf000f0).normal(0,1,0).next();
            }
        }
    }
    static Vec3d polar(Vec3d x,Vec3d y,double a){return x.multiply(cos(a)).add(y.multiply(sin(a)));}
    static Vec3d curve(Vec3d a,Vec3d b,Vec3d c,Vec3d d,double k){
        double h=1-k;
        return a.multiply(h*h*h).add(b.multiply(3*k*h*h)).add(c.multiply(3*k*k*h)).add(d.multiply(k*k*k));
    }
    // Parallel-transport the section frame to keep the bark from rolling at an elbow.
    void loft(Vec3d[] path,Vec3d axis,double depth,int sides,int color,double... widths){
        Vec3d[] last=new Vec3d[sides],ring=new Vec3d[sides];
        int[] prev=new int[sides],shades=new int[sides];
        boolean armor=color==SCALE||color==WOOD;
        double step=TAU/sides;
        for(int i=0;i<path.length;i++){
            Vec3d dir=path[min(path.length-1,i+1)].subtract(path[max(0,i-1)]).normalize();
            if(dir.lengthSquared()<.1)return;
            if(abs(dir.dotProduct(axis))>.995)axis=abs(dir.y)<.9?UP:EAST;
            Vec3d ortho=dir.crossProduct(axis).normalize();
            axis=ortho.crossProduct(dir);
            double w=widths[i],v=(double)i/(path.length-1);
            for(int j=0;j<sides;j++){
                double a=(j+.37)*step;
                Vec3d outward=polar(axis,ortho,a);
                double lobe=1+.046*sin(3*a+v*1.6)+.036*cos(5*a-v);
                ring[j]=path[i].add(axis.multiply(w*lobe*cos(a))).add(ortho.multiply(w*depth*lobe*sin(a)));
                double high=.88+.48*outward.y+.14*outward.x+.12*outward.z+.18*sin(v*PI);
                if(color==CORE||color==LIGHT||color==CRACK)high=1.48;
                if(armor){
                    double rim=1-pow(abs(outward.dotProduct(cam.subtract(path[i]).normalize())),.5);
                    double light=.59+.43*outward.y+.17*outward.x+.36*rim+.25*sin(PI*v);
                    shades[j]=scale(color==SCALE?0xf9edff:0xb6afd8,max(.29,light));
                }else shades[j]=color==CORE?CORE:scale(color,max(.34,high));
            }
            if(i>0){
                plate=armor;
                float ty=(float)v,by=(float)(i-1)/(path.length-1);
                for(int j=0;j<sides;j++){
                    int k=(j+1)%sides;float u=(float)j/sides,u2=(float)(j+1)/sides;
                    vertex(last[j],prev[j],u,by);vertex(last[k],prev[k],u2,by);
                    vertex(ring[k],shades[k],u2,ty);vertex(ring[j],shades[j],u,ty);
                }
            }
            // Close each non-point end with the exact rim used by the side faces.
            // Opposite winding at the root and tip keeps both caps facing out.
            if(w>0 && (i==0 || i==path.length-1)){
                plate=armor;
                Vec3d center=path[i].add(dir.multiply((i==0?-1:1)*w*.15));
                int tint=armor?scale(color==SCALE?0xf9edff:0xb6afd8,.62):scale(color,.74);
                for(int j=0;j<sides;j++){
                    int next=(j+1)%sides;
                    int a=i==0?next:j,b=i==0?j:next;
                    double u=(a+.37)*step,vv=(b+.37)*step;
                    vertex(ring[a],shades[a],(float)(.5+.45*cos(u)),(float)(.5+.45*sin(u)));
                    vertex(ring[b],shades[b],(float)(.5+.45*cos(vv)),(float)(.5+.45*sin(vv)));
                    vertex(center,tint,.5f,.5f);
                    vertex(center,tint,.5f,.5f);
                }
            }
            plate=false;
            Vec3d[] tmp=last;last=ring;ring=tmp;
            int[] tmpC=prev;prev=shades;shades=tmpC;
        }
    }
    void shell(Vec3d p,Vec3d x,Vec3d y,double w,double h,double d,int color){
        Vec3d a=y.multiply(h);
        loft(new Vec3d[]{p.subtract(a),p.subtract(a.multiply(.72)),p,p.add(a.multiply(.72)),p.add(a)},
            x,d/w,DETAIL[lod],color,0,w*.74,w,w*.72,0);
    }
    void spike(Vec3d a,Vec3d b,Vec3d tip,double w,int color){
        loft(new Vec3d[]{a,b,tip},abs(a.subtract(b).normalize().y)>.85?EAST:UP,1,lod==2?5:3,color,w,w*.64,0);
    }
    void line(Vec3d a,Vec3d b,double w,int color){
        loft(new Vec3d[]{a,b},abs(a.subtract(b).normalize().y)>.85?EAST:UP,1,4,color,w,w);
    }
    // Short, staggered arcs and ballistic splinters, evaluated in render time.
    void burst(Vec3d p,double u,double size){
        if(u<=0||u>=1||lod==0)return;
        double radius=size*(.17+.86*(1-(1-u)*(1-u)));
        double bright=1-u;
        for(int i=0;i<32;i++){
            double a=TAU*i/32;
            Vec3d n=new Vec3d(cos(a),0,sin(a));
            Vec3d at=p.add(n.multiply(radius)).add(0,.044+.023*sin(i*1.7),0);
            if(i%4!=3){
                double b=a+TAU/32;
                line(at,p.add(cos(b)*radius,.046,sin(b)*radius),.019*bright,mix(VIOLET,LIGHT,bright));
            }
            if(i%2==0){
                double phase=i*37.27;
                Vec3d point=p.add(n.multiply(radius*(.79+.31*sin(phase)))).add(0,.04+4*u*(1-u)*size*(.35+.24*cos(phase)),0);
                Vec3d dir=n.multiply(.055).add(0,.15*(1-2*u),0);
                spike(point.subtract(dir),point,point.add(dir),.047*bright,i%6==0?LIGHT:SCALE);
                glow(point,.18*bright,0xc340ff,(int)(199*bright));
            }
        }
        glow(p.add(0,.17,0),size*.86,0xaf26ff,(int)(180*bright));
    }
    void pollen(Vec3d p,double size,int count){
        if(lod==0)return;
        for(int i=0;i<count;i++){
            double k=(t*.57+i*.618)%1, a=i*2.4+t*.84;
            double radius=size*(.52+.40*cos(i*7.9))*(1+.29*k);
            Vec3d q=p.add(radius*cos(a),k*size*.93,radius*sin(a));
            double r=.031*sin(k*PI);
            line(q,q.add(0,r*2.41,0),r*.44,i%3==0?CORE:LIGHT);
            glow(q,.116*sin(k*PI),i%3==0?0xffbc59:0xe050ff,158);
        }
    }

    void petal(Vec3d origin,Vec3d n,Vec3d tangent,Vec3d face,double len,double width,
               double cup,double twist,int base,int edge){
        petal(origin,n,tangent,face,len,width,cup,twist,false,base,edge);
    }
    // A single, double-sided surface per petal with an integral folded edge.
    void branch(Vec3d from,Vec3d dir,Vec3d side,double size){
        Vec3d a=from.add(dir.multiply(.43*size)),b=a.add(dir.multiply(.34*size)).add(side.multiply(.23*size));
        Vec3d end=b.add(dir.multiply(.4*size)).subtract(side.multiply(.09*size));
        loft(new Vec3d[]{from,a,b,end},EAST,1,5,BLACK,.092*size,.064*size,.033*size,0);
        if(lod==0)return;
        Vec3d fork=a.add(dir.multiply(.22*size)).subtract(side.multiply(.18*size));
        spike(a,fork,fork.add(dir.multiply(.15*size)).subtract(side.multiply(.27*size)),.044*size,BLACK);
        spike(b,b.add(side.multiply(.15*size)),b.add(side.multiply(.18*size)).add(dir.multiply(.25*size)),.031*size,BLACK);
    }
    void fissure(Vec3d a,Vec3d b,Vec3d across,double w){
        if(lod==0)return;
        Vec3d[] path=new Vec3d[7];
        for(int j=0;j<=6;j++)path[j]=a.lerp(b,j/6d).add(across.multiply(sin(4.5*j)*w*1.26));
        loft(path,across,.8,4,CRACK,w,w*.87,w*.76,w*.64,w*.53,w*.38,0);
        if(lod==2)spike(path[3],path[3].add(across.multiply(w*2.35)),
            path[3].add(across.multiply(w*3.2)).add(b.subtract(a).multiply(.22)),w*.45,LIGHT);
        glow(a,w*5,0xda30ff,95);
    }

    // Each petal is a cupped double shell, split down the middle by a rib.
    void petal(Vec3d origin,Vec3d n,Vec3d tangent,Vec3d face,double len,double width,
               double cup,double twist,boolean jaw,int base,int edge){
        int steps=lod==2?9:6, cols=lod==2?8:4;
        Vec3d[] last=new Vec3d[cols+1],row=new Vec3d[cols+1];
        int[] old=new int[cols+1],colors=new int[cols+1];
        for(int i=0;i<=steps;i++){
            double k=(double)i/steps;
            double size=width*(.12*(1-k)+pow(max(0,sin(PI*k)),.72)*(.83+.25*k));
            double depth=len*(cup*(.65*k+.35*pow(k,4))+.09*sin(PI*k));
            Vec3d mid=origin.add(n.multiply(len*k)).add(face.multiply(depth)).add(tangent.multiply(twist*k*k));
            for(int j=0;j<=cols;j++){
                double x=2d*j/cols-1,fold=abs(x);
                double height=size*(.5*fold*fold+.055*cos(2*PI*x)+.07*sin(10*k+x));
                row[j]=mid.add(tangent.multiply(x*size)).add(face.multiply(height)).subtract(n.multiply(size*x*x*.24));
                int c=fold>.95?edge:fold>.6?mix(base,edge,.60):fold<.1?mix(base,edge,.36):base;
                if(jaw&&fold<.30&&k<.63)c=mix(c,0xb63af3,.48*(1-k));
                colors[j]=scale(c,.84+.34*sin(PI*k));
            }
            if(i>0){
                float v0=(i-1f)/steps,v1=(float)k;
                for(int j=0;j<cols;j++){
                    float u=(float)j/cols,u2=(j+1f)/cols;
                    vertex(last[j],old[j],u,v0);vertex(last[j+1],old[j+1],u2,v0);
                    vertex(row[j+1],colors[j+1],u2,v1);vertex(row[j],colors[j],u,v1);
                }
                if(jaw&&lod>0)for(int side:new int[]{0,cols}){

                    if(i>=2&&i<=steps-2){
                        Vec3d root=row[side].lerp(row[side==0?1:cols-1],.54);
                        double tooth=(.062+.041*sin(k*PI))*(i%2==0?1:.74);
                        Vec3d tip=root.add(face.multiply(tooth*.82)).add(tangent.multiply(side==0?tooth:-tooth)).subtract(n.multiply(.047));
                        Vec3d bend=root.lerp(tip,.53).add(face.multiply(.024));
                        loft(new Vec3d[]{root,bend,tip},n,.93,5,0xe89c34,.032,.022,0);
                    }
                }
            }
            var prev=last;last=row;row=prev;
            int[] tmp=old;old=colors;colors=tmp;
        }
    }
    void crown(Vec3d center,Vec3d face,Vec3d right,double flare){
        Vec3d up=right.crossProduct(face).normalize();
        Vec3d base=center.subtract(face.multiply(.14));
        shell(base,right,face,.4,.32,.4,DEEP);
        for(int j=0;j<5;j++){
            double a=TAU*j/5+.055;
            Vec3d normal=polar(up,right,a),tangent=polar(right,up,-a);
            Vec3d sep=polar(up,right,a+PI/5);
            double bend=.32+.073*sin(t*2.7+j*1.52)-flare*.20;
            petal(base,sep,polar(right,up,-a-PI/5),face,.795,.211,.35,-.091,false,VIOLET,0x9664d7);
            double len=(j==0?.97:j<2||j==4?.90:.85)+.055*flare;
            petal(center,normal,tangent,face,len,.249,bend,.074,true,0x230746,0x9c4ce8);
        }
        Vec3d core=center.add(face.multiply(.178));
        shell(core,right,face,.249,.064,.249,0xc011e5);
        int segments=lod==2?36:20;
        Vec3d[] spiral=new Vec3d[segments+1];
        double[] radii=new double[segments+1];
        for(int j=0;j<=segments;j++){
            double k=(double)j/segments,phi=k*TAU*1.58+.58*t;
            spiral[j]=core.add(polar(up,right,phi).multiply(.222*k)).add(face.multiply(.102-.037*k*k));
            radii[j]=.029+.011*(1-k);
        }
        loft(spiral,face,1,5,CORE,radii);
        glow(core.add(face.multiply(.075)),.82+flare*.22,0xff0cfb,231);
        glow(core.add(face.multiply(.175)),.35+.024*sin(t*5),0xfff0ff,156);
    }
    void flower(Vec3d p,Vec3d face,Vec3d right,double size){
        Vec3d up=right.crossProduct(face).normalize();
        for(int j=0;j<5;j++){
            double a=TAU*j/5;
            Vec3d n=polar(right,up,a),b=polar(right,up,a+PI/5);
            spike(p,p.add(n.multiply(.56*size)).add(face.multiply(.26*size)),p.add(n.multiply(size)).add(face.multiply(size*.44)),size*.27,0xffdb64);
            spike(p.subtract(face.multiply(.035)),p.add(b.multiply(size*.66)),p.add(b.multiply(size*1.32)).add(face.multiply(size*.25)),size*.37,RIDGE);
        }
        shell(p.add(face.multiply(.047)),right,face,.38*size,.23*size,.38*size,0xfff1a4);
    }
    void tail(Vec3d root,Vec3d f,Vec3d r,double swing,double stride,double lift){
        int count=lod==2?19:11;
        Vec3d[] path=new Vec3d[count];
        double[] radii=new double[count];
        for(int j=0;j<count;j++){
            double k=(double)j/(count-1);
            double sway=1.14*k*k*(2-k)+k*k*(.073*sin(t*1.42-k*3.1)+.044*swing);
            path[j]=root.subtract(f.multiply(k*(2.76+stride*.046))).add(r.multiply(sway))
                .add(0,-.96*sin(PI*k*.70)+k*k*(.13+.059*sin(t*1.8-3*k)+lift*.78),0);
            radii[j]=(.462-.26*k)*(1-pow(k,5))*(1+.06*sin(31*k));
        }
        loft(path,r,.89,DETAIL[lod],SCALE,radii);
        if(lod>0){
            Vec3d[] ridge=new Vec3d[count];
            double[] widths=new double[count];
            for(int j=0;j<count;j++){
                double k=(double)j/(count-1);
                ridge[j]=path[j].add(0,radii[j]*.91,0);
                widths[j]=.026*(1-k*k);
            }
            loft(ridge,r,.78,5,RIDGE,widths);
            fissure(ridge[count-4],ridge[count-2],r,.016);
        }
        for(int i=0;i<4;i++){
            int j=(int)round((count-1)*(.18+i*.185));
            flower(path[j].add(0,radii[j]*.96,0),UP.subtract(f.multiply(.28)).normalize(),r,.235-i*.022);
        }
        int end=count-1;
        spike(path[end-2],path[end-1],path[end].subtract(f.multiply(.13)),.118,CRACK);

        glow(path[end],.32,0xec32ff,144);
        
    }

    void talon(Vec3d base,Vec3d f,Vec3d u,Vec3d s,double size,int j,double spread){
        Vec3d reach=f.add(s.multiply(j*spread));
        Vec3d a=base.add(reach.multiply(.14*size)).add(u.multiply(.10*size));
        Vec3d b=base.add(reach.multiply(.34*size)).add(u.multiply(.018*size));
        Vec3d tip=base.add(reach.multiply(.48*size)).subtract(u.multiply(.19*size));
        loft(new Vec3d[]{base,a,b,tip},s,1.12,6,BLACK,.105*size,.111*size,.068*size,0);
        if(lod>0)spike(a.add(u.multiply(.107*size)),b.add(u.multiply(.056*size)),tip,.026*size,RIDGE);
    }
    void arm(Vec3d shoulder,Vec3d elbow,Vec3d hand,Vec3d f,Vec3d s,Vec3d up,double size,double flex){
        Vec3d h=hand.subtract(elbow).normalize();
        Vec3d outside=s.subtract(h.multiply(h.dotProduct(s))).normalize();
        Vec3d front=outside.crossProduct(h).normalize();
        // Keep the frame on the same side through the overhead strike.
        if(s.dotProduct(f.crossProduct(up))<0)front=front.negate();
        Vec3d rim=elbow.add(h.multiply(.18*size));
        loft(new Vec3d[]{elbow.subtract(h.multiply(.1*size)),elbow,rim,elbow.lerp(hand,.48),elbow.lerp(hand,.85),hand},
            outside,.95,DETAIL[lod],SCALE,.27*size,.469*size,.536*size,.426*size,.326*size,.30*size);
        for(int j=-2;j<=2;j++){
            double angle=j*.56;
            Vec3d normal=polar(front,outside,angle);
            Vec3d a=rim.add(normal.multiply(.51*size));
            Vec3d b=elbow.lerp(hand,.59).add(normal.multiply(.36*size));
            Vec3d c=hand.add(normal.multiply(.30*size));
            Vec3d ridge=b.add(outside.multiply((j<0?-.078:.078)*size));
            if(j!=0)spike(a,ridge,c,.028*size,BLACK);
            if(j==0||j==2){
                Vec3d light=b.add(normal.multiply(.037*size));
                fissure(a.lerp(light,.49),light,outside,.021*size);
                fissure(light,c.add(normal.multiply(.058*size)),outside,.018*size);
                glow(light,.202*size,0x972dff,166);
            }
            if(j==2||j==-2){
                Vec3d thorn=b.add(normal.multiply(.18*size));
                spike(b,thorn,thorn.subtract(h.multiply(.22*size)).add(normal.multiply(.16*size)),.103*size,BLACK);
            }
        }
        shell(hand,s,up,.39*size,.253*size,.39*size,BLACK);
        for(int j=-1;j<=1;j++){
            Vec3d knuckle=hand.add(f.multiply((.244-.036*abs(j))*size)).add(s.multiply(j*.21*size));
            talon(knuckle,f,up,s,size,j,.28+flex*.27);
        }
        Vec3d eye=hand.add(up.multiply(.157*size)).add(f.multiply(.241*size));
        fissure(eye,eye.add(s.multiply(.23*size)).subtract(f.multiply(.1*size)),up,.022*size);
        fissure(eye,eye.subtract(s.multiply(.23*size)).subtract(f.multiply(.1*size)),up,.022*size);
    }
    void claws(Vec3d f,Vec3d r,GardenClient.View v){
        Vec3d up=r.crossProduct(f).normalize();
        localLight=lightAt(cam);
        double wind=wind(v),hit=impact(v);
        for(int side:new int[]{-1,1}){
            double active=v.action==2?.16:v.action==0&&side<0?.12:1;
            Vec3d s=r.multiply(side);
            Vec3d hand=cam.add(f.multiply(.55+active*(hit*.35-wind*.06)))
                .add(s.multiply(.345+active*(wind*.10-hit*.135)))
                .add(up.multiply(-.211+.008*sin(t*3+side)+active*(wind*.32+(v.action==0?.23:-.13)*hit)));
            Vec3d elbow=cam.add(s.multiply(.51)).subtract(up.multiply(.489)).add(f.multiply(.165));
            Vec3d forward=f.multiply(.73).subtract(s.multiply(.53)).add(up.multiply(.43)).normalize();
            Vec3d outer=s.add(f.multiply(.726)).normalize();
            Vec3d localUp=up.subtract(forward.multiply(up.dotProduct(forward))).normalize();
            double wrist=active*(.30*wind-.16*hit);
            arm(elbow,elbow,hand,polar(forward,localUp,wrist),outer,
                polar(localUp,forward,-wrist),.34,active*(wind+hit));
            Vec3d vein=hand.add(localUp.multiply(.083));
            fissure(vein,vein.add(outer.multiply(.091)).subtract(forward.multiply(.048)),localUp,.009);
            glow(vein,.064,0xf447ff,130);
        }
        localLight=0xf000f0;
    }
    int lightAt(Vec3d p){
        return WorldRenderer.getLightmapCoordinates(context.world(),net.minecraft.util.math.BlockPos.ofFloored(p));
    }
    double wind(GardenClient.View v){return Balance.wind(v.action,v.flash-v.elapsed(dt));}
    double impact(GardenClient.View v){return Balance.impact(v.action,v.flash-v.elapsed(dt));}
    void draw(Vec3d p, Vec3d f, Vec3d r, GardenClient.View v, boolean awake, Entity e,double rise){
        double distance=p.squaredDistanceTo(cam);
        if(distance>4096)return;
        lod=distance<169?2:distance<729?1:0;
        localLight=lightAt(p.add(0,1.35,0));
        asleep=!awake;if(v.wide){stretchOrigin=p;stretchAxis=r;}
        // Break through crown first, plant the hands, pull up the hips, unfurl the tail.
        double pull=Balance.ease((rise-.12)/.72);
        double sink=3.26*(1-.35*Balance.ease(rise/.31)-.65*pull);
        double brace=Balance.ease((rise-.13)/.24)*(1-Balance.ease((rise-.64)/.15));
        double heave=sin(PI*Balance.ease((rise-.34)/.59));
        double curl=sin(PI*Balance.ease((rise-.48)/.52));
        if(rise<1){
            surface=p.y;
            p=p.add(0,-sink,0);
        }
        var g=v.gait;
        double stride=awake&&rise==1?Balance.ease(MathHelper.lerp(dt,g.oldWeight,g.weight)):0;
        boolean lazy=v.wide;
        double span=lazy?.84:1.88;
        double phase=MathHelper.lerp(dt,g.previous,g.travel)/span;
        boolean stomp=v.action==2;
        double stompLift=stomp&&awake?wind(v):0;
        double plant=stomp&&awake?impact(v):0;
        Vec3d heading=g.oldHeading.lerp(g.heading,dt);
        double wind=awake&&!stomp?wind(v):0,hit=awake&&!stomp?impact(v):0;
        double swing=sin(TAU*phase)*stride,slam=v.action==0?0:hit;
        double settle=awake&&v.action!=0?sin(PI*Balance.ease((6-v.flash+v.elapsed(dt))/6)):0;
        double breathing=awake?(lazy?.052*sin(t*1.21)-.17:.025*sin(t*1.94))-.044*cos(2*TAU*phase)*stride-.19*plant+.09*stompLift:-.24;
        double stand=awake?pull:0;
        double shift=(lazy?.055:.035)*swing-.145*stompLift;
        double tilt=wind*.43-slam*.30+.41*brace-.17*heave+.053*settle;
        Vec3d hips=p.add(0,1.39+breathing-.32*heave+.18*stand,0).subtract(f.multiply(.50-.38*stand)).add(r.multiply(shift));
        Vec3d arch=p.add(0,1.96+breathing+tilt*.62+.23*stand,0).subtract(f.multiply(.114)).add(r.multiply(shift));
        Vec3d chest=p.add(0,1.75+breathing+tilt+.38*stand,0).add(f.multiply(.384-.34*wind+.15*slam-.10*stand)).add(r.multiply(shift));
        Vec3d neck=chest.add(f.multiply(.46)).add(0,.27+tilt*.31,0);
        loft(new Vec3d[]{hips.subtract(f.multiply(.37)),hips,arch,chest,neck},r,1,DETAIL[lod],WOOD,.05,.54,.67,.67,.287);
        shell(chest.add(0,-.17,0),r,UP,.65,.741,.53,BLACK);
        shell(arch,r,UP,.73,.60,.829,SCALE);
        for(int j=0;j<4;j++){
            double u=(j+.2)/4;
            Vec3d a=hips.lerp(arch,u).subtract(f.multiply(.396-.15*u)).add(0,.395+.20*u,0);
            for(int sign:new int[]{-1,1}){
                Vec3d end=a.add(r.multiply(sign*(.34+.196*u))).add(f.multiply(.28)).add(0,-.14,0);
                loft(new Vec3d[]{a,end.lerp(a,.35).add(0,.087,0),end},f,.72,7,j%2==0?SCALE:WOOD,.143,.198,.013);
            }
        }
        // A raised, forked spine and overlapping scapulae are visible from the chase camera.
        Vec3d high=arch.add(0,.62,0).subtract(f.multiply(.07));
        Vec3d low=hips.subtract(f.multiply(.62)).add(0,.27,0);
        Vec3d middle=arch.subtract(f.multiply(.73)).add(0,.34,0);
        loft(new Vec3d[]{high,middle,low},r,.77,7,BLACK,.055,.092,.032);
        for(int sign:new int[]{-1,1}){
            Vec3d s=r.multiply(sign);
            Vec3d cap=middle.add(s.multiply(.342)).add(f.multiply(.105)).add(0,-.074,0);
            shell(cap,s,UP,.296,.341,.26,0x48216b);
            for(int i=0;i<3;i++){
                Vec3d a=middle.add(s.multiply(.104)).add(0,.104-i*.136,0).subtract(f.multiply(.138));
                Vec3d b=a.add(s.multiply(.28)).subtract(f.multiply(.054)).add(0,.074,0);
                Vec3d c=b.add(s.multiply(.251)).add(f.multiply(.207)).add(0,.17,0);
                spike(a,b,c,.062,i==0?SCALE:WOOD);
                if(i==1)fissure(b.subtract(f.multiply(.039)),a.subtract(f.multiply(.05)),UP,.014);
            }
        }
        branch(middle,UP.subtract(f.multiply(.34)),r,.68);
        tail(hips.subtract(f.multiply(.29)),f,r,swing,stride,wind*.61+hit*.34+2.10*curl);
        for(int j=-1;j<=1;j++){
            Vec3d a=arch.add(r.multiply(j*.122)).add(f.multiply(.08*j)).add(0,.47,0);
            branch(a,UP.add(r.multiply(j*.56)).subtract(f.multiply(.31)),r,.46-.089*abs(j));
        }
        for(int sign:new int[]{-1,1}){
            Vec3d s=r.multiply(sign);
            double rear=phase+(sign<0?.5:0),front=rear+.5;
            // The stance foot travels backwards exactly as far as the body advances.
            double u=rear-floor(rear),flight=max(0,(u-.54)/.46);
            double walking=stride*(1-max(stompLift,plant));
            double step=pow(sin(PI*flight),2)*walking;
            double offset=span*(.27-u+Balance.ease(flight))*walking;
            double reach=sin(TAU*front-.45)*walking;
            double stamp=sign>0?stompLift:0;
            Vec3d haunch=hips.add(s.multiply(.509));
            Vec3d foot=p.add(s.multiply(.703-.185*stand)).subtract(f.multiply(.79-.69*stand))
                .add(heading.multiply(offset)).add(f.multiply(.43*stamp+.26*(sign>0?plant:0)))
                .add(0,.204+(lazy?.135:.35)*step+(lazy?.68:1.04)*stamp,0);
            Vec3d knee=haunch.lerp(foot,.41).add(s.multiply(.108)).add(f.multiply(.44)).add(0,.11*step,0);
            Vec3d hock=foot.lerp(knee,.40).subtract(f.multiply(.35)).add(0,.10-.06*step,0);
            shell(haunch,s,UP,.467,.481,.59,SCALE);
            loft(new Vec3d[]{haunch.add(0,.22,0),haunch,haunch.lerp(knee,.61),knee,hock,foot},
                s,.93,DETAIL[lod],WOOD,.2,.458,.377,.277,.164,.198);
            shell(foot,s,UP,.274,.204,.38,BLACK);
            for(int j=-1;j<=1;j++)talon(foot.add(s.multiply(j*.134)).add(f.multiply(.24)),f,UP,s,.62,j,.25);
            Vec3d hipEye=haunch.add(s.multiply(.425)).add(0,-.06,0);
            fissure(hipEye,hipEye.subtract(f.multiply(.253)).add(0,.21,0),UP,.024);
            Vec3d shoulder=chest.add(s.multiply(.828)).add(0,.10+.064*reach,0).subtract(f.multiply(.083));
            double hang=stand*(lazy?.35:.59)*(1-slam);
            Vec3d hand=p.add(s.multiply(1.015+.12*stompLift)).add(f.multiply(.79+(lazy?.12:.29)*reach))
                .add(0,.241+hang+stand*(.052*reach+.028*sin(t*(lazy?1.26:2.1)+sign))+.16*stompLift-.09*plant,0);
            if(rise<1){
                double place=Balance.ease((rise-.135-sign*.054)/.24);
                hand=hand.add(s.multiply(.34*brace)).add(f.multiply(.45*brace))
                    .add(0,sink*place+.33*sin(PI*place),0);
            }
            double sidePower=v.action==0&&sign<0?.10:v.action==2&&sign<0?.43:1;
            hand=hand.add(0,sidePower*wind*(v.action==0?1.39:2.73),0).add(s.multiply(.41*wind*sidePower));
            if(v.action==0)hand=hand.add(f.multiply(1.71*hit*sidePower)).add(0,1.10*hit*sidePower,0).subtract(s.multiply(.64*hit*sidePower));
            else hand=hand.add(f.multiply(.72*hit*sidePower));
            // Arc over the shoulder, then drive forward on the damage frame.
            double arc=wind*hit*4*sidePower;
            hand=hand.add(f.multiply(.54*arc-.18*wind*sidePower))
                .add(s.multiply(.18*arc)).add(0,.14*arc,0);
            Vec3d elbow=shoulder.lerp(hand,.49).add(s.multiply(.235+.23*wind*sidePower))
                .subtract(f.multiply(.248+.13*reach)).add(0,.134+.11*reach,0);
            loft(new Vec3d[]{shoulder,shoulder.lerp(elbow,.43),elbow},s,.98,DETAIL[lod],WOOD,.473,.411,.27);
            // Single swept shoulder guard. Its lower edge overlaps the upper arm.
            Vec3d axis=elbow.subtract(shoulder).normalize();
            Vec3d cap=shoulder.subtract(axis.multiply(.38)).add(s.multiply(.059));
            Vec3d hem=shoulder.lerp(elbow,.65).add(f.multiply(.034));
            loft(new Vec3d[]{cap.subtract(axis.multiply(.13)),cap,shoulder,shoulder.lerp(hem,.63),hem,hem.add(axis.multiply(.09))},
                s,.98,DETAIL[lod],SCALE,.04,.353,.557,.54,.456,.35);
            Vec3d rune=shoulder.lerp(hem,.57).add(f.multiply(.526));
            for(int j:new int[]{-1,1}){
                Vec3d tip=rune.add(s.multiply(j*.359)).add(0,.127,0).subtract(f.multiply(.12));
                fissure(rune,tip,UP,.043);

                Vec3d edge=shoulder.add(s.multiply(.50)).add(f.multiply(.18*j));
                spike(edge,edge.add(s.multiply(.099)).add(0,.17,0),edge.add(s.multiply(.20)).add(0,.42,0).subtract(f.multiply(.18)),.109,WOOD);
            }
            glow(rune,.26,0xc338ff,130);
            if(rise<1)burst(new Vec3d(hand.x,surface,hand.z),(rise-.36-sign*.054)/.24,1.19);
            if(awake&&hit>.1)glow(hand.add(f.multiply(.34)),.69*hit,0xff51ff,196);
            branch(shoulder.add(s.multiply(.33)).add(0,.11,0),s.add(0,.13,0).subtract(f.multiply(.21)),UP,.617);
            branch(shoulder.add(0,.22,0),s.multiply(.44).add(0,.97,0),s,.578);
            flower(shoulder.add(0,.485,0),UP,s,.123);
            double wrist=sidePower*((v.action==0?.34:.69)*wind-.19*arc-(v.action==0?.13:0)*hit)+reach*.12;
            Vec3d fingers=polar(f,UP,wrist);
            Vec3d palm=polar(UP,f,-wrist);
            arm(shoulder,elbow,hand,fingers,s,palm,1,sidePower*(wind+hit));
            Vec3d rib=chest.add(s.multiply(.326)).add(f.multiply(.427)).add(0,-.40,0);
            fissure(rib,rib.add(s.multiply(.21)).add(0,.29,0),s,.019);
        }
        double look=awake&&e!=null?MathHelper.clamp(e.getPitch(dt)*PI/180,-.6,.6):.42;
        Vec3d face=f.add(0,-look*.42*pull+tilt*.51+.33*brace+.025*sin(t*2),0).normalize();
        Vec3d head=neck.add(face.multiply(.43));
        loft(new Vec3d[]{chest,neck,head},r,1,DETAIL[lod],DEEP,.38,.284,.23);
        for(int j:new int[]{-1,1}){
            Vec3d base=neck.add(r.multiply(j*.31));
            spike(base,base.add(r.multiply(j*.41)).add(0,.49,0),base.add(r.multiply(j*.64)).add(0,.924,0).subtract(f.multiply(.2)),.114,BLACK);
        }
        crown(head,face,r,wind+hit);
        if(awake&&rise<1){
            Vec3d ground=new Vec3d(p.x,surface,p.z);
            burst(ground,(rise-.12)/.43,1.98);
            burst(ground,(rise-.69)/.31,2.38);
            pollen(ground,2.21,29);
        }
        if(awake&&lod>0){
            Vec3d core=head.add(face.multiply(.31));
            glow(core,.48+.045*sin(t*4.8),0xd301ff,135);
            
            if(rise==1)pollen(arch.add(0,.27,0),.78,7);
            double beatTime=Balance.ease((10-(v.flash-v.elapsed(dt)))/10);
            if(v.action==1&&beatTime>0&&beatTime<1)burst(p,beatTime,4.8);
        }
        stretchOrigin=null;
        surface=Double.NEGATIVE_INFINITY;
        localLight=0xf000f0;
        asleep=false;
        lod=2;
    }

    // Both the tip and its light use the raised centre vertex on the outer petal.
    static Vec3d socket(Vec3d p,Vec3d direction){
        double k=7d/9;
        double bulge=.478*(.12*(1-k)+pow(sin(PI*k),.72)*(.83+.25*k))*(.05+.07*sin(k));
        double height=.026+2.21*(.061*(.65*k+.35*pow(k,4))+.09*sin(PI*k))+bulge;
        return p.add(direction.multiply(2.21*k)).add(0,height,0);
    }

    // The same four curves and taper run through idle, reach, grounding and release.
    void tendrils(Vec3d p,float yaw,double bend,Entity e,GardenClient.View v,Vec3d victim,boolean first){
        double dist=p.squaredDistanceTo(cam);
        if(dist>9216)return;
        Vec3d f=Vec3d.fromPolar(0,yaw),r=f.crossProduct(UP);
        boolean live=v!=null&&v.cast==0&&v.returning==0;
        double crouch=live&&e.isInSneakingPose()?1:0;
        double run=live&&e instanceof LivingEntity le?min(1,le.limbAnimator.getSpeed(dt)):0;
        Vec3d hip=p.add(0,Balance.hipHeight(bend)-.22*crouch,0).subtract(f.multiply(Balance.hipBack(bend)));
        Vec3d back=hip.add(f.multiply(-.155-.13*crouch+.035*bend));
        int n=dist<256?22:dist<900?14:10;
        for(int side:new int[]{-1,1})for(int row=0;row<2;row++){
            boolean upper=row==0;
            Vec3d s=r.multiply(side);
            boolean lazy=live&&v.wide;
            double phase=(lazy?1.04:2.46)*t+side*1.13+row*2.03;
            double lag=lazy?.22+.045*cos(phase):.0;
            double wave=sin(phase),curl=cos(phase*.89);
            double h=upper?.575:.303;
            Vec3d root=back.add(s.multiply(.154)).add(f.multiply(h*sin(Balance.lean(bend)))).add(0,h*cos(Balance.lean(bend))+.072*bend,0);
            double reach=(upper?1.83:1.99)+.11*wave-.25*run;
            double trail=(upper?.58:1.23)+.14*curl+.74*run+lag;
            double dip=(upper?-.045:-.16)+(lazy?.096:.143)*wave-lag;
            Vec3d b=root.add(s.multiply(.62)).subtract(f.multiply(trail+.29)).add(0,dip-.107,0);
            Vec3d mid=p.add(s.multiply(reach)).subtract(f.multiply(trail)).add(0,root.y-p.y+dip,0);
            Vec3d tangent=s.multiply(.24+.09*curl).add(f.multiply(.45)).add(0,.049+.08*curl,0);
            Vec3d c=mid.add(s.multiply(.15)).add(f.multiply(1.09-.43*run)).add(0,.19+.14*wave,0);
            Vec3d tip=mid.subtract(s.multiply(.72+.18*curl-.43*run)).add(f.multiply(1.19+.23*wave-.77*run)).add(0,(upper?.26:-.085)+.16*curl,0);

            if(bend>0){
                double direction=upper?1:-1;
                double spread=sin(PI*bend);
                Vec3d radial=s.multiply(sin(.30*PI)).add(f.multiply(direction*cos(.30*PI)));
                Vec3d contact=socket(p,radial).add(radial.multiply(1.19*spread));
                Vec3d arch=p.add(s.multiply(1.59+.42*spread)).add(f.multiply(direction*.82)).add(0,(upper?1.19:.97)+.39*spread,0);
                b=b.lerp(root.add(s.multiply(.63)).add(f.multiply(direction*.31)).add(0,.34,0),bend);
                mid=mid.lerp(arch,bend);
                tangent=tangent.lerp(s.multiply(.42).add(f.multiply(direction*.29)).add(0,-.18,0),bend);
                c=c.lerp(contact.add(radial.multiply(.43)).add(0,.36+.4*spread,0),bend);
                tip=tip.lerp(contact,bend).add(s.multiply(.53*spread)).add(0,.68*spread,0);
            }
            boolean shooting=live&&side>0&&upper&&v.castPoint!=null;
            boolean releasing=live&&side>0&&upper&&!shooting&&victim==null&&v.releasePoint!=null;
            boolean grab=live&&side>0&&upper&&(shooting||releasing||victim!=null||v.aim>0);
            boolean active=live&&side>0&&v.flash>0&&(upper||v.action==0)&&v.action>=0&&v.action<=2;
            if(first&&!active&&!grab)continue;
            double weight=0;
            Vec3d target=tip,control=c,launch=b;
            if(grab){
                Vec3d eye=e.getCameraPosVec(dt),look=e.getRotationVec(dt);
                Vec3d ready=eye.add(look.multiply(1.65)).add(s.multiply(.61));
                double age=shooting?Balance.CAST_TICKS-v.castTicks+v.elapsed(dt):0;
                double travel=shooting?Balance.castExtension(age):0;
                if(victim!=null){
                    target=ready.lerp(victim,shooting?Balance.ease(age/3):1);
                    weight=1;
                }else if(releasing){
                    double k=Balance.ease((v.releaseAge+v.elapsed(dt))/6);
                    target=v.releasePoint.lerp(ready,k);
                    weight=1-k;
                }else if(shooting){
                    target=ready.lerp(v.castPoint,travel);
                    weight=1-Balance.ease((age-7)/5);
                }else{
                    target=ready;
                    weight=Balance.ease((v.aim+v.elapsed(dt))/5);
                }
                Vec3d ray=target.subtract(eye);
                double len=ray.length();
                Vec3d dir=ray.normalize();
                double arc=min(1,len/1.6);
                launch=root.add(s.multiply(.98)).add(dir.multiply(len*.24)).add(0,-.12,0);
                control=target.subtract(dir.multiply(len*.26)).add(s.multiply(.43*arc))
                    .add(0,.17*arc*sin(PI*travel),0);
            }else if(active){
                double left=v.flash-v.elapsed(dt);
                double duration=v.action==0?10:v.action==1?21:20;
                Vec3d look=e.getRotationVec(dt),eye=e.getCameraPosVec(dt);
                double progress=duration-left;
                double prep=v.action==0?4:8;
                double draw=Balance.ease(progress/prep);
                weight=(lazy?draw*draw:draw)*Balance.ease(left/(v.action==0?6:4));
                // Gather the tips back, then snap them forward without changing hit timing.
                double recoil=sin(PI*draw)*(lazy?.21:.46);
                tip=tip.subtract(look.multiply(recoil)).add(s.multiply(recoil*.45));
                c=c.subtract(look.multiply(recoil*.62));
                target=eye.add(look.multiply(v.action==0?3.9:v.action==1?1.28:1.12))
                    .add(s.multiply(v.action==0?.03:v.action==1?.86:1.24))
                    .add(0,v.action==1?-1.08:v.action==2?.62:0,0);
                control=target.add(s.multiply(.51)).subtract(look.multiply(1.12)).add(0,v.action==1?.62:0,0);
            }
            Vec3d[] path=new Vec3d[n+1];
            double[] widths=new double[n+1];
            for(int j=0;j<=n;j++){
                double u=(double)j/n;
                Vec3d q=u<=.5?curve(root,b,mid.subtract(tangent),mid,u*2):curve(mid,mid.add(tangent),c,tip,u*2-1);
                if(weight>0)q=q.lerp(curve(root,launch,control,target,u),weight);
                path[j]=q;
                widths[j]=.123*(1-.35*u-.65*pow(u,grab?5:2.4));
            }
            loft(path,UP,.96,dist<256?8:5,0x100b1b,widths);

        }
    }

    private final List<Runnable> hats=new ArrayList<>();
    private VertexConsumer velvet;
    void cloth(Vec3d v,float u,int y,int c){
        velvet.vertex(matrix,(float)(v.x-cam.x),(float)(v.y-cam.y),(float)(v.z-cam.z))
            .color(c,c,c,255).texture(u,y/256f).overlay(OverlayTexture.DEFAULT_UV)
            .light(0xf000f0).normal(0,1,0).next();
    }
    void feltPanel(Vec3d[] a,Vec3d[] b,int i,int n,int from,int to,double shade){
        int c=(int)min(255,255*shade);
        float u=(i-1f)/n,v=i/(float)n;
        cloth(a[i-1],u,from,c);cloth(a[i],v,from,c);
        cloth(b[i],v,to,c);cloth(b[i-1],u,to,c);
    }
    void equippedHat(VertexConsumerProvider buffers){
        hatShape(new Vec3d(0,.187,0),new Vec3d(0,0,-1),EAST,UP,1);
        // Keep the same luminous eyes and mouth facing the camera as the head turns.
        Matrix4f inverse=new Matrix4f(matrix).invert();
        Vector3f a=inverse.transformDirection(new Vector3f(1,0,0)).normalize();
        Vector3f b=inverse.transformDirection(new Vector3f(0,1,0)).normalize();
        var layer=RenderLayer.getEntityTranslucent(Garden.id("textures/radiance.png"));
        drawHalos(buffers.getBuffer(layer),cam,matrix,lights,new Vec3d(a.x,a.y,a.z),new Vec3d(b.x,b.y,b.z));
    }
    void ritualHat(Vec3d p, Vec3d f, Vec3d r,double k){
        double size=1;
        if(size<.01)return;
        double bow=Balance.bow(k),lean=Balance.lean(k);
        Vec3d head=p.add(0,Balance.hipHeight(k)+.75*cos(lean),0).add(f.multiply(.75*sin(lean)-Balance.hipBack(k)));
        Vec3d axis=UP.multiply(cos(bow)).add(f.multiply(sin(bow)));
        Vec3d top=head.add(axis.multiply(.437));
        double angle=bow*.62;
        Vec3d front=f.multiply(cos(angle)).subtract(UP.multiply(sin(angle)));
        Vec3d up=UP.multiply(cos(angle)).add(f.multiply(sin(angle)));
        hatShape(top,front,r,up,size);
    }
    void hatShape(Vec3d top,Vec3d front,Vec3d r,Vec3d up,double size){
        int n=top.squaredDistanceTo(cam)>289?24:48;
        Vec3d[] last=null;
        double[] radii={.256,.38,.53,.72,.865,.904,.902,.86,.72,.52,.33};
        double[] heights={-.039,-.012,-.048,-.073,-.064,-.048,-.071,-.09,-.103,-.081,-.067};
        int[] brim={145,152,160,174,186,191,195,202,222,238,254};
        for(int j=0;j<radii.length;j++){
            Vec3d[] ring=new Vec3d[n+1];
            for(int i=0;i<=n;i++){
                double a=TAU*i/n-PI,rad=radii[j],edge=pow(rad/.904,2.1);
                double lift=edge*(.083*sin(3*a+.76)-.059*cos(2*a-.22)+.035*sin(a*5-.86));
                double width=rad*(1+edge*(.036*cos(3*a)+.027*sin(5*a-.37)));
                ring[i]=top.add(front.multiply(cos(a)*width*.9*size)).add(r.multiply(sin(a)*width*1.07*size))
                    .add(up.multiply((heights[j]+lift)*size));
                if(i==0||j==0)continue;
                double light=.90+.19*cos(2*a-.23)+.09*sin(5*a);
                feltPanel(last,ring,i,n,brim[j-1],brim[j],light);
            }
            last=ring;
        }
        // Curved crown with a folded point. Rows are height, offset, radius, and tilt.
        double[][] rows={
          {-.068,0,.379,0},{.012,0,.385,0},{.071,0,.359,0},
          {.098,0,.353,0},{.215,-.005,.308,0},{.345,-.022,.259,0},
          {.453,-.031,.212,0},{.556,-.026,.166,.14},
          {.644,.019,.137,.45},{.697,.102,.107,1.14},
          {.694,.197,.089,1.7},{.649,.288,.070,2.04},
          {.594,.383,.054,2.0},{.564,.471,.034,1.59},
          {.573,.535,.017,1.16},{.607,.593,.001,.89}};
        int[] crown={137,126,119,115,100,84,70,57,46,36,29,23,17,12,8,2};
        last=null;
        for(int j=0;j<rows.length;j++){
            var row=rows[j];Vec3d[] ring=new Vec3d[n+1];
            Vec3d center=top.add(up.multiply(row[0]*size)).add(r.multiply(row[1]*size));
            Vec3d right=r.multiply(cos(row[3])).subtract(up.multiply(sin(row[3])));
            for(int i=0;i<=n;i++){
                double a=TAU*i/n-PI,wrinkle=1+.027*sin(a*5+.68*j)+.018*cos(a*3-.19*j);
                ring[i]=center.add(polar(front,right,a).multiply(size*row[2]*wrinkle));
                if(j==0||i==0)continue;
                double light=.90+.19*sin(a*2+.4)+.11*sin(5*a+.6*j)+.13*cos(a*3);
                feltPanel(last,ring,i,n,crown[j-1],crown[j],light);
            }
            last=ring;
        }

        for(int side:new int[]{-1,1})
            glow(top.add(front.multiply(.263*size)).add(up.multiply(.344*size)).add(r.multiply(side*.126*size)),.34*size,0xc500ff,183);
        glow(top.add(front.multiply(.375*size)).add(up.multiply(.164*size)),.43*size,0xf40aff,164);
    }

    void roots(Vec3d p,float yaw,double k,boolean show,boolean wearingHat){
        Vec3d f=Vec3d.fromPolar(0,yaw),r=f.crossProduct(UP);
        int level=lod;lod=p.squaredDistanceTo(cam)>289?0:1;
        localLight=WorldRenderer.getLightmapCoordinates(context.world(),net.minecraft.util.math.BlockPos.ofFloored(p.add(0,.44,0)));
        double open=Balance.ease(k*1.17);
        if(open>.001){
            Vec3d base=p.add(0,.026,0);
            for(int j=0;j<20;j++){
                double a=TAU*(j+1)/20;
                Vec3d n=polar(f,r,a),tangent=polar(r,f,-a);
                boolean outer=j%2==0;
                double length=(outer?2.21:1.66)*open;
                petal(base,n,tangent,UP,length,(outer?.478:.372)*open,
                    (outer?.061:.148)+.40*(1-open),.136*open,outer?DEEP:0x341766,outer?0x6034a2:0x9951de);
                if(!outer){
                    Vec3d a0=base.add(n.multiply(.29*open)).add(0,.068,0);
                    Vec3d a1=base.add(n.multiply(.54*open)).add(0,.151,0);
                    spike(a0,a1,base.add(n.multiply(.80*open)).add(0,.197,0),.044*open,0xe49634);
                    glow(a1,.18,0xff9632,123);
                }
            }
        }
        if(open>.001){
            if(k>.94)pollen(p.add(0,.14,0),1.71,17);
            for(int i=0;i<10;i++){
                double a=TAU*(i+.5)/10;
                Vec3d n=polar(f,r,a),tangent=polar(r,f,-a);
                Vec3d from=p.add(n.multiply(.30*open)).add(0,.164,0);
                Vec3d to=p.lerp(socket(p,n),open);
                Vec3d mid=from.lerp(to,.53).add(0,.101,0);
                spike(from,mid,to,.026*open,i%5==1||i%5==3?0xffba39:VIOLET);
                petal(p.add(0,.042,0),n,tangent,UP,.81*open,.277*open,.14,.088,DEEP,RIDGE);
                if((i%5==1||i%5==3)&&k>.96){
                    double phase=(t*.94+i*.26)%1;
                    Vec3d spark=to.lerp(from,phase).add(0,.113*sin(PI*phase)+.014,0);
                    glow(to,.39+.075*sin(t*4.7),0xf039ff,211);
                    shell(to,tangent,UP,.064,.043,.058,CORE);
                    spike(spark.add(n.multiply(.166)),spark,spark.subtract(n.multiply(.111)),.025,0xffcb57);
                    glow(spark,.17,0xff950c,187);
                }
            }
        }
        if(show&&wearingHat)hats.add(()->ritualHat(p,f,r,k));
        if(show)tendrils(p,yaw,k,null,null,null,false);
        localLight=0xf000f0;
        lod=level;
    }
}





