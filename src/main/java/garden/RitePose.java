package garden;

import java.util.*;
import net.minecraft.util.Arm;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.*;
import net.minecraft.client.render.entity.model.*;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.*;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import static java.lang.Math.*;

/** Local pose space is left, up, forward. Only render transforms change. */
final class RitePose {
    private static final Map<Boolean,PlayerEntityModel<AbstractClientPlayerEntity>> bodies=new HashMap<>();
    private static final RenderLayer SIGN=RenderLayer.getEntityTranslucent(Garden.id("textures/ritual.png"));
    static Vec3d xyz(double x,double y,double z){return new Vec3d(x,y,z);}
    static double step(double t,double a,double b){
        double u=max(0,min(1,(t-a)/(b-a)));return u*u*(3-2*u);
    }
    static double kneel(double t){return step(t,1,5)*(1-step(t,28,Rituals.END));}
    static double side(double t){
        return step(t,Rituals.CENTER+4,Rituals.LEFT-1)-2*step(t,Rituals.LEFT+.45,Rituals.RIGHT-.45);
    }
    static double beat(double t,int impact,double wind,double hold,double recovery){
        return step(t,impact-wind,impact)*(1-step(t,impact+hold,impact+hold+recovery));
    }
    static double blow(double t){
        return beat(t,Rituals.CENTER,3,3,3)+beat(t,Rituals.LEFT,2,.4,1.6)+beat(t,Rituals.RIGHT,2,1,3);
    }
    static double lift(double t){
        return step(t,2,7)*(1-step(t,9,Rituals.CENTER))+.37*step(t,15,19)*(1-step(t,20,Rituals.LEFT));
    }
    static double thrust(double t){return step(t,1,4)*(1-step(t,5,9));}
    static void firstPerson(MatrixStack ms,int hand){
        var client=GardenClient.mc();
        if(client.player==null)return;
        var v=RiteClient.views.get(client.player.getId());
        if(v==null)return;
        double dt=v.elapsed(client.getTickDelta());
        if(v.etch>0){
            double t=v.etch+dt,k=kneel(t),hit=blow(t);
            ms.translate(-hand*k*(.4+.24*side(t)),k*(.49+.26*lift(t)-.29*hit),-.19*k);
            ms.multiply(RotationAxis.POSITIVE_X.rotationDegrees((float)(-k*(117+42*hit-32*lift(t)))));
        }else if(v.slash>0){
            double t=9-v.slash+dt,h=thrust(t);
            ms.translate(hand*(-.32*h+.09*sin(t*.48)),.14*h,-.46*h);
            ms.multiply(RotationAxis.POSITIVE_X.rotationDegrees((float)(-76*h)));
        }else if(v.praying)ms.translate(-hand*.32,.09,-.08);
        else if(v.stealth>0)ms.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(hand*24));
    }

    static void mark(WorldRenderContext c,RiteClient v){
        if(v.seal==null)return;
        var pos=v.seal;
        Vec3d p=Vec3d.ofBottomCenter(pos).subtract(c.camera().getPos());
        if(p.lengthSquared()>4096)return;
        var ms=c.matrixStack();
        ms.push();ms.translate(p.x,p.y+.014,p.z);
        ms.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-v.heading));
        double t=v.etch>0?v.etch+v.elapsed(c.tickDelta()):100;
        double pulse=beat(t,Rituals.CENTER,1,.6,5)+.52*(beat(t,Rituals.LEFT,1,.35,3)+beat(t,Rituals.RIGHT,1,.35,4));
        double base=.51+.04*sin((c.world().getTime()%24000+c.tickDelta())*.12);
        var out=c.consumers().getBuffer(SIGN);
        layer(ms,out,2,.59+.18*pulse+.004*v.flash,min(1,base+.6*pulse+.025*v.flash));
        wave(ms,out,t-Rituals.CENTER,8,1.16);
        wave(ms,out,t-Rituals.LEFT,4,.83);
        wave(ms,out,t-Rituals.RIGHT,7,1.0);
        ms.pop();
    }
    static void wave(MatrixStack ms,VertexConsumer out,double age,double duration,double radius){
        if(age<0||age>=duration)return;
        double u=age/duration;
        ms.push();
        ms.translate(0,.006,0);
        ms.multiply(RotationAxis.POSITIVE_Y.rotation((float)(u*1.72)));
        layer(ms,out,0,radius*(.42+.64*(1-pow(1-u,3))),1-u*u);
        ms.translate(0,.004,0);
        ms.multiply(RotationAxis.POSITIVE_Y.rotation((float)(-3.1*u)));
        layer(ms,out,1,radius*(.5+.55*u),.88*(1-u));
        ms.pop();
    }
    static void layer(MatrixStack ms,VertexConsumer out,int frame,double radius,double opacity){
        float size=(float)radius;
        var mat=ms.peek().getPositionMatrix();
        for(int j=0;j<4;j++){
            boolean right=j==1||j==2,far=j<2;
            out.vertex(mat,right?size:-size,0,far?size:-size).color(255,255,255,(int)(255*opacity))
               .texture((frame+(right?.998f:.002f))/3,far?0:1).overlay(OverlayTexture.DEFAULT_UV)
               .light(0xf000f0).normal(0,1,0).next();
        }
    }

    final MatrixStack ms;
    final VertexConsumer out;
    final int light;
    final float alpha;
    final PlayerEntityModel<AbstractClientPlayerEntity> model;
    final boolean slim;
    RitePose(WorldRenderContext c,AbstractClientPlayerEntity p,float opacity){
        ms=c.matrixStack();alpha=opacity;
        var skin=p.getSkinTextures();
        slim=skin.model()==net.minecraft.client.util.SkinTextures.Model.SLIM;
        var layer=slim?EntityModelLayers.PLAYER_SLIM:EntityModelLayers.PLAYER;
        model=bodies.computeIfAbsent(slim,k->new PlayerEntityModel<>(GardenClient.mc().getEntityModelLoader().getModelPart(layer),k));
        out=c.consumers().getBuffer(RenderLayer.getEntityTranslucent(skin.texture()));
        light=WorldRenderer.getLightmapCoordinates(c.world(),p.getBlockPos().up());
    }
    void render(ModelPart part,ModelPart jacket){
        jacket.copyTransform(part);
        part.render(ms,out,light,OverlayTexture.DEFAULT_UV,1,1,1,alpha);
        jacket.render(ms,out,light,OverlayTexture.DEFAULT_UV,1,1,1,alpha);
    }
    void move(Vec3d pos){ms.translate(pos.x,pos.y,pos.z);}
    // Use one unscaled vanilla part per limb. The end point determines direction only.
    void limb(ModelPart part,ModelPart jacket,Vec3d a,Vec3d b,boolean arm,int side){
        Vec3d d=b.subtract(a);
        ms.push();move(a);
        ms.multiply(new Quaternionf().rotationTo(new Vector3f(0,-1,0),d.toVector3f().normalize()));
        ms.scale(1,-1,-1);
        part.setPivot(arm?-side*(slim?.5f:1):0,arm?(slim?2.5f:2):0,0);
        render(part,jacket);
        ms.pop();
    }
    static void wings(Guardian g,RiteClient v){
        if(!v.wings||v.stealth>0||v.used>0||!(g.context.world().getEntityById(v.id) instanceof AbstractClientPlayerEntity p)
            ||p.isInvisible()||p==GardenClient.mc().getCameraEntity()&&!g.context.camera().isThirdPerson())return;
        var form=GardenClient.views.get(v.id);
        if(form!=null&&(form.giant||form.cast>0||form.returning>0))return;
        Vec3d f=Vec3d.fromPolar(0,MathHelper.lerpAngleDegrees(g.dt,p.prevBodyYaw,p.bodyYaw));
        Vec3d base=p.getLerpedPos(g.dt).add(0,(p.isSneaking()?.87:1.13)-.09*thrust(9-v.slash),0).subtract(f.multiply(.12));
        for(int s=-1;s<=1;s+=2){
            Vec3d side=f.crossProduct(Guardian.UP).multiply(s);
            double beat=.065*sin(3*g.t);
            Vec3d a=base.add(side.multiply(.11));
            Vec3d b=a.add(side.multiply(.26)).subtract(f.multiply(.21)).add(0,.14,0);
            Vec3d d=b.add(side.multiply(.27)).subtract(f.multiply(.13)).add(0,.27+beat,0);
            Vec3d tip=d.add(side.multiply(.11)).add(0,.33+beat,0);
            g.loft(new Vec3d[]{a,b,d,tip},f,.44,7,0x15121d,.039,.102,.069,.002);
            for(int j=0;j<3;j++){
                Vec3d root=b.lerp(d,j*.34);
                Vec3d elbow=root.add(side.multiply(.09+j*.027)).add(0,-.17,0);
                g.spike(root,elbow,elbow.subtract(side.multiply(.05)).add(0,-.20+.035*j,0),.068,0x130f1b);
                g.spike(root.subtract(f.multiply(.055)),root.lerp(elbow,.42).subtract(f.multiply(.068)),elbow.subtract(f.multiply(.045)),.021,0xffefd7);
            }
        }
    }
    static void draw(WorldRenderContext c,RiteClient v){
        mark(c,v);
        if(!v.posed()||v.used>0||!(c.world().getEntityById(v.id) instanceof AbstractClientPlayerEntity p)
            ||p.isInvisible()||p==GardenClient.mc().getCameraEntity()&&!c.camera().isThirdPerson())return;
        var form=GardenClient.views.get(v.id);
        if(form!=null&&(form.giant||form.cast>0||form.returning>0))return;
        new RitePose(c,p,v.stealth>0?.23f:1).animate(c,p,v);
    }
    static final double REACH=.99, GRIP=.625, REST=.26, LEAN=.88;
    // At impact, turn the torso so the grip is within a rigid arm's reach.
    // The corresponding shoulder lies on a circle around the spine.
    static double turn(double x,int hand,double width){
        double z=.75*sin(LEAN)-.03, dy=REST+.75*cos(LEAN)-.025-.525;
        double radius=hypot(width,z), dist=hypot(x,REACH);
        double cosDelta=(radius*radius+dist*dist+dy*dy-GRIP*GRIP)/(2*radius*dist);
        return atan2(x,REACH)+hand*(acos(max(-1,min(1,cosDelta)))-atan2(width,z));
    }
    void animate(WorldRenderContext c,AbstractClientPlayerEntity p,RiteClient v){
        float dt=c.tickDelta();
        double sub=v.elapsed(dt),t=v.etch+sub;
        boolean etch=v.etch>0,ghost=v.stealth>0;
        double strike=v.slash>0?9-v.slash+sub:0;
        double h=thrust(strike),pull=step(strike,0,1.3)*(1-step(strike,1.3,3.8));
        double k=etch?kneel(t):v.praying?1:0,hit=etch?blow(t):0;
        double low=ghost?1:v.dash&&v.slash>0?1-step(strike,0,8):0;
        double yaw=etch?v.heading:p.getYaw(dt);
        Vec3d at=p.getLerpedPos(dt);
        if(etch)at=at.lerp(Vec3d.ofBottomCenter(v.site).subtract(Vec3d.fromPolar(0,(float)yaw).multiply(REACH)),k);
        ms.push();move(at.subtract(c.camera().getPos()));
        ms.multiply(RotationAxis.POSITIVE_Y.rotationDegrees((float)-yaw));
        double stride=sin((p.age+dt)*.56)*min(.33,p.getVelocity().horizontalLength()*2);
        double stance=.58*low+.35*h+stride*(1-low);
        double tilt=abs(stance)*(1-k)+k*PI/2;
        double hip=.75*cos(tilt)+.135*sin(tilt)+(REST-.135)*k;
        for(int s=-1;s<=1;s+=2){
            double angle=stance*s*(1-k)-k*PI/2;
            Vec3d top=xyz(s*(.125+.009*k),hip-(REST-.135)*k,.255*k);
            Vec3d axis=xyz(0,-cos(angle),sin(angle));
            limb(s<0?model.rightLeg:model.leftLeg,s<0?model.rightPants:model.leftPants,
                top,top.add(axis),false,s);
        }
        int hand=p.getMainArm()==Arm.RIGHT?-1:1;
        double width=slim?.344:.375;
        double targetX=side(t)*Rituals.OFFSET;
        double up=etch?lift(t):0;
        double twist=etch?k*turn(targetX,hand,width)*(.28+.72*hit):0;
        ms.multiply(RotationAxis.POSITIVE_Y.rotation((float)twist));
        double ready=etch?.19-.29*up+.18*step(t,15,19):.25;
        double lean=(ready+(LEAN-ready)*hit)*k+.59*low+.42*h;
        Vec3d neck=xyz(0,hip+.75*cos(lean),.75*sin(lean));
        ms.push();move(neck);ms.scale(1,-1,-1);
        model.body.setPivot(0,0,0);model.head.setPivot(0,0,0);
        model.body.pitch=(float)lean;
        model.head.pitch=(float)(k*(.35-.42*up+.51*hit)+(1-k)*toRadians(p.getPitch(dt)));
        render(model.body,model.jacket);render(model.head,model.hat);
        ms.pop();
        Vec3d grip=null;
        for(int s=-1;s<=1;s+=2){
            Vec3d shoulder=neck.add(s*width,-.025,-.03);
            Vec3d palm=shoulder.add(s*.03,-.66,.08);
            if(etch){
                // Converging whole arms follow the blade on the first plunge.
                Vec3d high=shoulder.add(-s*(width-.105),.59,.23);
                Vec3d readyHand=shoulder.add(-s*(width-.11),.07,.59);
                Vec3d raised=readyHand.lerp(high,up);
                Vec3d down=xyz(targetX,.525,REACH).rotateY((float)-twist);
                if(s!=hand){
                    double release=step(t,16,21);
                    down=down.add(s*.19,.045,-.055).lerp(shoulder.add(.12*s,-.6,.19),release);
                    raised=raised.lerp(shoulder.add(s*.22,-.46,.34),release);
                }
                palm=palm.lerp(raised.lerp(down,hit),k);
            }else if(s==hand){
                palm=palm.add(s*.09*pull,.35*pull+.49*h+.17*low,.65*h-.38*pull+.28*low);

                if(v.praying)palm=neck.add(s*.102,-.18,.54);

            }else{
                palm=palm.add(.08*s,.15*low+.24*h,-.62*h-.41*low);

                if(v.praying)palm=neck.add(s*.102,-.18,.54);
            }
            if(s==hand)grip=shoulder.add(palm.subtract(shoulder).normalize().multiply(GRIP));
            limb(s<0?model.rightArm:model.leftArm,s<0?model.rightSleeve:model.leftSleeve,shoulder,palm,true,s);
        }
        if(!ghost){
            move(grip);
            double angle=etch?30+k*(76+74*hit-17*up):v.praying?0:30+60*h-32*pull;
            ms.multiply(RotationAxis.POSITIVE_X.rotationDegrees((float)angle));
            ms.multiply(RotationAxis.POSITIVE_Y.rotationDegrees((float)(hand*(etch?39+39*up:28))));
            GearMesh.posedKnife(ms,c.consumers(),light,(float)(.052-.014*k));
        }
        ms.pop();
    }
}
